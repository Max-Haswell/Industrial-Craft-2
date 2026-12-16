package ic2test;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import ic2.api.recipe.IMachineRecipeManagerExt;
import ic2.api.recipe.RecipeInputItemStack;
import ic2.api.recipe.RecipeOutput;
import ic2.api.recipe.Recipes;
import ic2.core.block.kineticgenerator.tileentity.TileEntitySteamKineticGenerator;
import ic2.core.block.transport.TileEntityFluidPipeAdded;
import ic2.core.block.storage.tileentity.TileEntityTankAdded;
import ic2.core.block.steam.tileentity.TileEntityCokeKilnGrateAdded;
import ic2.core.block.steam.tileentity.TileEntityCokeKilnHatchAdded;
import ic2.core.block.steam.tileentity.TileEntityCokeKilnAdded;
import net.minecraft.item.ItemStack;
import ic2.core.block.machine.tileentity.TileEntityWeightedFluidDistributorAdded;
import ic2.core.block.machine.tileentity.TileEntitySteamRepressurizerAdded;
import ic2.core.block.machine.tileentity.TileEntityFluidElectrolyzer;
import ic2.core.block.machine.tileentity.TileEntitySteamGenerator;
import ic2.core.block.reactor.tileentity.TileEntityNuclearReactorElectric;
import ic2.core.init.AddedContent;
import ic2.core.util.FluidTankUtil;
import ic2.core.util.DirtyFluidTank;
import ic2.core.init.BlocksItems;
import ic2.core.init.InternalName;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.IFluidHandler;

/** Test-only mod loaded by the dedicated-server smoke test, never shipped. */
@Mod(modid = "ic2fluidaudittest", version = "1", dependencies = "required-after:IC2")
public final class FluidTestMod {
    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static class Turbine extends TileEntitySteamKineticGenerator {
        void store(FluidStack stack) { this.SteamTank.setFluid(stack); }
        FluidStack contents() { return this.SteamTank.getFluid(); }
        FluidTank waterTank() { return this.distilledwaterTank; }
        @Override public boolean facingMatchesDirection(ForgeDirection side) { return side == ForgeDirection.NORTH; }
        void output(int value) {
            try {
                java.lang.reflect.Field field = TileEntitySteamKineticGenerator.class.getDeclaredField("kUoutput");
                field.setAccessible(true);
                field.setInt(this, value);
            } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        }
    }

    private static class TestSteamGenerator extends TileEntitySteamGenerator {
        int requestedHeat;
        @Override protected int requestHeat(int amount) {
            requestedHeat = amount;
            return amount;
        }
    }

    private static void setGeneratorField(TileEntitySteamGenerator generator, String field, Object value)
            throws ReflectiveOperationException {
        java.lang.reflect.Field f = TileEntitySteamGenerator.class.getDeclaredField(field);
        f.setAccessible(true);
        f.set(generator, value);
    }

    private static FluidStack generateSteam(TestSteamGenerator generator) throws ReflectiveOperationException {
        java.lang.reflect.Method method = TileEntitySteamGenerator.class.getDeclaredMethod("getOutputfluid");
        method.setAccessible(true);
        return (FluidStack) method.invoke(generator);
    }

