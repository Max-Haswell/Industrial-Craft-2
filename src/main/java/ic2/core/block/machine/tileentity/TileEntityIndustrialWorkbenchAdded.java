package ic2.core.block.machine.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.api.network.INetworkClientTileEntityEventListener;
import ic2.core.IC2;
import ic2.core.IHasGui;
import ic2.core.block.TileEntityInventory;
import ic2.core.block.invslot.InvSlot;
import ic2.core.block.machine.container.ContainerIndustrialWorkbench;
import ic2.core.block.machine.gui.GuiIndustrialWorkbench;
import ic2.core.util.StackUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Industrial workbench (2.8.222 port): a persistent 3x3 crafting grid
 * with an 18-slot ingredient storage that tops the grid up, two tool
 * slots (forge hammer / wire cutter) whose contents count as crafting
 * tools without being consumed, access to the GUIs of adjacent machines,
 * and contents that stay inside the dropped item like upstream.
 */
public class TileEntityIndustrialWorkbenchAdded extends TileEntityInventory
        implements IHasGui, INetworkClientTileEntityEventListener {

    public final InvSlot craftingGrid = new InvSlot(this, "crafting", 1, InvSlot.Access.IO, 9, InvSlot.InvSide.ANY);
    public final InvSlot craftingStorage = new InvSlot(this, "craftingStorage", 2, InvSlot.Access.IO, 18, InvSlot.InvSide.ANY);
    public final InvSlot toolHammer = new InvSlot(this, "left", 3, InvSlot.Access.IO, 1, InvSlot.InvSide.ANY);
    public final InvSlot toolCutter = new InvSlot(this, "right", 4, InvSlot.Access.IO, 1, InvSlot.InvSide.ANY);

    private int ticker;

    @Override
    public String getInventoryName() {
        return "tile.industrial_workbench.name";
    }

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        if (++this.ticker % 20 == 0) {
            rebalance();
        }
    }

    /** Top grid stacks up from the ingredient storage. */
    public void rebalance() {
        boolean dirty = false;
        for (int i = 0; i < this.craftingGrid.size(); i++) {
            ItemStack grid = this.craftingGrid.get(i);
            if (grid == null || grid.stackSize >= grid.getMaxStackSize()) {
                continue;
            }
            for (int j = 0; j < this.craftingStorage.size(); j++) {
                ItemStack stored = this.craftingStorage.get(j);
                if (stored == null || !StackUtil.isStackEqual(grid, stored)) {
                    continue;
                }
                int move = Math.min(grid.getMaxStackSize() - grid.stackSize, stored.stackSize);
                if (move <= 0) {
                    continue;
                }
                grid.stackSize += move;
                stored.stackSize -= move;
                if (stored.stackSize <= 0) {
                    this.craftingStorage.put(j, null);
                }
                dirty = true;
                if (grid.stackSize >= grid.getMaxStackSize()) {
                    break;
                }
            }
        }
        if (dirty) {
            this.markDirty();
        }
    }

    /** Adjacent tile entities with a GUI, indexed by direction ordinal. */
    public List<TileEntity> getAdjacentMachines() {
        List<TileEntity> ret = new ArrayList<TileEntity>();
        if (this.worldObj == null) {
            return ret;
        }
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            TileEntity te = this.worldObj.getTileEntity(
                    this.xCoord + dir.offsetX, this.yCoord + dir.offsetY, this.zCoord + dir.offsetZ);
            if (te instanceof IHasGui && te != this) {
                ret.add(te);
            } else {
                ret.add(null);
            }
        }
        return ret;
    }

    public void onNetworkEvent(EntityPlayer player, int event) {
        if (event < 1 || event > 6) {
            return;
        }
        ForgeDirection dir = ForgeDirection.getOrientation(event - 1);
        TileEntity te = this.worldObj.getTileEntity(
                this.xCoord + dir.offsetX, this.yCoord + dir.offsetY, this.zCoord + dir.offsetZ);
        if (te instanceof IHasGui) {
            IC2.platform.launchGui(player, (IHasGui) te);
        }
    }

    public void onPlaced(ItemStack stack, EntityPlayer player) {
        if (this.worldObj != null && !this.worldObj.isRemote
                && stack != null && stack.hasTagCompound() && stack.stackTagCompound.hasKey("workbench")) {
            NBTTagCompound stored = stack.stackTagCompound.getCompoundTag("workbench");
            NBTTagCompound full = new NBTTagCompound();
            this.writeToNBT(full);
            for (Object key : stored.func_150296_c()) {
                String name = (String) key;
                full.setTag(name, stored.getTag(name).copy());
            }
            this.readFromNBT(full);
        }
    }

    public ItemStack adjustDrop(ItemStack drop, boolean wrench) {
        boolean hasContent = !this.craftingGrid.isEmpty() || !this.craftingStorage.isEmpty()
                || !this.toolHammer.isEmpty() || !this.toolCutter.isEmpty();
        if (hasContent) {
            NBTTagCompound teTag = new NBTTagCompound();
            this.writeToNBT(teTag);
            teTag.removeTag("x");
            teTag.removeTag("y");
            teTag.removeTag("z");
            teTag.removeTag("id");
            if (!drop.hasTagCompound()) {
                drop.setTagCompound(new NBTTagCompound());
            }
            drop.stackTagCompound.setTag("workbench", teTag);
        }
        return drop;
    }

    public List<ItemStack> getAuxDrops(int fortune) {
        return new ArrayList<ItemStack>();
    }

    public ContainerIndustrialWorkbench getGuiContainer(EntityPlayer player) {
        return new ContainerIndustrialWorkbench(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiIndustrialWorkbench(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
