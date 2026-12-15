import ic2.core.util.FluidTankUtil;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

/** Regression tests for fluid simulation, incompatible inputs, and capacity bounds. */
public class FluidTankUtilTest {
    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        // Populate vanilla blocks before Forge's FluidRegistry references water/lava.
        net.minecraft.init.Bootstrap.func_151354_b();
        Fluid a = new Fluid("ic2_audit_fluid_a");
        Fluid b = new Fluid("ic2_audit_fluid_b");
        FluidRegistry.registerFluid(a);
        FluidRegistry.registerFluid(b);
        FluidTank tank = new FluidTank(1000);
        require(FluidTankUtil.fillCompatible(tank, new FluidStack(a, 300), true) == 300, "initial fill failed");
        require(FluidTankUtil.fillCompatible(tank, new FluidStack(b, 200), false) == 0, "simulation accepted incompatible fluid");
        require(tank.getFluid().getFluid() == a && tank.getFluidAmount() == 300, "simulation changed stored fluid");
        require(FluidTankUtil.fillCompatible(tank, new FluidStack(b, 200), true) == 0, "accepted incompatible fluid");
        require(tank.getFluid().getFluid() == a && tank.getFluidAmount() == 300, "actual fill replaced stored fluid");
        require(FluidTankUtil.fillCompatible(tank, new FluidStack(a, 200), false) == 200 && tank.getFluidAmount() == 300, "same-fluid simulation changed tank");
        require(FluidTankUtil.fillCompatible(tank, new FluidStack(a, 200), true) == 200 && tank.getFluidAmount() == 500, "same-fluid fill failed");
        require(FluidTankUtil.fillCompatible(tank, new FluidStack(a, -1), true) == 0 && tank.getFluidAmount() == 500, "negative fill changed tank");
        tank.setFluid(new FluidStack(a, 1500));
        FluidTankUtil.clampContents(tank);
        require(tank.getFluidAmount() == 1000, "overfilled tank not clamped");
        tank.getFluid().amount = -1;
        FluidTankUtil.clampContents(tank);
        require(tank.getFluid() == null, "negative contents not cleared");
        System.out.println("FLUID TANK TEST OK");
    }
}
