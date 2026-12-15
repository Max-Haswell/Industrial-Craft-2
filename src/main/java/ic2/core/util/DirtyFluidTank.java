package ic2.core.util;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/** A tank whose real content changes mark its owning tile for chunk saving. */
public class DirtyFluidTank extends FluidTank {
    private final TileEntity owner;

    public DirtyFluidTank(int capacity, TileEntity owner) {
        super(capacity);
        this.owner = owner;
    }

    protected void onContentsChanged() {
        this.owner.markDirty();
    }

    @Override
    public int fill(FluidStack resource, boolean doFill) {
        int filled = super.fill(resource, doFill);
        if (doFill && filled > 0) this.onContentsChanged();
        return filled;
    }

    @Override
    public FluidStack drain(int amount, boolean doDrain) {
        FluidStack drained = super.drain(amount, doDrain);
        if (doDrain && drained != null && drained.amount > 0) this.onContentsChanged();
        return drained;
    }
}
