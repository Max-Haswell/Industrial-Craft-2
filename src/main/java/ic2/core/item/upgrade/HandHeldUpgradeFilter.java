package ic2.core.item.upgrade;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IHasGui;
import ic2.core.item.upgrade.container.ContainerUpgradeFilter;
import ic2.core.item.upgrade.gui.GuiUpgradeFilter;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Handheld filter configuration for the advanced upgrades (point 32):
 * holds the settings while the GUI is open and writes them straight
 * into the held upgrade stack's NBT ("filter", "fMode", "fProp",
 * "fOp", "fNbt", "fValue", "fMin", "fMax").
 */
public class HandHeldUpgradeFilter implements IHasGui, IInventory {

    public final EntityPlayer player;
    public final ItemStack upgrade;

    public int mode;
    public int property;
    public int op;
    public int nbtMode;
    public int value;
    public int min;
    public int max;

    public HandHeldUpgradeFilter(EntityPlayer player, ItemStack upgrade) {
        this.player = player;
        this.upgrade = upgrade;
        NBTTagCompound tag = upgrade.getTagCompound();
        if (tag != null) {
            this.mode = tag.getInteger("fMode");
            this.property = tag.getInteger("fProp");
            this.op = tag.getInteger("fOp");
            this.nbtMode = tag.getInteger("fNbt");
            this.value = tag.getInteger("fValue");
            this.min = tag.getInteger("fMin");
            this.max = tag.getInteger("fMax");
        }
    }

    public void save() {
        if (this.upgrade.getTagCompound() == null) {
            this.upgrade.setTagCompound(new NBTTagCompound());
        }
        NBTTagCompound tag = this.upgrade.getTagCompound();
        tag.setInteger("fMode", this.mode);
        tag.setInteger("fProp", this.property);
        tag.setInteger("fOp", this.op);
        tag.setInteger("fNbt", this.nbtMode);
        tag.setInteger("fValue", this.value);
        tag.setInteger("fMin", this.min);
        tag.setInteger("fMax", this.max);
    }

    public ItemStack getFilter() {
        return ItemAdvancedUpgradeAdded.getFilter(this.upgrade);
    }

    public void setFilter(ItemStack filter) {
        if (this.upgrade.getTagCompound() == null) {
            this.upgrade.setTagCompound(new NBTTagCompound());
        }
        if (filter == null) {
            this.upgrade.getTagCompound().removeTag("filter");
        } else {
            NBTTagCompound entry = new NBTTagCompound();
            ItemStack copy = filter.copy();
            copy.stackSize = 1;
            copy.writeToNBT(entry);
            this.upgrade.getTagCompound().setTag("filter", entry);
        }
    }

    // IHasGui
    public ContainerUpgradeFilter getGuiContainer(EntityPlayer player) {
        return new ContainerUpgradeFilter(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiUpgradeFilter(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
        save();
    }

    // IInventory: a single ghost slot backed by the filter NBT.
    public int getSizeInventory() {
        return 1;
    }

    public ItemStack getStackInSlot(int slot) {
        return getFilter();
    }

    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack filter = getFilter();
        setFilter(null);
        return filter;
    }

    public ItemStack getStackInSlotOnClosing(int slot) {
        return null;
    }

    public void setInventorySlotContents(int slot, ItemStack stack) {
        setFilter(stack);
    }

    public String getInventoryName() {
        return "Advanced Filter";
    }

    public boolean hasCustomInventoryName() {
        return true;
    }

    public int getInventoryStackLimit() {
        return 1;
    }

    public void markDirty() {
        save();
    }

    public boolean isUseableByPlayer(EntityPlayer player) {
        return true;
    }

    public void openInventory() {
    }

    public void closeInventory() {
    }

    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return true;
    }
}