    private static void testSteamGeneratorAmounts() {
        try {
            TestSteamGenerator generator = new TestSteamGenerator();
            require(generator.WaterTank instanceof DirtyFluidTank, "steam generator tank does not track changes");
            require(!generator.canFill(ForgeDirection.NORTH, null), "steam generator accepted null fluid");
            setGeneratorField(generator, "inputmb", 1000);
            setGeneratorField(generator, "systemheat", 100.0F);
            generator.WaterTank.setFluid(new FluidStack(FluidRegistry.WATER, 1));
            FluidStack output = generateSteam(generator);
            require(output != null && output.getFluid() == BlocksItems.getFluid(InternalName.fluidSteam)
                    && output.amount == 100 && generator.WaterTank.getFluidAmount() == 0
                    && generator.requestedHeat == 100, "steam output did not match available water");
            setGeneratorField(generator, "pressurevalve", 220);
            setGeneratorField(generator, "systemheat", 374.0F);
            generator.WaterTank.setFluid(new FluidStack(FluidRegistry.WATER, 3));
            output = generateSteam(generator);
            require(output != null && output.getFluid() == BlocksItems.getFluid(InternalName.fluidSuperheatedSteam)
                    && output.amount == 300 && generator.WaterTank.getFluidAmount() == 0
                    && generator.requestedHeat == 600, "superheated output did not match available water");
            generator.WaterTank.setFluid(new FluidStack(FluidRegistry.WATER, 1200));
            output = generateSteam(generator);
            require(output != null && output.amount == 100000 && generator.WaterTank.getFluidAmount() == 200
                    && generator.requestedHeat == 200000, "configured water limit was not respected");
            NBTTagCompound bad = new NBTTagCompound();
            setTag(bad, "WaterTank", tankTag(FluidRegistry.WATER, -20));
            loadTile(generator, bad);
            require(generator.WaterTank.getFluid() == null, "generator loaded negative water");
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static class TrackedTank extends DirtyFluidTank {
        int dirtyCount;
        TrackedTank() { super(1000, new TileEntityTankAdded.Base()); }
        @Override protected void onContentsChanged() { dirtyCount++; }
    }

    private static void setTag(NBTTagCompound parent, String key, NBTTagCompound child) {
        try {
            NBTTagCompound.class.getMethod("func_74782_a", String.class, NBTBase.class).invoke(parent, key, child);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static void loadTile(TileEntity tile, NBTTagCompound tag) {
        try {
            tile.getClass().getMethod("func_145839_a", NBTTagCompound.class).invoke(tile, tag);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static NBTTagCompound tankTag(Fluid fluid, int amount) {
        NBTTagCompound tag = new NBTTagCompound();
        new FluidStack(fluid, amount).writeToNBT(tag);
        return tag;
    }

    private static void testKilnCompletion(TileEntityCokeKilnGrateAdded grate) {
        try {
            TileEntityCokeKilnAdded kiln = new TileEntityCokeKilnAdded();
            TileEntityCokeKilnHatchAdded hatch = new TileEntityCokeKilnHatchAdded();
            hatch.inventory.put(new ItemStack(AddedContent.coalCoke, 2));
            Class<?> recipeType = Class.forName("ic2.core.block.steam.tileentity.TileEntityCokeKilnAdded$Recipe");
            java.lang.reflect.Constructor<?> constructor = recipeType.getDeclaredConstructor(ItemStack.class, int.class);
            constructor.setAccessible(true);
            Object recipe = constructor.newInstance(new ItemStack(AddedContent.coalCoke), 500);
            java.lang.reflect.Method finish = TileEntityCokeKilnAdded.class.getDeclaredMethod("finishWork",
                    TileEntityCokeKilnHatchAdded.class, TileEntityCokeKilnGrateAdded.class, recipeType);
            finish.setAccessible(true);
            finish.invoke(kiln, hatch, grate, recipe);
            require(ItemStack.class.getField("field_77994_a").getInt(hatch.inventory.get()) == 1, "kiln did not consume input");
            require(kiln.outputSlot.get() != null && ItemStack.class.getField("field_77994_a").getInt(kiln.outputSlot.get()) == 1,
                    "kiln did not produce output");
            require(grate.tank.getFluidAmount() == 500, "kiln creosote output incorrect");
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static void testPipeFlow() {
        try {
            java.lang.reflect.Method balance = TileEntityFluidPipeAdded.class.getDeclaredMethod(
                    "equalizationAmount", FluidTank.class, FluidTank.class, int.class);
            balance.setAccessible(true);
            FluidTank small = new FluidTank(400);
            FluidTank large = new FluidTank(9600);
            small.setFluid(new FluidStack(FluidRegistry.WATER, 400));
            large.setFluid(new FluidStack(FluidRegistry.WATER, 500));
            require(((Integer) balance.invoke(null, small, large, 1000)) == 364,
                    "pipes did not balance by fill ratio");
            require(((Integer) balance.invoke(null, large, small, 1000)) == 0,
                    "pipes flowed toward the fuller ratio");
            require(((Integer) balance.invoke(null, small, large, 50)) == 50,
                    "pipe balancing ignored the budget");
            TileEntityFluidPipeAdded pipe = new TileEntityFluidPipeAdded();
            TileEntityTankAdded.Base neighbor = new TileEntityTankAdded.Base();
            java.lang.reflect.Method passive = TileEntityFluidPipeAdded.class.getDeclaredMethod(
                    "canPassivelyExchange", ForgeDirection.class, TileEntity.class);
            passive.setAccessible(true);
            require((Boolean) passive.invoke(pipe, ForgeDirection.NORTH, neighbor), "uncovered face blocked");
            pipe.setCover(ForgeDirection.NORTH.ordinal(), new ItemStack(AddedContent.pumpCoverItem));
            require(!(Boolean) passive.invoke(pipe, ForgeDirection.NORTH, neighbor),
                    "pump-covered face allowed passive flow back to source");
            require((Boolean) passive.invoke(pipe, ForgeDirection.SOUTH, neighbor), "cover affected another face");
            require((Boolean) passive.invoke(pipe, ForgeDirection.NORTH, new TileEntityFluidPipeAdded()),
                    "cover changed pipe-to-pipe connectivity");
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static void checkNegative(IFluidHandler handler, FluidTank tank, Fluid fluid, boolean fillAllowed) {
        require(fluid != null, "missing test fluid");
        tank.setFluid(new FluidStack(fluid, 100));
        if (fillAllowed) {
            require(handler.fill(ForgeDirection.NORTH, new FluidStack(fluid, 10), false) == 10, "positive fill simulation failed");
            require(handler.fill(ForgeDirection.NORTH, new FluidStack(fluid, -10), true) == 0, "negative fill accepted");
            require(tank.getFluidAmount() == 100, "negative fill changed tank");
        }
        require(handler.drain(ForgeDirection.NORTH, -10, true) == null, "negative amount drain accepted");
        require(handler.drain(ForgeDirection.NORTH, new FluidStack(fluid, -10), true) == null, "negative stack drain accepted");
        require(tank.getFluidAmount() == 100, "negative drain changed tank");
        require(handler.drain(ForgeDirection.NORTH, 0, true) == null, "zero drain accepted");
        require(tank.getFluidAmount() == 100, "zero drain changed tank");
    }

    // Reproduce the user's startup conflict before IC2 registers its added recipes.
    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        ItemStack pearl = new ItemStack(GameRegistry.findItem("minecraft", "ender_pearl"));
        boolean added = ((IMachineRecipeManagerExt) Recipes.macerator).addRecipe(
                new RecipeInputItemStack(pearl), null, false, new ItemStack(AddedContent.coalCoke));
        require(added, "could not install pre-existing macerator recipe for conflict test");
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        RecipeOutput existing = Recipes.macerator.getOutputFor(
                new ItemStack(GameRegistry.findItem("minecraft", "ender_pearl")), false);
        require(existing != null && existing.items.size() == 1
                && new RecipeInputItemStack(new ItemStack(AddedContent.coalCoke)).matches(existing.items.get(0)),
                "conflicting added recipe overwrote the existing macerator output");
        RecipeOutput added = Recipes.macerator.getOutputFor(
                new ItemStack(GameRegistry.findItem("minecraft", "ender_eye")), false);
        require(added != null && added.items.size() == 1
                && new RecipeInputItemStack(new ItemStack(AddedContent.enderEyeDust)).matches(added.items.get(0)),
                "nonconflicting added macerator recipe missing");
        FluidTankUtilTest.main(new String[0]);
        testPipeFlow();
        testSteamGeneratorAmounts();
        Fluid steam = BlocksItems.getFluid(InternalName.fluidSteam);
        Fluid hot = BlocksItems.getFluid(InternalName.fluidSuperheatedSteam);
        require(steam != null && hot != null && steam != hot, "IC2 steam fluids missing");
        Turbine turbine = new Turbine();
        turbine.output(100);
        require(turbine.requestkineticenergy(ForgeDirection.NORTH, 20) == 20, "turbine exceeded requested kinetic energy");
        require(turbine.requestkineticenergy(ForgeDirection.NORTH, 0) == 0, "turbine supplied a zero request");
        require(turbine.requestkineticenergy(ForgeDirection.NORTH, -1) == 0, "turbine supplied a negative request");
        require(turbine.requestkineticenergy(ForgeDirection.SOUTH, 100) == 0, "turbine supplied wrong side");
        Turbine partial = new Turbine() {
            @Override public int fill(ForgeDirection side, FluidStack resource, boolean doFill) {
                return doFill ? 3 : resource.amount;
            }
        };
        FluidStack offered = new FluidStack(steam, 10);
        require(FluidTankUtil.fillActual(partial, ForgeDirection.NORTH, offered) == 3 && offered.amount == 10,
                "actual accepted steam not accounted for");
        turbine.store(new FluidStack(steam, 500));
        require(turbine.fill(ForgeDirection.NORTH, new FluidStack(hot, 100), false) == 0, "simulated incompatible turbine fill accepted");
        require(turbine.contents().getFluid() == steam && turbine.contents().amount == 500, "simulated turbine fill destroyed stored steam");
        require(turbine.fill(ForgeDirection.NORTH, new FluidStack(hot, 100), true) == 0, "incompatible turbine fill accepted");
        require(turbine.contents().getFluid() == steam && turbine.contents().amount == 500, "turbine fill destroyed stored steam");
        require(turbine.fill(ForgeDirection.NORTH, new FluidStack(steam, 100), false) == 100 && turbine.contents().amount == 500, "compatible simulation failed");
        require(turbine.fill(ForgeDirection.NORTH, new FluidStack(steam, 100), true) == 100 && turbine.contents().amount == 600, "compatible fill failed");
        TrackedTank tracked = new TrackedTank();
        require(tracked.fill(new FluidStack(steam, 20), false) == 20 && tracked.dirtyCount == 0,
                "tank simulation marked chunk dirty");
        require(tracked.fill(new FluidStack(steam, 20), true) == 20 && tracked.dirtyCount == 1,
                "real tank fill did not mark chunk dirty");
        require(tracked.drain(5, false).amount == 5 && tracked.dirtyCount == 1,
                "tank drain simulation marked chunk dirty");
        require(tracked.drain(5, true).amount == 5 && tracked.dirtyCount == 2,
                "real tank drain did not mark chunk dirty");
        TileEntityTankAdded.Base savedTank = new TileEntityTankAdded.Base();
        require(savedTank.tank instanceof DirtyFluidTank, "storage tank does not track changes");
        NBTTagCompound invalidTank = new NBTTagCompound();
        setTag(invalidTank, "contents", tankTag(steam, -20));
        loadTile(savedTank, invalidTank);
        require(savedTank.tank.getFluid() == null, "tank loaded a negative fluid amount");
        require(savedTank.fill(ForgeDirection.NORTH, new FluidStack(steam, 10), true) == 10
                && savedTank.tank.getFluidAmount() == 10, "tank lost fluid after invalid NBT");
        TileEntityFluidPipeAdded pipe = new TileEntityFluidPipeAdded();
        pipe.setVariant(-1, 99);
        require(pipe.pipeType == 0 && pipe.pipeSize == 3 && pipe.tank.getCapacity() == TileEntityFluidPipeAdded.capacityFor(0, 3), "pipe variant bounds failed");
        pipe.tank.setFluid(new FluidStack(steam, 1000));
        pipe.setVariant(0, 0);
        require(pipe.tank.getFluidAmount() == pipe.tank.getCapacity(), "pipe capacity not clamped on resize");
        checkNegative(pipe, pipe.tank, steam, true);
        TileEntityTankAdded tank = new TileEntityTankAdded.Base();
        checkNegative(tank, tank.tank, steam, true);
        TileEntityWeightedFluidDistributorAdded distributor = new TileEntityWeightedFluidDistributorAdded();
        checkNegative(distributor, distributor.tank, steam, true);
        TileEntityCokeKilnGrateAdded grate = new TileEntityCokeKilnGrateAdded();
        checkNegative(grate, grate.tank, AddedContent.creosote, true);
        require(grate.tank instanceof DirtyFluidTank, "kiln grate tank does not track changes");
        NBTTagCompound invalidGrate = new NBTTagCompound();
        setTag(invalidGrate, "fluidTank", tankTag(AddedContent.creosote, -10));
        loadTile(grate, invalidGrate);
        require(grate.tank.getFluid() == null, "kiln grate loaded a negative amount");
        testKilnCompletion(grate);
        TileEntitySteamRepressurizerAdded repressurizer = new TileEntitySteamRepressurizerAdded();
        checkNegative(repressurizer, repressurizer.input, steam, true);
        require(repressurizer.fill(ForgeDirection.NORTH, new FluidStack(steam, 10), true) == 10
                && repressurizer.input.getFluidAmount() == 110, "repressurizer failed to accept IC2 steam");
        repressurizer.input.setFluid(null);
        require(repressurizer.fill(ForgeDirection.NORTH, new FluidStack(hot, 20), true) == 20
                && repressurizer.input.getFluid().getFluid() == hot, "repressurizer failed to accept superheated steam");
        NBTTagCompound invalidDistributor = new NBTTagCompound();
        setTag(invalidDistributor, "tank", tankTag(steam, -20));
        loadTile(distributor, invalidDistributor);
        require(distributor.tank.getFluid() == null, "distributor loaded a negative amount");
        NBTTagCompound invalidRepressurizer = new NBTTagCompound();
        setTag(invalidRepressurizer, "input", tankTag(steam, -20));
        setTag(invalidRepressurizer, "output", tankTag(steam, 20000));
        loadTile(repressurizer, invalidRepressurizer);
        require(repressurizer.input.getFluid() == null && repressurizer.output.getFluidAmount() == repressurizer.output.getCapacity(),
                "repressurizer NBT bounds failed");
        TileEntityFluidElectrolyzer electrolyzer = new TileEntityFluidElectrolyzer();
        checkNegative(electrolyzer, electrolyzer.hydrogenTank, AddedContent.hydrogen, false);
        electrolyzer.inputTank.setFluid(new FluidStack(FluidRegistry.WATER, 100));
        require(electrolyzer.fill(ForgeDirection.NORTH, new FluidStack(FluidRegistry.WATER, -10), true) == 0
                && electrolyzer.inputTank.getFluidAmount() == 100, "electrolyzer negative water fill changed tank");
        checkNegative(turbine, turbine.waterTank(), FluidRegistry.WATER, true);
        TileEntitySteamGenerator steamGenerator = new TileEntitySteamGenerator();
        steamGenerator.WaterTank.setFluid(new FluidStack(FluidRegistry.WATER, 100));
        require(steamGenerator.fill(ForgeDirection.NORTH, null, true) == 0, "steam generator null fill accepted");
        require(steamGenerator.fill(ForgeDirection.NORTH, new FluidStack(FluidRegistry.WATER, -10), true) == 0
                && steamGenerator.WaterTank.getFluidAmount() == 100, "steam generator negative fill changed tank");
        TileEntityNuclearReactorElectric reactor = new TileEntityNuclearReactorElectric();
        checkNegative(reactor, reactor.outputTank, steam, false);
        require(reactor.fill(ForgeDirection.NORTH, null, true) == 0, "reactor null fill accepted");
        System.out.println("IC2 FLUID AUDIT TEST OK");
    }
}
