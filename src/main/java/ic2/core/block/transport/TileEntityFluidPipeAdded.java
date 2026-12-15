package ic2.core.block.transport;

import ic2.core.block.TileEntityInventory;
import ic2.core.util.FluidTankUtil;
import ic2.core.util.DirtyFluidTank;
import net.minecraft.item.ItemStack;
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
    public FluidTank tank = new DirtyFluidTank(capacityFor(0, 0), this);

    /** Pump covers per face (ForgeDirection ordinal), point 30. */
    public final ItemStack[] covers = new ItemStack[6];
    /** Packed cover state for client sync: 3 bits per face (type+1). */
    public int coverSync;

    public ItemStack getCover(int side) {
        return this.covers[side];
    }

    public void setCover(int side, ItemStack cover) {
        this.covers[side] = cover;
        refreshCoverSync();
        this.markDirty();
    }

    private void refreshCoverSync() {
        int packed = 0;
        for (int i = 0; i < 6; i++) {
            if (this.covers[i] != null) {
                packed |= ((this.covers[i].getItemDamage() & 3) + 1) << (i * 3);
            }
        }
        this.coverSync = packed;
    }

    public static int capacityFor(int type, int size) {
        return Math.round(TYPE_RATE[type] * SIZE_MULTIPLIER[size]);
    }

    public void setVariant(int type, int size) {
        // The variant indexes TYPE_RATE/SIZE_MULTIPLIER (and THICKNESS on
        // the render side); placement masks the meta to 0..7, but NBT is
        // not trustworthy, so clamp here and in readFromNBT.
        this.pipeType = Math.max(0, Math.min(TYPE_RATE.length - 1, type));
        this.pipeSize = Math.max(0, Math.min(SIZE_MULTIPLIER.length - 1, size));
        FluidTank newTank = new DirtyFluidTank(capacityFor(this.pipeType, this.pipeSize), this);
        if (this.tank.getFluid() != null) {
            newTank.setFluid(this.tank.getFluid().copy());
            FluidTankUtil.clampContents(newTank);
        }
        this.tank = newTank;
        this.markDirty();
    }

    @Override
    public String getInventoryName() {
        return "ic2.fluid_pipe";
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = new Vector<String>();
        ret.add("pipeType");
        ret.add("pipeSize");
        ret.add("tank");
        ret.add("coverSync");
        ret.addAll(super.getNetworkedFields());
        return ret;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        this.pipeType = Math.max(0, Math.min(TYPE_RATE.length - 1, tag.getInteger("pipeType")));
        this.pipeSize = Math.max(0, Math.min(SIZE_MULTIPLIER.length - 1, tag.getInteger("pipeSize")));
        this.tank = new DirtyFluidTank(capacityFor(this.pipeType, this.pipeSize), this);
        if (tag.hasKey("tank")) {
            this.tank.readFromNBT(tag.getCompoundTag("tank"));
            FluidTankUtil.clampContents(this.tank);
        }
        net.minecraft.nbt.NBTTagList coverList = tag.getTagList("covers", 10);
        for (int i = 0; i < coverList.tagCount(); i++) {
            NBTTagCompound entry = coverList.getCompoundTagAt(i);
            int side = entry.getByte("side");
            if (side >= 0 && side < 6) {
                this.covers[side] = ItemStack.loadItemStackFromNBT(entry);
            }
        }
        refreshCoverSync();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("pipeType", this.pipeType);
        tag.setInteger("pipeSize", this.pipeSize);
        NBTTagCompound tankTag = new NBTTagCompound();
        this.tank.writeToNBT(tankTag);
        tag.setTag("tank", tankTag);
        net.minecraft.nbt.NBTTagList coverList = new net.minecraft.nbt.NBTTagList();
        for (int i = 0; i < 6; i++) {
            if (this.covers[i] != null) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setByte("side", (byte) i);
                this.covers[i].writeToNBT(entry);
                coverList.appendTag(entry);
            }
        }
        tag.setTag("covers", coverList);
    }

    @Override
    protected void updateEntityServer() {
        super.updateEntityServer();
        // Equalizing with six neighbours every tick is the main cost of a
        // large pipe network. Run passes every 4 ticks, staggered by
        // position, with 4x budgets so average flow rates are unchanged.
        int stagger = (this.xCoord * 31 + this.yCoord * 7 + this.zCoord * 17) & 3;
        if (((this.worldObj.getTotalWorldTime() + stagger) & 3) != 0) {
            return;
        }
        runPumpCovers();
        FluidStack fluid = this.tank.getFluid();
        if (fluid == null || fluid.amount <= 0) {
            // Still pull from fuller neighbors.
            pullFromNeighbors();
            return;
        }
        int budget = TYPE_RATE[this.pipeType] * 4;
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (budget <= 0) {
                break;
            }
            TileEntity te = getNeighbor(dir);
            if (te == null || !canPassivelyExchange(dir, te)) {
                continue;
            }
            if (te instanceof TileEntityFluidPipeAdded) {
                TileEntityFluidPipeAdded other = (TileEntityFluidPipeAdded) te;
                if (other.tank.getFluid() == null || fluidsEqual(other.tank.getFluid(), fluid)) {
                    int move = equalizationAmount(this.tank, other.tank, budget);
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

    /** Pump covers pull fluid from the faced handler into this pipe. */
    private void runPumpCovers() {
        for (int i = 0; i < 6; i++) {
            if (this.covers[i] == null
                    || this.tank.getFluidAmount() >= this.tank.getCapacity()) {
                continue;
            }
            ForgeDirection dir = ForgeDirection.getOrientation(i);
            TileEntity te = getNeighbor(dir);
            if (te == null || te instanceof TileEntityFluidPipeAdded
                    || !(te instanceof IFluidHandler)) {
                continue;
            }
            IFluidHandler handler = (IFluidHandler) te;
            int rate = ic2.core.item.logistics.ItemPumpCoverAdded.getRate(this.covers[i]) * 4;
            FluidStack drained = handler.drain(dir.getOpposite(), rate, false);
            if (drained == null || drained.amount <= 0) {
                continue;
            }
            if (this.tank.getFluid() != null && !fluidsEqual(this.tank.getFluid(), drained)) {
                continue;
            }
            // Drain only what actually fits; anything taken beyond the
            // headroom would be voided by the fill below.
            int want = Math.min(Math.min(rate, drained.amount),
                    this.tank.getCapacity() - this.tank.getFluidAmount());
            if (want <= 0) {
                continue;
            }
            FluidStack taken = handler.drain(dir.getOpposite(), want, true);
            if (taken != null) {
                this.tank.fill(taken, true);
            }
        }
    }

    private void pullFromNeighbors() {
        int budget = TYPE_RATE[this.pipeType] * 4;
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (budget <= 0 || this.tank.getFluidAmount() >= this.tank.getCapacity()) {
                break;
            }
            TileEntity te = getNeighbor(dir);
            if (te == null || te instanceof TileEntityFluidPipeAdded
                    || !(te instanceof IFluidHandler) || !canPassivelyExchange(dir, te)) {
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
            int want = Math.min(Math.min(budget, drained.amount),
                    this.tank.getCapacity() - this.tank.getFluidAmount());
            if (want <= 0) {
                break;
            }
            FluidStack taken = handler.drain(dir.getOpposite(), want, true);
            int filled = taken == null ? 0 : this.tank.fill(taken, true);
            budget -= filled;
        }
    }

    /** Pump-covered machine faces use only the directed, rate-limited pump path. */
    private boolean canPassivelyExchange(ForgeDirection dir, TileEntity target) {
        return target instanceof TileEntityFluidPipeAdded || this.covers[dir.ordinal()] == null;
    }

    /** Move toward equal fill ratios, rather than equal absolute fluid amounts. */
    private static int equalizationAmount(FluidTank source, FluidTank target, int budget) {
        if (budget <= 0 || source.getCapacity() <= 0 || target.getCapacity() <= 0) return 0;
        long difference = (long) source.getFluidAmount() * target.getCapacity()
                - (long) target.getFluidAmount() * source.getCapacity();
        if (difference <= 0) return 0;
        long amount = difference / ((long) source.getCapacity() + target.getCapacity());
        return (int) Math.max(0L, Math.min(Math.min((long) budget, amount),
                Math.min((long) source.getFluidAmount(), (long) target.getCapacity() - target.getFluidAmount())));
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
        return resource == null || resource.amount <= 0 ? 0 : this.tank.fill(resource, doFill);
    }

    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource == null || resource.amount <= 0 || (this.tank.getFluid() != null
                && !fluidsEqual(resource, this.tank.getFluid()))) {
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

}
