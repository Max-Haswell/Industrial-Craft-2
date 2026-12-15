package ic2test;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import ic2.core.block.kineticgenerator.tileentity.TileEntitySteamKineticGenerator;
import ic2.core.block.transport.TileEntityFluidPipeAdded;
import ic2.core.init.BlocksItems;
import ic2.core.init.InternalName;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

/** Test-only mod loaded by the dedicated-server smoke test, never shipped. */
@Mod(modid = "ic2fluidaudittest", version = "1", dependencies = "required-after:IC2")
public final class FluidTestMod {
    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static class Turbine extends TileEntitySteamKineticGenerator {
        void store(FluidStack stack) { this.SteamTank.setFluid(stack); }
        FluidStack contents() { return this.SteamTank.getFluid(); }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        FluidTankUtilTest.main(new String[0]);
        Fluid steam = BlocksItems.getFluid(InternalName.fluidSteam);
        Fluid hot = BlocksItems.getFluid(InternalName.fluidSuperheatedSteam);
        require(steam != null && hot != null && steam != hot, "IC2 steam fluids missing");
        Turbine turbine = new Turbine();
        turbine.store(new FluidStack(steam, 500));
        require(turbine.fill(ForgeDirection.NORTH, new FluidStack(hot, 100), false) == 0, "simulated incompatible turbine fill accepted");
        require(turbine.contents().getFluid() == steam && turbine.contents().amount == 500, "simulated turbine fill destroyed stored steam");
        require(turbine.fill(ForgeDirection.NORTH, new FluidStack(hot, 100), true) == 0, "incompatible turbine fill accepted");
        require(turbine.contents().getFluid() == steam && turbine.contents().amount == 500, "turbine fill destroyed stored steam");
        require(turbine.fill(ForgeDirection.NORTH, new FluidStack(steam, 100), false) == 100 && turbine.contents().amount == 500, "compatible simulation failed");
        require(turbine.fill(ForgeDirection.NORTH, new FluidStack(steam, 100), true) == 100 && turbine.contents().amount == 600, "compatible fill failed");
        TileEntityFluidPipeAdded pipe = new TileEntityFluidPipeAdded();
        pipe.setVariant(-1, 99);
        require(pipe.pipeType == 0 && pipe.pipeSize == 3 && pipe.tank.getCapacity() == TileEntityFluidPipeAdded.capacityFor(0, 3), "pipe variant bounds failed");
        pipe.tank.setFluid(new FluidStack(steam, 1000));
        pipe.setVariant(0, 0);
        require(pipe.tank.getFluidAmount() == pipe.tank.getCapacity(), "pipe capacity not clamped on resize");
        System.out.println("IC2 FLUID AUDIT TEST OK");
    }
}
