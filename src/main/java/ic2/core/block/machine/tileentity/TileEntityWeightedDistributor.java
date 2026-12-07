package ic2.core.block.machine.tileentity;

import ic2.api.Direction;
import ic2.api.network.INetworkClientTileEntityEventListener;
import ic2.core.IHasGui;
import ic2.core.block.TileEntityInventory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Shared priority handling for the weighted distributors (2.8.222 port):
 * an ordered list of the six faces; distribution walks the list in order
 * and the GUI can move faces up or down. The order is packed into one
 * synced int (3 bits per position) for the client GUI.
 */
public abstract class TileEntityWeightedDistributor extends TileEntityInventory
        implements IHasGui, INetworkClientTileEntityEventListener {

    public final List<ForgeDirection> priority = new ArrayList<ForgeDirection>();
    public int priorityData;

    protected TileEntityWeightedDistributor() {
        this.priority.addAll(Arrays.asList(
                ForgeDirection.DOWN, ForgeDirection.UP, ForgeDirection.NORTH,
                ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST));
        rebuildPriorityData();
    }

    protected final void rebuildPriorityData() {
        int data = 0;
        for (int pos = 0; pos < this.priority.size() && pos < 6; pos++) {
            data |= (this.priority.get(pos).ordinal() & 7) << (pos * 3);
        }
        this.priorityData = data;
    }

    /** Face at the given priority position, decoded from the synced int. */
    public static ForgeDirection faceAt(int priorityData, int pos) {
        return ForgeDirection.getOrientation((priorityData >> (pos * 3)) & 7);
    }

    public static Direction toIc2Direction(ForgeDirection dir) {
        switch (dir) {
            case DOWN: return Direction.YN;
            case UP: return Direction.YP;
            case NORTH: return Direction.ZN;
            case SOUTH: return Direction.ZP;
            case WEST: return Direction.XN;
            case EAST: return Direction.XP;
            default: return Direction.YN;
        }
    }

    public void onNetworkEvent(EntityPlayer player, int event) {
        if (event < 1 || event > 12) {
            return;
        }
        ForgeDirection face = ForgeDirection.getOrientation((event - 1) / 2);
        boolean raise = (event - 1) % 2 == 0;
        int index = this.priority.indexOf(face);
        if (index < 0) {
            return;
        }
        int swap = raise ? index - 1 : index + 1;
        if (swap < 0 || swap >= this.priority.size()) {
            return;
        }
        this.priority.set(index, this.priority.get(swap));
        this.priority.set(swap, face);
        rebuildPriorityData();
        this.markDirty();
    }

    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        byte[] order = tag.getByteArray("priority");
        if (order.length == 6) {
            this.priority.clear();
            for (byte ordinal : order) {
                ForgeDirection dir = ForgeDirection.getOrientation(ordinal);
                if (dir != ForgeDirection.UNKNOWN && !this.priority.contains(dir)) {
                    this.priority.add(dir);
                }
            }
            if (this.priority.size() != 6) {
                this.priority.clear();
                this.priority.addAll(Arrays.asList(
                        ForgeDirection.DOWN, ForgeDirection.UP, ForgeDirection.NORTH,
                        ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST));
            }
            rebuildPriorityData();
        }
    }

    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        byte[] order = new byte[this.priority.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = (byte) this.priority.get(i).ordinal();
        }
        tag.setByteArray("priority", order);
    }

    public String getInventoryName() {
        // See TileEntityTankAdded: titles live in the "ic2." namespace.
        String unlocalized = this.getBlockType() != null
                ? this.getBlockType().getUnlocalizedName() : null;
        return "ic2." + (unlocalized != null && unlocalized.startsWith("tile.")
                ? unlocalized.substring("tile.".length()) : "weighted_distributor");
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
