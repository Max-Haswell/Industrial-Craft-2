package ic2.core.block.transport;

import ic2.core.block.TileEntityInventory;
import java.util.List;
import java.util.Vector;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.IFluidHandler;

/**
 * Fluid pipe (2.8.222 port): bronze (2400) and steel (4800) in four
 * sizes (tiny/small/medium/large with capacity multipliers 1/6, 1/3,
 * 1 and 2 of the type rate). Pipes equalize fluid levels with adjacent
 * pipes and exchange with adjacent tanks/machines by fill ratio, so a
 * pipe network behaves like one shared volume. Variant (type/size) is
 * stored in the tile entity and set from the block metadata on place.
 */
public class TileEntityFluidPipeAdded extends TileEntityInventory implements IFluidHandler {

    public static final int[] TYPE_RATE = {2400, 4800};
    public static final float[] SIZE_MULTIPLIER = {1.0F / 6.0F, 1.0F / 3.0F, 1.0F, 2.0F};

    public int pipeType;
    public int pipeSize;
    public FluidTank tank = new FluidTank(capacityFor(0, 0));

    public static int capacityFor(int type, int size) {
        return Math.round(TYPE_RATE[type] * SIZE_MULTIPLIER[size]);
    }

    public void setVariant(int type, int size) {
        this.pipeType = type;
        this.pipeSize = size;
        FluidTank newTank = new FluidTank(capacityFor(type, size));
        if (this.tank.getFluid() != null) {
            newTank.setFluid(this.tank.getFluid().copy());
        }
        this.tank = newTank;
        this.markDirty();
    }

    @Override
    public String getInventoryName() {
        return "tile.fluid_pipe.name";
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = new Vector<String>();
        ret.add("pipeType");
        ret.add("pipeSize");
        ret.add("tank");
        ret.addAll(super.getNetworkedFields());
        return ret;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.pipeType = tag.getInteger("pipeType");
        this.pipeSize = tag.getInteger("pipeSize");
        this.tank = new FluidTank(capacityFor(this.pipeType, this.pipeSize));
        if (tag.hasKey("tank")) {
            this.tank.readFromNBT(tag.getCompoundTag("tank"));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("pipeType", this.pipeType);
        tag.setInteger("pipeSize", this.pipeSize);
        NBTTagCompound tankTag = new NBTTagCompound();
        this.tank.writeToNBT(tankTag);
        tag.setTag("tank", tankTag);
    }

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        FluidStack fluid = this.tank.getFluid();
        if (fluid == null || fluid.amount <= 0) {
            // Still pull from fuller neighbors.
            pullFromNeighbors();
            return;
        }
        int budget = TYPE_RATE[this.pipeType];
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (budget <= 0) {
                break;
            }
            TileEntity te = getNeighbor(dir);
            if (te == null) {
                continue;
            }
            if (te instanceof TileEntityFluidPipeAdded) {
                TileEntityFluidPipeAdded other = (TileEntityFluidPipeAdded) te;
                int theirAmount = other.tank.getFluidAmount();
                if (other.tank.getFluid() == null
                        || (fluidsEqual(other.tank.getFluid(), fluid) && theirAmount < this.tank.getFluidAmount())) {
                    int move = Math.min(budget, (this.tank.getFluidAmount() - theirAmount) / 2);
                    move = Math.min(move, other.tank.getCapacity() - theirAmount);
                    if (move > 0) {
                        FluidStack drained = this.tank.drain(move, true);
                        int filled = other.tank.fill(drained, true);
                        if (filled < drained.amount) {
                            this.tank.fill(new FluidStack(fluid.getFluid(),
                                    drained.amount - filled), true);
                        }
                        budget -= filled;
                    }
                }
            } else if (te instanceof IFluidHandler) {
                IFluidHandler handler = (IFluidHandler) te;
                FluidStack offer = fluid.copy();
                offer.amount = Math.min(budget, fluid.amount);
                int filled = handler.fill(dir.getOpposite(), offer, true);
                if (filled > 0) {
                    this.tank.drain(filled, true);
                    budget -= filled;
                }
            }
        }
        if (this.tank.getFluidAmount() < this.tank.getCapacity()) {
            pullFromNeighbors();
        }
    }

    private void pullFromNeighbors() {
        int budget = TYPE_RATE[this.pipeType];
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (budget <= 0 || this.tank.getFluidAmount() >= this.tank.getCapacity()) {
                break;
            }
            TileEntity te = getNeighbor(dir);
            if (te == null || te instanceof TileEntityFluidPipeAdded
                    || !(te instanceof IFluidHandler)) {
                continue;
            }
            IFluidHandler handler = (IFluidHandler) te;
            FluidStack mine = this.tank.getFluid();
            if (mine != null && handler.fill(dir.getOpposite(), mine.copy(), false) > 0) {
                // Anything that accepts our fluid is a sink, not a source.
                continue;
            }
            FluidStack drained = handler.drain(dir.getOpposite(), budget, false);
            if (drained == null || drained.amount <= 0) {
                continue;
            }
            if (this.tank.getFluid() != null && !fluidsEqual(this.tank.getFluid(), drained)) {
                continue;
            }
            FluidStack taken = handler.drain(dir.getOpposite(),
                    Math.min(budget, drained.amount), true);
            int filled = this.tank.fill(taken, true);
            budget -= filled;
        }
    }

    private TileEntity getNeighbor(ForgeDirection dir) {
        return this.worldObj == null ? null : this.worldObj.getTileEntity(
                this.xCoord + dir.offsetX, this.yCoord + dir.offsetY, this.zCoord + dir.offsetZ);
    }

    private static boolean fluidsEqual(FluidStack a, FluidStack b) {
        return a != null && b != null && a.getFluid() == b.getFluid()
                && (a.tag == null ? b.tag == null : a.tag.equals(b.tag));
    }

    // IFluidHandler
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        return this.tank.fill(resource, doFill);
    }

    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource != null && this.tank.getFluid() != null
                && !fluidsEqual(resource, this.tank.getFluid())) {
            return null;
        }
        return this.tank.drain(resource == null ? 0 : resource.amount, doDrain);
    }

    public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) {
        return this.tank.drain(maxDrain, doDrain);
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

}
