package ic2.core.block.machine.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.invslot.InvSlotConsumableLiquid;
import ic2.core.block.invslot.InvSlotOutput;
import ic2.core.block.machine.container.ContainerWeightedFluidDistributor;
import ic2.core.block.machine.gui.GuiWeightedFluidDistributor;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;
import org.apache.commons.lang3.mutable.MutableObject;

/**
 * Weighted fluid distributor (2.8.222 port): fluid in the internal tank is
 * pushed into adjacent handlers following the configurable per-face
 * priority order; fluid containers are emptied/filled through the
 * container slots like in the classic fluid distributor.
 */
public class TileEntityWeightedFluidDistributorAdded extends TileEntityWeightedDistributor implements IFluidHandler {

    public static final int TANK_CAPACITY = 16000;
    // Moved per transfer pass; passes run every 4 ticks (see below), so the
    // average rate stays 100 mB/t per face.
    private static final int MOVE_PER_PASS = 400;

    public final FluidTank tank = new FluidTank(TANK_CAPACITY);
    public final InvSlotConsumableLiquid containerSlot = new InvSlotConsumableLiquid(
            this, "containerSlot", 1, ic2.core.block.invslot.InvSlot.Access.IO, 1,
            ic2.core.block.invslot.InvSlot.InvSide.ANY, InvSlotConsumableLiquid.OpType.Both);
    public final InvSlotOutput outputSlot = new InvSlotOutput(this, "output", 2, 1);

    private int transferCooldown;

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        // Neighbour tile lookups and tank simulations every tick are wasted
        // work in dense setups; a 4-tick cadence keeps the same throughput.
        if (this.transferCooldown > 0) {
            this.transferCooldown--;
            return;
        }
        this.transferCooldown = 3;
        handleContainerTransfer();
        moveFluid();
    }

    private void handleContainerTransfer() {
        MutableObject<ItemStack> output = new MutableObject<ItemStack>();
        if (this.containerSlot.transferToTank(this.tank, output, true)
                && (output.getValue() == null || this.outputSlot.canAdd(output.getValue()))) {
            this.containerSlot.transferToTank(this.tank, output, false);
            if (output.getValue() != null) {
                this.outputSlot.add(output.getValue());
            }
            return;
        }
        if (this.containerSlot.transferFromTank(this.tank, output, true)
                && (output.getValue() == null || this.outputSlot.canAdd(output.getValue()))) {
            this.containerSlot.transferFromTank(this.tank, output, false);
            if (output.getValue() != null) {
                this.outputSlot.add(output.getValue());
            }
        }
    }

    private void moveFluid() {
        FluidStack contents = this.tank.getFluid();
        if (contents == null || contents.amount <= 0) {
            return;
        }
        for (ForgeDirection dir : this.priority) {
            if (this.tank.getFluidAmount() <= 0) {
                return;
            }
            TileEntity target = toIc2Direction(dir).applyToTileEntity(this);
            if (!(target instanceof IFluidHandler)) {
                continue;
            }
            FluidStack send = this.tank.getFluid().copy();
            send.amount = Math.min(MOVE_PER_PASS, send.amount);
            int filled = ((IFluidHandler) target).fill(dir.getOpposite(), send, false);
            if (filled > 0) {
                FluidStack sendReal = send.copy();
                sendReal.amount = filled;
                int moved = ((IFluidHandler) target).fill(dir.getOpposite(), sendReal, true);
                if (moved > 0) {
                    this.tank.drain(moved, true);
                }
            }
        }
    }

    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("tank")) {
            this.tank.readFromNBT(tag.getCompoundTag("tank"));
            // FluidTank.readFromNBT does not clamp to capacity.
            if (this.tank.getFluid() != null && this.tank.getFluid().amount > this.tank.getCapacity()) {
                this.tank.getFluid().amount = this.tank.getCapacity();
            }
        }
    }

    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagCompound tankTag = new NBTTagCompound();
        this.tank.writeToNBT(tankTag);
        tag.setTag("tank", tankTag);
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

    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[]{new FluidTankInfo(this.tank)};
    }

    public ContainerWeightedFluidDistributor getGuiContainer(EntityPlayer player) {
        return new ContainerWeightedFluidDistributor(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiWeightedFluidDistributor(player, this);
    }
}
