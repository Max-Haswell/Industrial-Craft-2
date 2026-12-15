package ic2.core.block.storage.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IHasGui;
import ic2.core.Ic2Items;
import ic2.core.block.TileEntityInventory;
import ic2.core.block.invslot.InvSlotUpgrade;
import ic2.core.block.storage.container.ContainerTank;
import ic2.core.block.storage.gui.GuiTank;
import ic2.core.upgrade.IUpgradableBlock;
import ic2.core.upgrade.UpgradableProperty;
import ic2.core.util.LiquidUtil;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * Fluid tank keeping its contents inside its item stack while placed and
 * dropped, similar to IndustrialCraft 2.8.222's tanks. The tier subclasses
 * fix the capacity: TileEntity loading re-instantiates the registered class
 * reflectively, so it cannot come from a constructor argument.
 */
public class TileEntityTankAdded extends TileEntityInventory
        implements IHasGui, IFluidHandler, IUpgradableBlock {

    public final FluidTank tank;
    public final InvSlotUpgrade upgradeSlot;
    private final int capacity;

    public TileEntityTankAdded(int capacity) {
        this.capacity = capacity;
        this.tank = new FluidTank(capacity);
        this.upgradeSlot = new InvSlotUpgrade(this, "upgrade", 2, 4);
    }

    public static class Base extends TileEntityTankAdded {
        public Base() { super(24000); }
    }

    public static class Bronze extends TileEntityTankAdded {
        public Bronze() { super(32000); }
    }

    public static class Iron extends TileEntityTankAdded {
        public Iron() { super(32000); }
    }

    public static class Steel extends TileEntityTankAdded {
        public Steel() { super(128000); }
    }

    public static class Iridium extends TileEntityTankAdded {
        public Iridium() { super(1024000); }
    }

    public int getCapacity() {
        return this.capacity;
    }

    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("contents")) {
            this.tank.readFromNBT(tag.getCompoundTag("contents"));
            clampContents();
        }
    }

    /** FluidTank.readFromNBT does not clamp to capacity; edited NBT must not create overfilled tanks. */
    private void clampContents() {
        FluidStack fluid = this.tank.getFluid();
        if (fluid != null && fluid.amount > this.tank.getCapacity()) {
            fluid.amount = this.tank.getCapacity();
        }
    }

    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagCompound contents = new NBTTagCompound();
        this.tank.writeToNBT(contents);
        tag.setTag("contents", contents);
    }

    protected void updateEntityServer() {
        super.updateEntityServer();
        // Fluid ejector upgrades push the contents into adjacent handlers.
        if (this.tank.getFluidAmount() > 0 && hasFluidEjector()
                && this.worldObj.getTotalWorldTime() % 20L == 0L) {
            LiquidUtil.distributeAll(this, 1000);
        }
    }

    private boolean hasFluidEjector() {
        for (int i = 0; i < this.upgradeSlot.size(); i++) {
            ItemStack stack = this.upgradeSlot.get(i);
            if (stack != null && stack.getItem() == Ic2Items.fluidEjectorUpgrade.getItem()) {
                return true;
            }
        }
        return false;
    }

    public void onPlaced(ItemStack stack, EntityPlayer player) {
        if (this.worldObj != null && !this.worldObj.isRemote
                && stack != null && stack.hasTagCompound() && stack.stackTagCompound.hasKey("tank")) {
            this.tank.readFromNBT(stack.stackTagCompound.getCompoundTag("tank"));
            clampContents();
        }
    }

    public ItemStack adjustDrop(ItemStack drop, boolean wrench) {
        if (this.tank.getFluidAmount() > 0) {
            if (!drop.hasTagCompound()) {
                drop.setTagCompound(new NBTTagCompound());
            }
            NBTTagCompound contents = new NBTTagCompound();
            this.tank.writeToNBT(contents);
            drop.stackTagCompound.setTag("tank", contents);
        }
        return drop;
    }

    public List<ItemStack> getAuxDrops(int fortune) {
        return new ArrayList<ItemStack>();
    }

    public String getInventoryName() {
        // IC2's Localization exposes file key K as runtime "ic2."+K, so the
        // GUI title must be built in that namespace (vanilla-style
        // "tile.<x>.name" keys exist in no language file and render raw).
        String unlocalized = this.getBlockType() != null
                ? this.getBlockType().getUnlocalizedName() : null;
        return "ic2." + (unlocalized != null && unlocalized.startsWith("tile.")
                ? unlocalized.substring("tile.".length()) : "tank");
    }

    // IFluidHandler
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        return resource == null || resource.amount <= 0 ? 0 : this.tank.fill(resource, doFill);
    }

    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource == null || resource.amount <= 0 || !resource.isFluidEqual(this.tank.getFluid())) {
            return null;
        }
        return this.tank.drain(resource.amount, doDrain);
    }

    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        return maxDrain <= 0 ? null : this.tank.drain(maxDrain, doDrain);
    }

    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return true;
    }

    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return true;
    }

    public net.minecraftforge.fluids.FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new net.minecraftforge.fluids.FluidTankInfo[]{new net.minecraftforge.fluids.FluidTankInfo(this.tank)};
    }

    // IUpgradableBlock (the tank itself consumes no energy)
    public double getEnergy() {
        return 0.0;
    }

    public boolean useEnergy(double amount) {
        return false;
    }

    public Set<UpgradableProperty> getUpgradableProperties() {
        return EnumSet.of(UpgradableProperty.FluidConsuming, UpgradableProperty.FluidProducing);
    }

    public ContainerTank getGuiContainer(EntityPlayer player) {
        return new ContainerTank(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiTank(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
