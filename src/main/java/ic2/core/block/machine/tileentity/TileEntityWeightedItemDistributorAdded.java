package ic2.core.block.machine.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.invslot.InvSlot;
import ic2.core.block.machine.container.ContainerWeightedItemDistributor;
import ic2.core.block.machine.gui.GuiWeightedItemDistributor;
import ic2.core.util.StackUtil;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Weighted item distributor (2.8.222 port): items in the 9-slot buffer are
 * pushed into adjacent inventories following the configurable per-face
 * priority order.
 */
public class TileEntityWeightedItemDistributorAdded extends TileEntityWeightedDistributor {

    public final InvSlot buffer = new InvSlot(this, "buffer", 1, InvSlot.Access.IO, 9, InvSlot.InvSide.ANY);

    private int transferCooldown;

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        if (this.buffer.isEmpty()) {
            return;
        }
        // A pass drains the whole buffer, so running it every tick only
        // re-scans six neighbouring inventories 20 times a second. Stagger
        // passes like a hopper; placement time spreads the load.
        if (this.transferCooldown > 0) {
            this.transferCooldown--;
            return;
        }
        this.transferCooldown = 7;
        for (ForgeDirection dir : this.priority) {
            StackUtil.AdjacentInv adjacent = StackUtil.getAdjacentInventory(this, toIc2Direction(dir));
            if (adjacent == null) {
                continue;
            }
            boolean dirty = false;
            for (int slot = 0; slot < this.buffer.size(); slot++) {
                ItemStack stack = this.buffer.get(slot);
                if (stack == null) {
                    continue;
                }
                ItemStack copy = stack.copy();
                int moved = StackUtil.putInInventory(adjacent.inv, adjacent.dir.getInverse(), copy, false);
                if (moved > 0) {
                    dirty = true;
                    if (moved >= stack.stackSize) {
                        this.buffer.put(slot, null);
                    } else {
                        ItemStack rest = stack.copy();
                        rest.stackSize -= moved;
                        this.buffer.put(slot, rest);
                    }
                }
            }
            if (dirty) {
                this.markDirty();
            }
            if (this.buffer.isEmpty()) {
                return;
            }
        }
    }

    public ContainerWeightedItemDistributor getGuiContainer(EntityPlayer player) {
        return new ContainerWeightedItemDistributor(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiWeightedItemDistributor(player, this);
    }
}
