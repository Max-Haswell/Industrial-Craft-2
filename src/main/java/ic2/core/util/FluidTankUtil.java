package ic2.core.util;

import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/** Helpers for non-destructive interaction with Forge 1.7.10 fluid tanks. */
public final class FluidTankUtil {
    private FluidTankUtil() {
    }

    /** Fill without replacing a different fluid or mutating the tank during simulation. */
    public static int fillCompatible(FluidTank tank, FluidStack resource, boolean doFill) {
        if (tank == null || resource == null || resource.amount <= 0) return 0;
        return tank.fill(resource, doFill);
    }

    /** Bound contents loaded from untrusted NBT or copied to a smaller tank. */
    public static void clampContents(FluidTank tank) {
        FluidStack fluid = tank.getFluid();
        if (fluid != null) {
            if (fluid.amount <= 0) tank.setFluid(null);
            else if (fluid.amount > tank.getCapacity()) fluid.amount = tank.getCapacity();
        }
    }
}
