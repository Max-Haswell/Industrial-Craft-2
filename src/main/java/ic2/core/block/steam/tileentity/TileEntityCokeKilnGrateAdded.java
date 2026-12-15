package ic2.core.block.steam.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IHasGui;
import ic2.core.block.TileEntityInventory;
import ic2.core.block.steam.container.ContainerCokeKilnGrate;
import ic2.core.block.steam.gui.GuiCokeKilnGrate;
import ic2.core.init.AddedContent;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * Coke kiln grate (2.8.222 port): collects the creosote produced by the
 * kiln in a 64000 mB tank; external handlers may only drain it.
 */
public class TileEntityCokeKilnGrateAdded extends TileEntityInventory implements IHasGui, IFluidHandler {

    public final FluidTank tank = new FluidTank(64000);

    @Override
    public String getInventoryName() {
        return "ic2.coke_kiln_grate";
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("fluidTank")) {
            this.tank.readFromNBT(tag.getCompoundTag("fluidTank"));
            // FluidTank.readFromNBT does not clamp to capacity.
            if (this.tank.getFluid() != null && this.tank.getFluid().amount > this.tank.getCapacity()) {
                this.tank.getFluid().amount = this.tank.getCapacity();
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagCompound tankTag = new NBTTagCompound();
        this.tank.writeToNBT(tankTag);
        tag.setTag("fluidTank", tankTag);
    }

    // IFluidHandler: creosote in (from the kiln / pipes), anything out.
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (resource == null || resource.amount <= 0 || AddedContent.creosote == null
                || resource.getFluid() != AddedContent.creosote) {
            return 0;
        }
        return this.tank.fill(resource, doFill);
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
        return AddedContent.creosote != null && fluid == AddedContent.creosote;
    }

    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return true;
    }

    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[]{new FluidTankInfo(this.tank)};
    }

    public ContainerCokeKilnGrate getGuiContainer(EntityPlayer player) {
        return new ContainerCokeKilnGrate(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiCokeKilnGrate(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
