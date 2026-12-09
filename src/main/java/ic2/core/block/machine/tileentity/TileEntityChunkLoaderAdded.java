package ic2.core.block.machine.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.IHasGui;
import ic2.core.block.invslot.InvSlotUpgrade;
import ic2.core.block.machine.container.ContainerChunkLoader;
import ic2.core.block.machine.gui.GuiChunkLoader;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;
import ic2.core.upgrade.UpgradableProperty;

/**
 * Chunk loader similar to IndustrialCraft 2.8.222's: keeps a selectable
 * 9x9 chunk area loaded while supplied with energy (1 EU/t per chunk,
 * the upstream euPerChunk default), with upgrade and discharge slots.
 * The selection is also packed into two synced longs for the GUI.
 */
public class TileEntityChunkLoaderAdded extends TileEntityElectricMachine
        implements IHasGui, ic2.api.network.INetworkClientTileEntityEventListener, ic2.core.upgrade.IUpgradableBlock {

    /** Fallback for misc/chunkLoaderEuPerChunk (upstream's default). */
    public static final double EU_PER_CHUNK = 1.0;
    public static final int RANGE = 4;

    private static double euPerChunk = -1.0;

    /** EU/t per loaded chunk, misc/chunkLoaderEuPerChunk in IC2.ini. */
    public static double getEuPerChunk() {
        if (euPerChunk < 0.0) {
            double value = EU_PER_CHUNK;
            try {
                value = ic2.core.util.ConfigUtil.getDouble(
                        ic2.core.init.MainConfig.get(), "misc/chunkLoaderEuPerChunk");
                if (!(value > 0.0)) {
                    value = EU_PER_CHUNK;
                }
            } catch (RuntimeException ignored) {
                // Key missing/unreadable: keep the upstream default.
            }
            euPerChunk = value;
        }
        return euPerChunk;
    }

    public final InvSlotUpgrade upgradeSlot = new InvSlotUpgrade(this, "upgrade", 1, 4);
    public final Set<Long> loadedChunks = new LinkedHashSet<Long>();
    private final Set<Long> forcedChunks = new HashSet<Long>();

    /** GUI-synced selection bitmask: bit i = chunk (i % 9 - 4, i / 9 - 4). */
    public long chunksLow;
    public long chunksHigh;

    private Ticket ticket;

    public TileEntityChunkLoaderAdded() {
        super(2500, 1, 0);
    }

    private static long pack(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xffffffffL);
    }

    private static int unpackX(long packed) {
        return (int) (packed >> 32);
    }

    private static int unpackZ(long packed) {
        return (int) packed;
    }

    public int getOwnChunkX() {
        return this.xCoord >> 4;
    }

    public int getOwnChunkZ() {
        return this.zCoord >> 4;
    }

    public boolean isChunkSelected(int chunkX, int chunkZ) {
        return this.loadedChunks.contains(pack(chunkX, chunkZ));
    }

    public void onPlaced(ItemStack stack, EntityPlayer player) {
        if (this.loadedChunks.isEmpty()) {
            this.loadedChunks.add(pack(getOwnChunkX(), getOwnChunkZ()));
            syncSelectionFields();
        }
    }

    private void syncSelectionFields() {
        long low = 0L;
        long high = 0L;
        for (long packed : this.loadedChunks) {
            int dx = unpackX(packed) - getOwnChunkX();
            int dz = unpackZ(packed) - getOwnChunkZ();
            if (dx < -RANGE || dx > RANGE || dz < -RANGE || dz > RANGE) continue;
            int bit = (dz + RANGE) * 9 + (dx + RANGE);
            if (bit < 64) {
                low |= 1L << bit;
            } else {
                high |= 1L << (bit - 64);
            }
        }
        this.chunksLow = low;
        this.chunksHigh = high;
    }

    public boolean isChunkMarked(int dx, int dz) {
        int bit = (dz + RANGE) * 9 + (dx + RANGE);
        return bit < 64
                ? (this.chunksLow & (1L << bit)) != 0L
                : (this.chunksHigh & (1L << (bit - 64))) != 0L;
    }

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        if (this.loadedChunks.isEmpty()) {
            this.loadedChunks.add(pack(getOwnChunkX(), getOwnChunkZ()));
            syncSelectionFields();
        }
        double cost = this.loadedChunks.size() * getEuPerChunk();
        // Hysteresis: only switch on with a second of reserve buffered.
        // Without it a loader fed just below its upkeep flickers every tick,
        // forcing/unforcing its whole chunk selection (and re-rendering the
        // block client-side) on every toggle.
        boolean newActive = this.getActive() ? this.energy >= cost : this.energy >= cost * 20.0;
        if (newActive) {
            this.energy -= cost;
        }
        if (newActive != this.getActive()) {
            this.setActive(newActive);
            applyForces();
        }
    }

    private void ensureTicket() {
        if (this.ticket != null || this.worldObj == null) {
            return;
        }
        this.ticket = ForgeChunkManager.requestTicket(IC2.getInstance(), this.worldObj,
                ForgeChunkManager.Type.NORMAL);
        if (this.ticket != null) {
            NBTTagCompound data = this.ticket.getModData();
            data.setInteger("x", this.xCoord);
            data.setInteger("y", this.yCoord);
            data.setInteger("z", this.zCoord);
        }
    }

    /** Called by the ForgeChunkManager loading callback after world load. */
    public void attachTicket(Ticket ticket) {
        this.ticket = ticket;
        applyForces();
    }

    private void applyForces() {
        if (this.worldObj == null || this.worldObj.isRemote) {
            return;
        }
        if (!this.getActive()) {
            releaseAllChunks();
            return;
        }
        ensureTicket();
        if (this.ticket == null) {
            return;
        }
        // Unforce chunks that are no longer selected.
        for (long packed : new HashSet<Long>(this.forcedChunks)) {
            if (!this.loadedChunks.contains(packed)) {
                ForgeChunkManager.unforceChunk(this.ticket,
                        new ChunkCoordIntPair(unpackX(packed), unpackZ(packed)));
                this.forcedChunks.remove(packed);
            }
        }
        for (long packed : this.loadedChunks) {
            if (!this.forcedChunks.contains(packed)) {
                try {
                    ForgeChunkManager.forceChunk(this.ticket,
                            new ChunkCoordIntPair(unpackX(packed), unpackZ(packed)));
                    this.forcedChunks.add(packed);
                } catch (RuntimeException ignored) {
                    // Ticket chunk limit reached; leave the rest unforced.
                }
            }
        }
    }

    private void releaseAllChunks() {
        if (this.ticket != null) {
            for (long packed : this.forcedChunks) {
                ForgeChunkManager.unforceChunk(this.ticket,
                        new ChunkCoordIntPair(unpackX(packed), unpackZ(packed)));
            }
        }
        this.forcedChunks.clear();
    }

    @Override
    public void onUnloaded() {
        releaseAllChunks();
        if (this.ticket != null) {
            ForgeChunkManager.releaseTicket(this.ticket);
            this.ticket = null;
        }
        super.onUnloaded();
    }

    @Override
    public String getInventoryName() {
        return "ic2.chunk_loader";
    }

    // IUpgradableBlock
    public double getEnergy() {
        return this.energy;
    }

    public boolean useEnergy(double amount) {
        if (this.energy >= amount) {
            this.energy -= amount;
            return true;
        }
        return false;
    }

    @Override
    public void onNetworkEvent(EntityPlayer player, int event) {
        if (event < 1 || event > 81) {
            return;
        }
        int index = event - 1;
        int chunkX = getOwnChunkX() + (index % 9 - RANGE);
        int chunkZ = getOwnChunkZ() + (index / 9 - RANGE);
        long packed = pack(chunkX, chunkZ);
        if (this.loadedChunks.contains(packed)) {
            this.loadedChunks.remove(packed);
        } else {
            this.loadedChunks.add(packed);
        }
        syncSelectionFields();
        applyForces();
        this.markDirty();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.loadedChunks.clear();
        int[] packed = tag.getIntArray("chunks");
        for (int i = 0; i + 1 < packed.length; i += 2) {
            this.loadedChunks.add(pack(packed[i], packed[i + 1]));
        }
        syncSelectionFields();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        int[] packed = new int[this.loadedChunks.size() * 2];
        int i = 0;
        for (long entry : this.loadedChunks) {
            packed[i++] = unpackX(entry);
            packed[i++] = unpackZ(entry);
        }
        tag.setIntArray("chunks", packed);
    }

    @Override
    public Set<UpgradableProperty> getUpgradableProperties() {
        return EnumSet.of(UpgradableProperty.EnergyStorage, UpgradableProperty.Transformer);
    }

    public int getEnergyStored() {
        return (int) this.energy;
    }

    public ChunkCoordinates getPosition() {
        return new ChunkCoordinates(this.xCoord, this.yCoord, this.zCoord);
    }

    public ContainerChunkLoader getGuiContainer(EntityPlayer player) {
        return new ContainerChunkLoader(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiChunkLoader(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
