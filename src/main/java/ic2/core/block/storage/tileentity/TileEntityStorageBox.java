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
        this.inventory = new InvSlot(this, "inventory", 1, InvSlot.Access.IO, size, InvSlot.InvSide.ANY);
    }

    // Tier subclasses with public no-arg constructors: TileEntity loading
    // re-instantiates the registered class reflectively, so the inventory
    // size must be fixed by the class, not by a constructor argument.
    public static class Wooden extends TileEntityStorageBox {
        public Wooden() { super(27); }
    }

    public static class Bronze extends TileEntityStorageBox {
        public Bronze() { super(45); }
    }

    public static class Iron extends TileEntityStorageBox {
        public Iron() { super(45); }
    }

    public static class Steel extends TileEntityStorageBox {
        public Steel() { super(63); }
    }

    public static class Iridium extends TileEntityStorageBox {
        public Iridium() { super(126); }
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
        // See TileEntityTankAdded: titles live in the "ic2." namespace.
        String unlocalized = this.getBlockType() != null
                ? this.getBlockType().getUnlocalizedName() : null;
        return "ic2." + (unlocalized != null && unlocalized.startsWith("tile.")
                ? unlocalized.substring("tile.".length()) : "storage_box");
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
