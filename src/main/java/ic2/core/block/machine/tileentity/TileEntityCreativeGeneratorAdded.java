package ic2.core.block.machine.tileentity;

import ic2.api.energy.event.EnergyTileLoadEvent;
import ic2.api.energy.event.EnergyTileUnloadEvent;
import ic2.api.energy.tile.IEnergySource;
import ic2.core.IC2;
import ic2.core.block.TileEntityBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Creative generator (point 38 of the 2.8.222 port): an infinite
 * energy source for creative building and testing. Right-clicking
 * the block cycles the offered output; the source tier stays at LV
 * packet size like upstream, so it can feed any machine safely.
 */
public class TileEntityCreativeGeneratorAdded extends TileEntityBlock implements IEnergySource {

    public static final int[] OUTPUTS = {32, 128, 512, 2048, 8192, 32768};

    public boolean addedToEnergyNet = false;
    public int outputIndex = 3;

    @Override
    public void onLoaded() {
        super.onLoaded();
        if (IC2.platform.isSimulating()) {
            MinecraftForge.EVENT_BUS.post(new EnergyTileLoadEvent(this));
            this.addedToEnergyNet = true;
        }
    }

    @Override
    public void onUnloaded() {
        if (IC2.platform.isSimulating() && this.addedToEnergyNet) {
            MinecraftForge.EVENT_BUS.post(new EnergyTileUnloadEvent(this));
            this.addedToEnergyNet = false;
        }
        super.onUnloaded();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.outputIndex = Math.min(Math.max(tag.getInteger("outputIndex"), 0), OUTPUTS.length - 1);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("outputIndex", this.outputIndex);
    }

    /** Cycles the output rate; called from the block on right-click. */
    public void cycleOutput(EntityPlayer player) {
        this.outputIndex = (this.outputIndex + 1) % OUTPUTS.length;
        this.markDirty();
        if (player != null) {
            player.addChatMessage(new ChatComponentText(
                    "Creative Generator output: " + OUTPUTS[this.outputIndex] + " EU/t"));
        }
    }

    @Override
    public double getOfferedEnergy() {
        return OUTPUTS[this.outputIndex];
    }

    @Override
    public void drawEnergy(double amount) {
        // Infinite source: nothing to draw from.
    }

    @Override
    public int getSourceTier() {
        return 1;
    }

    @Override
    public boolean emitsEnergyTo(TileEntity receiver, ForgeDirection direction) {
        return true;
    }
}
