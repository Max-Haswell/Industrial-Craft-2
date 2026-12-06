package ic2.core.block.storage.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IHasGui;
import ic2.core.block.TileEntityInventory;
import ic2.core.block.invslot.InvSlot;
import ic2.core.block.storage.container.ContainerStorageBox;
import ic2.core.block.storage.gui.GuiStorageBox;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/**
 * A storage box that keeps its contents inside its item stack while placed and
 * dropped, similar to IndustrialCraft 2.8.222's storage boxes.
 */
public class TileEntityStorageBox extends TileEntityInventory implements IHasGui {

    public final InvSlot inventory;
    private final int invSize;
    private String boxName;

    public TileEntityStorageBox(int size) {
        this.invSize = size;
        this.inventory = new InvSlot(this, "inventory", 512, InvSlot.Access.IO, size, InvSlot.InvSide.ANY);
    }

    public int getInvSize() {
        return this.invSize;
    }

    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.boxName = tag.hasKey("name") ? tag.getString("name") : null;
    }

    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (this.boxName != null) {
            tag.setString("name", this.boxName);
        }
    }

    public String getInventoryName() {
        if (this.boxName != null) {
            return this.boxName;
        }
        return this.getBlockType() != null && this.getBlockType().getUnlocalizedName() != null
                ? this.getBlockType().getUnlocalizedName() + ".name"
                : "storage_box";
    }

    public void onPlaced(ItemStack stack, EntityPlayer player) {
        if (this.worldObj != null && !this.worldObj.isRemote
                && stack != null && stack.hasTagCompound() && stack.stackTagCompound.hasKey("storage_box")) {
            NBTTagCompound invTag = stack.stackTagCompound.getCompoundTag("storage_box");
            this.inventory.readFromNbt(invTag);
            if (invTag.hasKey("name")) {
                this.boxName = invTag.getString("name");
            }
        }
    }

    public ItemStack adjustDrop(ItemStack drop, boolean wrench) {
        if (!this.inventory.isEmpty()) {
            if (!drop.hasTagCompound()) {
                drop.setTagCompound(new NBTTagCompound());
            }
            NBTTagCompound invTag = new NBTTagCompound();
            this.inventory.writeToNbt(invTag);
            if (this.boxName != null) {
                invTag.setString("name", this.boxName);
            }
            drop.stackTagCompound.setTag("storage_box", invTag);
        }
        return drop;
    }

    public List<ItemStack> getAuxDrops(int fortune) {
        return new ArrayList<ItemStack>();
    }

    public ContainerStorageBox getGuiContainer(EntityPlayer player) {
        return new ContainerStorageBox(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiStorageBox(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
