package ic2.core.init;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.IFuelHandler;
import cpw.mods.fml.common.registry.GameRegistry;
import ic2.api.item.ElectricItem;
import ic2.api.recipe.IRecipeInput;
import ic2.api.recipe.RecipeInputItemStack;
import ic2.api.recipe.Recipes;
import ic2.core.Ic2Items;
import ic2.core.Ic2Fluid;
import ic2.core.block.BlockAddedFluid;
import ic2.core.block.BlockElectrolyzer;
import ic2.core.block.BlockAddedMetal;
import ic2.core.item.ItemAdded;
import ic2.core.item.ItemFluidCell;
import ic2.core.item.ItemIC2FluidContainer;
import ic2.core.item.ItemIodineTablet;
import ic2.core.item.armor.jetpack.JetpackAttachmentRecipe;
import ic2.core.item.armor.jetpack.JetpackHandler;
import ic2.core.item.reactor.ItemHeatpack;
import ic2.core.item.reactor.ItemIridiumReflector;
import ic2.core.block.machine.tileentity.TileEntityFluidElectrolyzer;
import ic2.core.item.resources.ItemBronzeRotor;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialLiquid;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.RecipeSorter.Category;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Content ported from IC2 2.8.222 (MC 1.12.2) that does not exist in the
 * upstream 2.2.828 build: new items/blocks cannot use the fixed upstream
 * InternalName enum, so they live here and register by name. Registration
 * order mirrors BlocksItems: initBlocks() and initItems() run from
 * BlocksItems.init(), loadRecipes() runs from IC2.init() after
 * Rezepte.loadRecipes(), when all machine recipe managers exist.
 */
public class AddedContent
{
	// Point 1: steel ingot (blast furnace: refined iron -> steel).
	public static Item steelIngot;

	// Point 2: steel block/plate/dense plate/item casing/shaft/cutting blade.
	public static Block steelBlock;
	public static Item steelPlate;
	public static Item steelDensePlate;
	public static Item steelCasing;
	public static Item steelShaft;
	public static Item steelCuttingBlade;

	// Point 3: silver block.
	public static Block silverBlock;

	// Point 11: hydrogen and oxygen fluids (electrolyzer products,
	// point 12). Registered through the upstream Ic2Fluid class but with
	// our own fluid block, since InternalName is fixed upstream.
	public static Fluid hydrogen;
	public static Fluid oxygen;

	// Point 13: creosote fluid (produced by the coke oven, point 22).
	public static Fluid creosote;

	// Point 14: heavy water fluid.
	public static Fluid heavyWater;

	// Point 15: milk as a fluid (milk powder from it, see loadRecipes).
	public static Fluid milk;

	// Point 12: fluid electrolyzer (water -> hydrogen + oxygen).
	public static Block electrolyzerBlock;

	// Point 34: beetroot item.
	public static Item beetrootItem;

	// Point 33: crop harvest items.
	public static Item bobsBerry;
	public static Item milkWartItem;
	public static Item oilBerryItem;

	// Point 31: advanced upgrades.
	// Point 38: creative generator (the debug item already exists in 828 as Ic2Items.debug).
	public static ic2.core.block.BlockCreativeGeneratorAdded creativeGeneratorBlock;

	public static Item advancedUpgradeItem;

	// Point 30: pump covers.
	public static Item pumpCoverItem;

	// Point 29: fluid pipes.
	public static Block fluidPipeBlock;

	// Point 28: reactor coolant injectors (RSH and LZH).
	public static Block rciRshBlock;
	public static Block rciLzhBlock;

	// Point 27: UU assembly bench.
	public static Block uuAssemblyBenchBlock;

	// Point 26: trading terminal.
	public static Block tradingTerminalBlock;

	// Point 25: batch crafter.
	public static Block batchCrafterBlock;

	// Point 24: industrial workbench.
	public static Block industrialWorkbenchBlock;

	// Point 23: steam re-pressurizer.
	public static Block steamRepressurizerBlock;

	// Point 22: coke kiln multiblock (controller, hatch, grate and
	// refractory bricks).
	public static Block refractoryBricks;
	public static Block cokeKilnBlock;
	public static Block cokeKilnHatchBlock;
	public static Block cokeKilnGrateBlock;

	// Point 21: weighted fluid distributor.
	public static Block weightedFluidDistributorBlock;

	// Point 20: weighted item distributor.
	public static Block weightedItemDistributorBlock;

	// Point 19: compact item buffer.
	public static Block compactBufferBlock;

	// Point 18: chunk loader.
	public static Block chunkLoaderBlock;

	// Point 17: tanks (base electric-style + four storage tiers,
	// contents stay in the drop).
	public static Block baseTank;
	public static Block bronzeTank;
	public static Block ironTank;
	public static Block steelTank;
	public static Block iridiumTank;

	// Point 16: storage boxes (five tiers, contents stay in the drop).
	public static Block woodenStorageBox;
	public static Block bronzeStorageBox;
	public static Block ironStorageBox;
	public static Block steelStorageBox;
	public static Block iridiumStorageBox;

	// Point 10: jetpack attachment plate + attaching jetpacks to armor.
	public static Item jetpackAttachmentPlate;

	// Point 9: heating cell (heatpack).
	public static Item heatpack;

	// Point 8: iridium neutron reflector.
	public static Item iridiumReflector;

	// Point 7: iodine tablet (cures radiation) and its iodine intermediate.
	public static Item iodine;
	public static Item iodineTablet;

	// Point 6: coal coke item (full production arrives with the coke kiln).
	public static Item coalCoke;

	// Point 5: bronze kinetics (rotor, rotor blade, shaft).
	public static Item bronzeRotor;
	public static Item bronzeRotorBlade;
	public static Item bronzeShaft;

	// Point 4: new dusts (emerald + tiny pile, ender eye, ender pearl,
	// netherrack, milk powder, hydrated tin).
	public static Item emeraldDust;
	public static Item smallEmeraldDust;
	public static Item enderEyeDust;
	public static Item enderPearlDust;
	public static Item netherrackDust;
	public static Item milkPowder;
	public static Item hydratedTinDust;

	public static void initBlocks()
	{
		steelBlock = new BlockAddedMetal("blockSteel", "resource/steel_block");
		silverBlock = new BlockAddedMetal("blockSilver", "resource/silver_block");
		electrolyzerBlock = new BlockElectrolyzer();
		GameRegistry.registerTileEntity(TileEntityFluidElectrolyzer.class, "FluidElectrolyzer");
		woodenStorageBox = new ic2.core.block.BlockStorageBox("wooden_storage_box", 27, 0x9F844D, false, 1.0F, 10.0F, Material.wood);
		bronzeStorageBox = new ic2.core.block.BlockStorageBox("bronze_storage_box", 45, 0xFF8000, false, 1.0F, 15.0F, Material.iron);
		ironStorageBox = new ic2.core.block.BlockStorageBox("iron_storage_box", 45, 0xC8C8C8, false, 1.0F, 15.0F, Material.iron);
		steelStorageBox = new ic2.core.block.BlockStorageBox("steel_storage_box", 63, 0x808080, false, 2.0F, 20.0F, Material.iron);
		iridiumStorageBox = new ic2.core.block.BlockStorageBox("iridium_storage_box", 126, 0xFFFFFF, true, 3.0F, 100.0F, Material.iron);
		GameRegistry.registerTileEntity(ic2.core.block.storage.tileentity.TileEntityStorageBox.Wooden.class, "StorageBoxWooden");
		GameRegistry.registerTileEntity(ic2.core.block.storage.tileentity.TileEntityStorageBox.Bronze.class, "StorageBoxBronze");
		GameRegistry.registerTileEntity(ic2.core.block.storage.tileentity.TileEntityStorageBox.Iron.class, "StorageBoxIron");
		GameRegistry.registerTileEntity(ic2.core.block.storage.tileentity.TileEntityStorageBox.Steel.class, "StorageBoxSteel");
		GameRegistry.registerTileEntity(ic2.core.block.storage.tileentity.TileEntityStorageBox.Iridium.class, "StorageBoxIridium");
		baseTank = new ic2.core.block.BlockTank("tank", 24000, 0xFFFFFF, true, 2.0F, 10.0F);
		bronzeTank = new ic2.core.block.BlockTank("bronze_tank", 32000, 0xFF8000, false, 3.0F, 15.0F);
		ironTank = new ic2.core.block.BlockTank("iron_tank", 32000, 0xC8C8C8, false, 3.0F, 15.0F);
		steelTank = new ic2.core.block.BlockTank("steel_tank", 128000, 0x808080, false, 4.0F, 20.0F);
		iridiumTank = new ic2.core.block.BlockTank("iridium_tank", 1024000, 0xE8E8FF, false, 5.0F, 100.0F);
		GameRegistry.registerTileEntity(ic2.core.block.storage.tileentity.TileEntityTankAdded.Base.class, "Tank");
		GameRegistry.registerTileEntity(ic2.core.block.storage.tileentity.TileEntityTankAdded.Bronze.class, "TankBronze");
		GameRegistry.registerTileEntity(ic2.core.block.storage.tileentity.TileEntityTankAdded.Iron.class, "TankIron");
		GameRegistry.registerTileEntity(ic2.core.block.storage.tileentity.TileEntityTankAdded.Steel.class, "TankSteel");
		GameRegistry.registerTileEntity(ic2.core.block.storage.tileentity.TileEntityTankAdded.Iridium.class, "TankIridium");
		chunkLoaderBlock = new ic2.core.block.BlockChunkLoader();
		GameRegistry.registerTileEntity(ic2.core.block.machine.tileentity.TileEntityChunkLoaderAdded.class, "ChunkLoaderAdded");
		compactBufferBlock = new ic2.core.block.BlockCompactBuffer();
		GameRegistry.registerTileEntity(ic2.core.block.machine.tileentity.TileEntityCompactBuffer.class, "CompactItemBuffer");
		weightedItemDistributorBlock = new ic2.core.block.BlockWeightedDistributor(false);
		GameRegistry.registerTileEntity(ic2.core.block.machine.tileentity.TileEntityWeightedItemDistributorAdded.class, "WeightedItemDistributorAdded");
		weightedFluidDistributorBlock = new ic2.core.block.BlockWeightedDistributor(true);
		GameRegistry.registerTileEntity(ic2.core.block.machine.tileentity.TileEntityWeightedFluidDistributorAdded.class, "WeightedFluidDistributorAdded");
		refractoryBricks = new ic2.core.block.BlockAddedMetal("refractory_bricks", "steam/refractory_bricks");
		cokeKilnBlock = new ic2.core.block.BlockCokeKiln();
		cokeKilnHatchBlock = new ic2.core.block.BlockCokeKilnPart(false);
		cokeKilnGrateBlock = new ic2.core.block.BlockCokeKilnPart(true);
		GameRegistry.registerTileEntity(ic2.core.block.steam.tileentity.TileEntityCokeKilnAdded.class, "CokeKilnAdded");
		GameRegistry.registerTileEntity(ic2.core.block.steam.tileentity.TileEntityCokeKilnHatchAdded.class, "CokeKilnHatchAdded");
		GameRegistry.registerTileEntity(ic2.core.block.steam.tileentity.TileEntityCokeKilnGrateAdded.class, "CokeKilnGrateAdded");
		steamRepressurizerBlock = new ic2.core.block.BlockSteamRepressurizer();
		GameRegistry.registerTileEntity(ic2.core.block.machine.tileentity.TileEntitySteamRepressurizerAdded.class, "SteamRepressurizerAdded");
		industrialWorkbenchBlock = new ic2.core.block.BlockIndustrialWorkbench();
		GameRegistry.registerTileEntity(ic2.core.block.machine.tileentity.TileEntityIndustrialWorkbenchAdded.class, "IndustrialWorkbenchAdded");
		batchCrafterBlock = new ic2.core.block.BlockBatchCrafter();
		GameRegistry.registerTileEntity(ic2.core.block.machine.tileentity.TileEntityBatchCrafterAdded.class, "BatchCrafterAdded");
		tradingTerminalBlock = new ic2.core.block.BlockTradingTerminal();
		GameRegistry.registerTileEntity(ic2.core.block.personal.TileEntityTradingTerminalAdded.class, "TradingTerminalAdded");
		uuAssemblyBenchBlock = new ic2.core.block.BlockUuAssemblyBench();
		GameRegistry.registerTileEntity(ic2.core.block.machine.tileentity.TileEntityUuAssemblyBenchAdded.class, "UuAssemblyBenchAdded");
		rciRshBlock = new ic2.core.block.BlockReactorCoolantInjector(false);
		rciLzhBlock = new ic2.core.block.BlockReactorCoolantInjector(true);
		GameRegistry.registerTileEntity(ic2.core.block.reactor.tileentity.TileEntityRciRshAdded.class, "RciRshAdded");
		GameRegistry.registerTileEntity(ic2.core.block.reactor.tileentity.TileEntityRciLzhAdded.class, "RciLzhAdded");
		fluidPipeBlock = new ic2.core.block.BlockFluidPipe();
		creativeGeneratorBlock = new ic2.core.block.BlockCreativeGeneratorAdded();
		GameRegistry.registerTileEntity(ic2.core.block.machine.tileentity.TileEntityCreativeGeneratorAdded.class, "CreativeGeneratorAdded");
		GameRegistry.registerTileEntity(ic2.core.block.transport.TileEntityFluidPipeAdded.class, "FluidPipeAdded");
		net.minecraftforge.common.ForgeChunkManager.setForcedChunkLoadingCallback(ic2.core.IC2.getInstance(),
				new net.minecraftforge.common.ForgeChunkManager.LoadingCallback()
				{
					public void ticketsLoaded(java.util.List<net.minecraftforge.common.ForgeChunkManager.Ticket> tickets, net.minecraft.world.World world)
					{
						for (net.minecraftforge.common.ForgeChunkManager.Ticket ticket : tickets)
						{
							net.minecraft.nbt.NBTTagCompound data = ticket.getModData();
							net.minecraft.tileentity.TileEntity te = world.getTileEntity(data.getInteger("x"), data.getInteger("y"), data.getInteger("z"));
							if (te instanceof ic2.core.block.machine.tileentity.TileEntityChunkLoaderAdded)
							{
								((ic2.core.block.machine.tileentity.TileEntityChunkLoaderAdded) te).attachTicket(ticket);
							}
						}
					}
				});
		initFluids();
	}

	public static void initFluids()
	{
		// Same steam-like gas material the upstream fluids use.
		Material gas = new MaterialLiquid(MapColor.silverColor);
		hydrogen = registerAddedFluid("fluidHydrogen", gas, 14474460, 0, 500, 0, 300, true);
		oxygen = registerAddedFluid("fluidOxygen", gas, 14474460, 0, 500, 0, 300, true);
		creosote = registerAddedFluid("fluidCreosote", Material.water, 4012298, 10000, 50000, 0, 300, false);
		heavyWater = registerAddedFluid("fluidHeavyWater", Material.water, 4413173, 1000, 1000, 0, 300, false);
		milk = registerAddedFluid("fluidMilk", Material.water, 16579836, 1050, 1000, 0, 300, false);
	}

	/**
	 * Registers a fluid the way BlocksItems.registerIC2fluid does for the
	 * upstream fluids (name "ic2" + lowercased suffix, Ic2Fluid instance,
	 * fluid block, block-derived unlocalized name), except that the block
	 * is our BlockAddedFluid because InternalName cannot be extended.
	 */
	private static Fluid registerAddedFluid(String name, Material material, int color, int density, int viscosity, int luminosity, int temperature, boolean isGaseous)
	{
		String fluidName = "ic2" + name.substring("fluid".length()).toLowerCase(Locale.ENGLISH);
		Fluid fluid = new Ic2Fluid(fluidName).setDensity(density).setViscosity(viscosity).setLuminosity(luminosity).setTemperature(temperature).setGaseous(isGaseous);
		if (!FluidRegistry.registerFluid(fluid))
		{
			return FluidRegistry.getFluid(fluidName);
		}

		Block block = new BlockAddedFluid(name, fluid, material, color, isGaseous);
		fluid.setBlock(block);
		fluid.setUnlocalizedName(block.getUnlocalizedName());
		return fluid;
	}

	public static void initItems()
	{
		OreDictionary.registerOre("blockSilver", new ItemStack(silverBlock));
		beetrootItem = new ic2.core.item.ItemAddedFood("itemBeetroot", "crop/beetroot", 1, 0.6F);
	bobsBerry = new ItemAdded("itemBobsBerry", "crop/bobs_yer_uncle_ranks_berry");
	milkWartItem = new ItemAdded("itemMilkWart", "crop/milk_wart");
	oilBerryItem = new ItemAdded("itemOilBerry", "crop/oil_berry");
	advancedUpgradeItem = new ic2.core.item.upgrade.ItemAdvancedUpgradeAdded();
	pumpCoverItem = new ic2.core.item.logistics.ItemPumpCoverAdded();
	steelIngot = new ItemAdded("itemIngotSteel", "resource/ingot/steel");
		steelPlate = new ItemAdded("itemPlateSteel", "resource/plate/steel");
		steelDensePlate = new ItemAdded("itemDensePlateSteel", "resource/plate/dense_steel");
		steelCasing = new ItemAdded("itemCasingSteel", "resource/casing/steel");
		steelShaft = new ItemAdded("itemShaftSteel", "crafting/steel_shaft");
		steelCuttingBlade = new ItemAdded("itemBlockCuttingBladeSteel", "crafting/steel_block_cutting_blade");
		emeraldDust = new ItemAdded("itemDustEmerald", "resource/dust/emerald");
		smallEmeraldDust = new ItemAdded("itemDustEmeraldSmall", "resource/dust/small_emerald");
		enderEyeDust = new ItemAdded("itemDustEnderEye", "resource/dust/ender_eye");
		enderPearlDust = new ItemAdded("itemDustEnderPearl", "resource/dust/ender_pearl");
		netherrackDust = new ItemAdded("itemDustNetherrack", "resource/dust/netherrack");
		milkPowder = new ItemAdded("itemDustMilk", "resource/dust/milk");
		hydratedTinDust = new ItemAdded("itemDustTinHydrated", "resource/dust/tin_hydrated");
		OreDictionary.registerOre("dustEmerald", new ItemStack(emeraldDust));
		OreDictionary.registerOre("dustTinyEmerald", new ItemStack(smallEmeraldDust));
		OreDictionary.registerOre("dustEnderEye", new ItemStack(enderEyeDust));
		OreDictionary.registerOre("dustEnderPearl", new ItemStack(enderPearlDust));
		OreDictionary.registerOre("dustNetherrack", new ItemStack(netherrackDust));
		OreDictionary.registerOre("dustMilk", new ItemStack(milkPowder));
		OreDictionary.registerOre("dustHydratedTin", new ItemStack(hydratedTinDust));
		bronzeRotor = new ItemBronzeRotor();
		bronzeRotorBlade = new ItemAdded("itemRotorBladeBronze", "crafting/bronze_rotor_blade");
		bronzeShaft = new ItemAdded("itemShaftBronze", "crafting/bronze_shaft");
		coalCoke = new ItemAdded("itemCoalCoke", "resource/coke");
		OreDictionary.registerOre("fuelCoke", new ItemStack(coalCoke));
		GameRegistry.registerFuelHandler(new CokeFuelHandler());
		iodine = new ItemAdded("itemIodine", "resource/iodine");
		iodineTablet = new ItemIodineTablet();
		iridiumReflector = new ItemIridiumReflector();
		heatpack = new ItemHeatpack();
		jetpackAttachmentPlate = new ItemAdded("itemJetpackAttachmentPlate", "crafting/jetpack_attachment_plate");
		ElectricItem.registerBackupManager(JetpackHandler.instance);
		FMLCommonHandler.instance().bus().register(JetpackHandler.instance);
		MinecraftForge.EVENT_BUS.register(JetpackHandler.instance);
	}

	/** Point 33: crops ported from 2.8.222 (ids 40+ avoid the 0-28 range of 828). */
	public static void initCrops()
	{
		ic2.core.crop.GenericCropAdded[] cards = {
			new ic2.core.crop.GenericCropAdded("blazereed", "Mr. Brain", 6, new int[]{0,4,1,0,0}, new String[]{"Fire","Blaze","Reed","Sulfur"}, 4, 1, 700, () -> new ItemStack(net.minecraft.init.Items.blaze_powder), () -> new ItemStack(net.minecraft.init.Items.blaze_rod), () -> Ic2Items.sulfurDust.copy()),
			new ic2.core.crop.GenericCropAdded("bobs_yer_uncle_ranks_berries", "GenerikB", 11, new int[]{4,0,8,2,9}, new String[]{"Shiny","Vine","Emerald","Berylium","Crystal"}, 4, 1, 700, () -> new ItemStack(bobsBerry), () -> new ItemStack(net.minecraft.init.Items.emerald)),
			new ic2.core.crop.GenericCropAdded("corium", "Gregorius Techneticies", 6, new int[]{0,2,3,1,0}, new String[]{"Cow","Silk","Vine"}, 4, 1, 700, () -> new ItemStack(net.minecraft.init.Items.leather)),
			new ic2.core.crop.GenericCropAdded("corpse_plant", "Mr. Kenny", 5, new int[]{0,2,1,0,3}, new String[]{"Toxic","Undead","Vine","Edible","Rotten"}, 4, 1, 700, () -> new ItemStack(net.minecraft.init.Items.rotten_flesh), () -> new ItemStack(net.minecraft.init.Items.bone)),
			new ic2.core.crop.GenericCropAdded("creeper_weed", "General Spaz", 7, new int[]{3,0,5,1,3}, new String[]{"Creeper","Vine","Explosive","Fire","Sulfur","Saltpeter","Coal"}, 4, 1, 700, () -> new ItemStack(net.minecraft.init.Items.gunpowder)),
			new ic2.core.crop.GenericCropAdded("diareed", "Diareed", 12, new int[]{5,0,10,2,10}, new String[]{"Fire","Shiny","Reed","Coal","Diamond","Crystal"}, 4, 1, 700, () -> Ic2Items.diamondDust.copy(), () -> new ItemStack(net.minecraft.init.Items.diamond)),
			new ic2.core.crop.GenericCropAdded("egg_plant", "Link", 6, new int[]{0,4,1,0,0}, new String[]{"Chicken","Egg","Edible","Feather","Flower","Addictive"}, 3, 2, 900, () -> new ItemStack(net.minecraft.init.Items.egg), () -> new ItemStack(net.minecraft.init.Items.chicken), () -> new ItemStack(net.minecraft.init.Items.feather)),
			new ic2.core.crop.GenericCropAdded("ender_blossom", "RichardG", 10, new int[]{5,0,2,1,6}, new String[]{"Ender","Flower","Shiny"}, 4, 1, 700, () -> new ItemStack(enderPearlDust), () -> new ItemStack(net.minecraft.init.Items.ender_pearl), () -> new ItemStack(net.minecraft.init.Items.ender_eye)),
			new ic2.core.crop.GenericCropAdded("meat_rose", "VintageBeef", 7, new int[]{0,4,1,3,0}, new String[]{"Edible","Flower","Cow","Chicken","Pig","Sheep"}, 4, 1, 1500, () -> new ItemStack(net.minecraft.init.Items.dye, 1, 1), () -> new ItemStack(net.minecraft.init.Items.beef), () -> new ItemStack(net.minecraft.init.Items.porkchop), () -> new ItemStack(net.minecraft.init.Items.chicken)),
			new ic2.core.crop.GenericCropAdded("milk_wart", "Mr. Brain", 6, new int[]{0,3,0,1,0}, new String[]{"Edible","Milk","Cow"}, 3, 1, 900, () -> new ItemStack(milkWartItem)),
			new ic2.core.crop.GenericCropAdded("oil_berries", "Spacetoad", 9, new int[]{6,1,2,1,12}, new String[]{"Fire","Dark","Reed","Rotten","Coal","Oil"}, 3, 1, 700, () -> new ItemStack(oilBerryItem)),
			new ic2.core.crop.GenericCropAdded("slime_plant", "Neowulf", 6, new int[]{3,0,0,0,2}, new String[]{"Slime","Bouncy","Sticky","Bush"}, 4, 3, 700, () -> new ItemStack(net.minecraft.init.Items.slime_ball)),
			new ic2.core.crop.GenericCropAdded("spidernip", "Mr. Kenny", 4, new int[]{2,1,4,1,3}, new String[]{"Toxic","Silk","Spider","Flower","Ingredient","Addictive"}, 4, 1, 600, () -> new ItemStack(net.minecraft.init.Items.string), () -> new ItemStack(net.minecraft.init.Items.spider_eye), () -> new ItemStack(net.minecraft.init.Blocks.web)),
			new ic2.core.crop.GenericCropAdded("tearstalks", "Neowulf", 8, new int[]{1,2,0,0,0}, new String[]{"Healing","Nether","Ingredient","Reed","Ghast"}, 4, 1, 700, () -> new ItemStack(net.minecraft.init.Items.ghast_tear)),
			new ic2.core.crop.GenericCropAdded("withereed", "CovertJaguar", 8, new int[]{2,0,4,1,3}, new String[]{"Fire","Undead","Reed","Coal","Rotten","Wither"}, 4, 1, 700, () -> Ic2Items.coalDust.copy(), () -> new ItemStack(net.minecraft.init.Items.coal)),
			new ic2.core.crop.GenericCropAdded("flax", "Unknown", 4, new int[]{0,0,1,2,0}, new String[]{"Flax","Vine","String"}, 4, 1, 700, () -> new ItemStack(net.minecraft.init.Items.string)),
		};
		for (int i = 0; i < cards.length; i++)
		{
			ic2.api.crops.Crops.instance.registerCrop(cards[i], 40 + i);
		}
		Object[][] seeds = {
			{new ItemStack(net.minecraft.init.Items.blaze_powder, 1, 32767), 0},
			{new ItemStack(net.minecraft.init.Items.leather, 1, 32767), 2},
			{new ItemStack(net.minecraft.init.Items.gunpowder, 1, 32767), 4},
			{new ItemStack(net.minecraft.init.Items.egg, 1, 32767), 6},
			{new ItemStack(net.minecraft.init.Items.slime_ball, 1, 32767), 11},
			{new ItemStack(net.minecraft.init.Items.string, 1, 32767), 12},
			{new ItemStack(net.minecraft.init.Items.ghast_tear, 1, 32767), 13},
			{new ItemStack(net.minecraft.init.Items.string, 1, 32767), 15},
		};
		for (Object[] seed : seeds)
		{
			ic2.api.crops.Crops.instance.registerBaseSeed((ItemStack) seed[0], cards[(Integer) seed[1]], 1, 1, 1, 1);
		}

		// Point 34: tree saplings on crops and beetroot.
		String[] saplingNames = {"oak_sapling", "spruce_sapling", "birch_sapling", "jungle_sapling", "acacia_sapling", "dark_oak_sapling"};
		for (int i = 0; i < saplingNames.length; i++)
		{
			final int meta = i;
			ic2.core.crop.GenericCropAdded card = new ic2.core.crop.GenericCropAdded(
					saplingNames[i], "Notch", 2, new int[]{0, 0, 1, 2, 0},
					new String[]{"Tree", "Sapling", "Wood"}, 5, 1, 800,
					() -> new ItemStack(net.minecraft.init.Blocks.sapling, 1, meta),
					() -> new ItemStack(net.minecraft.init.Items.stick),
					() -> new ItemStack(net.minecraft.init.Blocks.log, 1, meta % 4));
			ic2.api.crops.Crops.instance.registerCrop(card, 56 + i);
			ic2.api.crops.Crops.instance.registerBaseSeed(new ItemStack(net.minecraft.init.Blocks.sapling, 1, meta), card, 1, 1, 1, 1);
		}
		ic2.core.crop.GenericCropAdded beetroot = new ic2.core.crop.GenericCropAdded(
				"beetroots", "Notch", 3, new int[]{0, 4, 0, 1, 0},
				new String[]{"Food", "Red", "Root"}, 4, 1, 700,
				() -> new ItemStack(beetrootItem));
		ic2.api.crops.Crops.instance.registerCrop(beetroot, 62);
		ic2.api.crops.Crops.instance.registerBaseSeed(new ItemStack(beetrootItem, 1, 32767), beetroot, 1, 1, 1, 1);
	}

	public static void loadRecipes()
	{
		// Blast furnace: refined iron ingot -> steel ingot (+ slag), the
		// extra refining step 2.8.222 has on top of our refined iron.
		Recipes.blastfurance.addRecipe(new RecipeInputItemStack(Ic2Items.advIronIngot.copy()),
				null, new ItemStack(steelIngot), Ic2Items.slag.copy());

		// Steel block: 9 ingots and back (mirrors the 2.8.222 recipes).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(steelBlock),
				"MMM", "MMM", "MMM", 'M', new ItemStack(steelIngot)));
		GameRegistry.addShapelessRecipe(new ItemStack(steelIngot, 9), new ItemStack(steelBlock));
		// Steel plate via metal former (rolling), dense plate via compressor
		// (9 plates), item casing via metal former (rolling, 2 per plate),
		// shaft via metal former (extruding a steel block) - the same
		// production lines the other metals use.
		Recipes.metalformerRolling.addRecipe(new RecipeInputItemStack(new ItemStack(steelIngot)),
				null, new ItemStack(steelPlate));
		Recipes.compressor.addRecipe(new RecipeInputItemStack(new ItemStack(steelPlate, 9)),
				null, new ItemStack(steelDensePlate));
		Recipes.metalformerRolling.addRecipe(new RecipeInputItemStack(new ItemStack(steelPlate)),
				null, new ItemStack(steelCasing, 2));
		Recipes.metalformerExtruding.addRecipe(new RecipeInputItemStack(new ItemStack(steelBlock)),
				null, new ItemStack(steelShaft));
		// Silver block: 9 silver ingots and back (mirrors the 2.8.222 recipe).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(silverBlock),
				"MMM", "MMM", "MMM", 'M', Ic2Items.silverIngot.copy()));
		ItemStack silverIngots = Ic2Items.silverIngot.copy();
		silverIngots.stackSize = 9;
		GameRegistry.addShapelessRecipe(silverIngots, new ItemStack(silverBlock));

		// New dusts: macerator lines like the other dusts; 9 tiny emerald
		// piles craft into a full emerald dust; milk powder from a milk
		// bucket (basic recipe, the milk fluid chain arrives later);
		// hydrated tin dust from tin dust + water (the ore washer style
		// hydration the hydrated coal dust already uses in 2.8.222),
		// and it smelts back into tin dust like hydrated coal dust does.
		Recipes.macerator.addRecipe(new RecipeInputItemStack(new ItemStack(Items.emerald)),
				null, new ItemStack(emeraldDust));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(emeraldDust),
				"XXX", "XXX", "XXX", 'X', new ItemStack(smallEmeraldDust)));
		Recipes.macerator.addRecipe(new RecipeInputItemStack(new ItemStack(Items.ender_eye)),
				null, new ItemStack(enderEyeDust));
		Recipes.macerator.addRecipe(new RecipeInputItemStack(new ItemStack(Items.ender_pearl)),
				null, new ItemStack(enderPearlDust));
		Recipes.macerator.addRecipe(new RecipeInputItemStack(new ItemStack(Blocks.netherrack)),
				null, new ItemStack(netherrackDust));
		GameRegistry.addShapelessRecipe(new ItemStack(milkPowder), new ItemStack(Items.milk_bucket));
		GameRegistry.addShapelessRecipe(new ItemStack(hydratedTinDust),
				Ic2Items.tinDust.copy(), new ItemStack(Items.water_bucket));
		FurnaceRecipes.smelting().func_151394_a(new ItemStack(hydratedTinDust), Ic2Items.tinDust.copy(), 0.0F);

		// Bronze kinetics, mirroring 2.8.222: blades from bronze plates and
		// ingots, rotor from blades around a bronze shaft, and the shaft
		// from metal former extruding of a bronze block (as the other
		// shafts are made from their metal blocks).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(bronzeRotorBlade),
				"PSP", "PSP", "PSP", 'P', "plateBronze", 'S', "ingotBronze"));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(bronzeRotor),
				" A ", "ABA", " A ", 'A', new ItemStack(bronzeRotorBlade), 'B', new ItemStack(bronzeShaft)));
		Recipes.metalformerExtruding.addRecipe(new RecipeInputItemStack(Ic2Items.bronzeBlock.copy()),
				null, new ItemStack(bronzeShaft));

		// Coal coke: basic furnace recipe for now (coal baked without air);
		// the coke kiln multiblock is the full production route. Coke is
		// also a proper fuel (see CokeFuelHandler).
		FurnaceRecipes.smelting().func_151394_a(new ItemStack(Items.coal), new ItemStack(coalCoke), 0.1F);

		// Iodine chain, as in 2.8.222: the extractor draws iodine out of
		// hydrated tin dust, and a tin plate turns it into iodine tablets.
		Recipes.extractor.addRecipe(new RecipeInputItemStack(new ItemStack(hydratedTinDust)),
				null, new ItemStack(iodine));
		GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(iodineTablet),
				new ItemStack(iodine), "plateTin"));

		// Iridium neutron reflector: thick reflectors around an iridium
		// plate, dense copper plates filling the other pattern (both
		// mirror variants from 2.8.222).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(iridiumReflector),
				"RRR", "CIC", "RRR", 'R', Ic2Items.reactorReflectorThick.copy(),
				'C', Ic2Items.denseplatecopper.copy(), 'I', Ic2Items.iridiumPlate.copy()));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(iridiumReflector),
				"RCR", "RIR", "RCR", 'R', Ic2Items.reactorReflectorThick.copy(),
				'C', Ic2Items.denseplatecopper.copy(), 'I', Ic2Items.iridiumPlate.copy()));

		// Heating cell: steel casings around a 10k coolant cell (the heat
		// storage medium it redistributes heat into neighbours from).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(heatpack),
				" C ", "CXC", " C ", 'C', new ItemStack(steelCasing),
				'X', Ic2Items.reactorCoolantSimple.copy()));

		// Jetpack attachment plate (2.8.222 pattern, iridium shards take
		// the place of the iridium nuggets we do not have).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(jetpackAttachmentPlate),
				"IAI", "CRC", "IAI", 'I', Ic2Items.iridiumShard.copy(),
				'A', Ic2Items.advancedAlloy.copy(), 'C', Ic2Items.carbonPlate.copy(),
				'R', new ItemStack(steelPlate)));
		// Attaching the electric jetpack to a chestplate. The recipe class
		// must be known to the RecipeSorter (same as IC2 does for
		// AdvRecipe/AdvShapelessRecipe), otherwise Forge logs
		// "Unknown recipe class! ... Modder please refer to
		// net.minecraftforge.oredict.RecipeSorter" at every sort. The
		// recipe matches its three ingredients in any grid slots, so it
		// sorts with the shapeless recipes.
		RecipeSorter.register("ic2:jetpack_attachment", JetpackAttachmentRecipe.class, Category.SHAPELESS, "after:minecraft:shapeless");
		GameRegistry.addRecipe(new JetpackAttachmentRecipe());

		// Block cutting blade (steel), same pattern as the refined iron one.
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(steelCuttingBlade),
				"AAA", "ABA", "AAA", 'A', new ItemStack(steelPlate), 'B', new ItemStack(Items.iron_ingot)));

		// Point 15: milk powder from the milk fluid - a full universal
		// fluid cell of milk in the extractor (the point 4 milk bucket
		// recipe stays as the manual route; the cell itself is the
		// automation cost, as with other filled containers here).
		Recipes.extractor.addRecipe(new FluidCellRecipeInput(milk, 1000), null, new ItemStack(milkPowder));
		// And the milk fluid itself is bottled from a milk bucket.
		GameRegistry.addShapelessRecipe(ItemFluidCell.getUniversalFluidCell(new FluidStack(milk, 1000)),
				new ItemStack(Items.milk_bucket));

		// Point 12: fluid electrolyzer, the 2.8.222 crafting pattern
		// (empty cells + insulated copper cable around a basic machine
		// casing with a basic circuit).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(electrolyzerBlock),
				"c c", "cCc", "EME", 'c', Ic2Items.insulatedCopperCableItem.copy(),
				'C', "circuitBasic", 'E', Ic2Items.cell.copy(), 'M', Ic2Items.machine.copy()));

		// Point 16: storage boxes (2.8.222 crafting patterns).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(woodenStorageBox),
				"LPL", "P P", "LPL", 'L', "logWood", 'P', "plankWood"));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(bronzeStorageBox),
				"PCP", "C C", "PCP", 'P', "plateBronze", 'C', Ic2Items.casingbronze.copy()));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ironStorageBox),
				"PCP", "C C", "PCP", 'P', "plateIron", 'C', Ic2Items.casingiron.copy()));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(steelStorageBox),
				"PCP", "C C", "PCP", 'P', "plateSteel", 'C', Ic2Items.casingadviron.copy()));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(iridiumStorageBox),
				"ISI", "S S", "ISI", 'I', Ic2Items.iridiumPlate.copy(), 'S', "plateSteel"));

		// Point 17: tanks (2.8.222 crafting patterns; the base tank has
		// no crafting recipe upstream, it is only an ingredient there).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(bronzeTank),
				"PUP", "U U", "PUP", 'P', "plateBronze", 'U', Ic2Items.cell.copy()));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(ironTank),
				"PUP", "U U", "PUP", 'P', "plateIron", 'U', Ic2Items.cell.copy()));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(steelTank),
				"PUP", "U U", "PUP", 'P', "plateSteel", 'U', Ic2Items.cell.copy()));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(iridiumTank),
				"PUP", "U U", "PUP", 'P', Ic2Items.iridiumPlate.copy(), 'U', Ic2Items.cell.copy()));

		// Point 18: chunk loader (2.8.222 crafting pattern).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(chunkLoaderBlock),
				"TET", "LML", "TCT", 'T', "plateTin", 'E', new ItemStack(net.minecraft.init.Items.ender_pearl),
				'L', new ItemStack(net.minecraft.init.Items.dye, 1, 4), 'M', Ic2Items.machine.copy(), 'C', "circuitBasic"));

		// Point 19: compact item buffer (2.8.222 crafting pattern).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(compactBufferBlock),
				"ICI", "IMI", "ICI", 'I', Ic2Items.casingiron.copy(),
				'C', new ItemStack(net.minecraft.init.Blocks.chest), 'M', Ic2Items.machine.copy()));

		// Point 20: weighted item distributor (2.8.222 crafting pattern).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(weightedItemDistributorBlock),
				"CUC", "UMU", "CIC", 'C', new ItemStack(net.minecraft.init.Blocks.chest), 'M', Ic2Items.machine.copy(),
				'U', Ic2Items.ejectorUpgrade.copy(), 'I', Ic2Items.pullingUpgrade.copy()));

		// Point 21: weighted fluid distributor (2.8.222 pattern with
		// fluid ejector/pulling upgrades and empty cells).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(weightedFluidDistributorBlock),
				"CUC", "UMU", "CIC", 'C', Ic2Items.cell.copy(), 'M', Ic2Items.machine.copy(),
				'U', Ic2Items.fluidEjectorUpgrade.copy(), 'I', Ic2Items.pullingUpgrade.copy()));

		// Point 22: coke kiln (2.8.222 crafting patterns; the iron
		// trapdoor does not exist in 1.7.10, so the hatch uses the
		// wooden trapdoor). Refractory bricks are also the structure
		// material checked by the controller.
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(refractoryBricks),
				"CBC", "BWB", "CBC", 'C', new ItemStack(net.minecraft.init.Items.clay_ball),
				'B', new ItemStack(net.minecraft.init.Items.brick), 'W', new ItemStack(net.minecraft.init.Items.water_bucket)));
		// NB: ore-dict shapeless recipes must go through ShapelessOreRecipe;
		// GameRegistry.addShapelessRecipe delegates to the vanilla
		// CraftingManager, which rejects String ingredients
		// ("Invalid shapeless recipy!" startup crash).
		GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(cokeKilnBlock),
				new ItemStack(refractoryBricks), "plateIron"));
		GameRegistry.addShapelessRecipe(new ItemStack(cokeKilnHatchBlock),
				new ItemStack(refractoryBricks), new ItemStack(net.minecraft.init.Blocks.trapdoor));
		GameRegistry.addShapelessRecipe(new ItemStack(cokeKilnGrateBlock),
				new ItemStack(refractoryBricks), new ItemStack(net.minecraft.init.Blocks.iron_bars));

		// Point 23: steam re-pressurizer (2.8.222 crafting pattern,
		// both tank variants upstream accepts).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(steamRepressurizerBlock),
				"III", "TBT", "ICI", 'I', Ic2Items.casingiron.copy(), 'T', new ItemStack(ironTank),
				'B', Ic2Items.copperboiler.copy(), 'C', Ic2Items.heatconductor.copy()));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(steamRepressurizerBlock),
				"III", "TBT", "ICI", 'I', Ic2Items.casingiron.copy(), 'T', new ItemStack(baseTank),
				'B', Ic2Items.copperboiler.copy(), 'C', Ic2Items.heatconductor.copy()));

		// Point 24: industrial workbench (2.8.222 crafting pattern;
		// the hammer and cutter are consumed by it, as upstream).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(industrialWorkbenchBlock),
				" T ", "HMC", 'T', new ItemStack(net.minecraft.init.Blocks.crafting_table),
				'H', Ic2Items.ForgeHammer.copy(), 'M', Ic2Items.machine.copy(), 'C', Ic2Items.cutter.copy()));

		// Point 25: batch crafter (2.8.222 crafting pattern).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(batchCrafterBlock),
				" I ", "ACA", "HWH", 'I', new ItemStack(industrialWorkbenchBlock),
				'A', Ic2Items.advancedMachine.copy(), 'C', "circuitAdvanced", 'H', Ic2Items.ForgeHammer.copy(),
				'W', Ic2Items.wrench.copy()));

		// Point 26: trading terminal (no 2.8.222 recipe exists in
		// upstream ini files; this recipe is an addition of this port).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(tradingTerminalBlock),
				"CPC", "PMP", "CPC", 'C', "circuitAdvanced", 'P', Ic2Items.plateiron.copy(),
				'M', Ic2Items.tradeOMat.copy()));

		// Point 27: UU assembly bench (no 2.8.222 recipe exists in
		// upstream ini files; this recipe is an addition of this port).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(uuAssemblyBenchBlock),
				"PAP", "ABA", "PAP", 'P', Ic2Items.plateadviron.copy(), 'A', Ic2Items.advancedMachine.copy(),
				'B', new ItemStack(batchCrafterBlock)));

		// Point 28: reactor coolant injectors (2.8.222 crafting patterns).
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(rciRshBlock),
				"ECE", "CMC", "EBE", 'E', Ic2Items.ejectorUpgrade.copy(), 'C', Ic2Items.reactorCondensator.copy(),
				'M', Ic2Items.advancedMachine.copy(), 'B', new ItemStack(compactBufferBlock)));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(rciLzhBlock),
				"ECE", "CMC", "EBE", 'E', Ic2Items.ejectorUpgrade.copy(), 'C', Ic2Items.reactorCondensatorLap.copy(),
				'M', Ic2Items.advancedMachine.copy(), 'B', new ItemStack(compactBufferBlock)));

		// Point 29: fluid pipes (2.8.222 crafting patterns, meta = type*4+size).
		GameRegistry.addRecipe(new ItemStack(fluidPipeBlock, 6, 0),
				"CCC", "   ", "CCC", 'C', Ic2Items.casingbronze.copy());
		GameRegistry.addRecipe(new ItemStack(fluidPipeBlock, 3, 1),
				"C C", "C C", "C C", 'C', Ic2Items.casingbronze.copy());
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(fluidPipeBlock, 2, 2),
				"PPP", "   ", "PPP", 'P', "plateBronze"));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(fluidPipeBlock, 1, 3),
				"P P", "P P", "P P", 'P', "plateBronze"));
		GameRegistry.addRecipe(new ItemStack(fluidPipeBlock, 6, 4),
				"CCC", "   ", "CCC", 'C', new ItemStack(steelCasing));
		GameRegistry.addRecipe(new ItemStack(fluidPipeBlock, 3, 5),
				"C C", "C C", "C C", 'C', new ItemStack(steelCasing));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(fluidPipeBlock, 2, 6),
				"PPP", "   ", "PPP", 'P', new ItemStack(steelPlate)));
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(fluidPipeBlock, 1, 7),
				"P P", "P P", "P P", 'P', new ItemStack(steelPlate)));

		// Point 30: pump covers (2.8.222 shapeless patterns for LV/MV;
		// HV/EV continue the series and are additions of this port).
		GameRegistry.addShapelessRecipe(new ItemStack(pumpCoverItem, 1, 0),
				new ItemStack(fluidPipeBlock, 1, 2), new ItemStack(net.minecraft.init.Blocks.piston),
				Ic2Items.insulatedCopperCableItem.copy());
		GameRegistry.addShapelessRecipe(new ItemStack(pumpCoverItem, 1, 1),
				new ItemStack(fluidPipeBlock, 1, 6), new ItemStack(net.minecraft.init.Blocks.piston),
				Ic2Items.insulatedGoldCableItem.copy());
		GameRegistry.addShapelessRecipe(new ItemStack(pumpCoverItem, 1, 2),
				new ItemStack(fluidPipeBlock, 1, 6), new ItemStack(net.minecraft.init.Blocks.piston),
				Ic2Items.insulatedIronCableItem.copy());
		GameRegistry.addShapelessRecipe(new ItemStack(pumpCoverItem, 1, 3),
				new ItemStack(fluidPipeBlock, 1, 6), new ItemStack(net.minecraft.init.Blocks.piston),
				Ic2Items.glassFiberCableItem.copy());

		// Point 31: advanced upgrades. Fluid pulling follows the
		// 2.8.222 pattern; the advanced variants and the remote
		// interface have no upstream ini recipes, so their recipes
		// (base upgrade + advanced circuit) are port additions.
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(advancedUpgradeItem, 1, 4),
				"TXT", " E ", "T T", 'T', "plateTin", 'X', Ic2Items.treetap.copy(),
				'E', Ic2Items.elemotor.copy()));
		GameRegistry.addShapelessRecipe(new ItemStack(advancedUpgradeItem, 1, 0),
				Ic2Items.ejectorUpgrade.copy(), Ic2Items.advancedCircuit.copy());
		GameRegistry.addShapelessRecipe(new ItemStack(advancedUpgradeItem, 1, 1),
				Ic2Items.pullingUpgrade.copy(), Ic2Items.advancedCircuit.copy());
		GameRegistry.addShapelessRecipe(new ItemStack(advancedUpgradeItem, 1, 2),
				Ic2Items.fluidEjectorUpgrade.copy(), Ic2Items.advancedCircuit.copy());
		GameRegistry.addShapelessRecipe(new ItemStack(advancedUpgradeItem, 1, 3),
				new ItemStack(advancedUpgradeItem, 1, 4), Ic2Items.advancedCircuit.copy());
		GameRegistry.addShapelessRecipe(new ItemStack(advancedUpgradeItem, 1, 5),
				Ic2Items.advancedCircuit.copy(), Ic2Items.glassFiberCableItem.copy(),
				Ic2Items.advancedMachine.copy());
	}

	/**
	 * Machine recipe input matching a universal fluid cell filled with
	 * at least the given amount of a fluid. RecipeInputItemStack cannot
	 * be used for this: it only compares item and metadata, not the
	 * cell contents.
	 */
	public static class FluidCellRecipeInput implements IRecipeInput
	{
		private final Fluid fluid;
		private final int amount;

		public FluidCellRecipeInput(Fluid fluid, int amount)
		{
			this.fluid = fluid;
			this.amount = amount;
		}

		@Override
		public boolean matches(ItemStack stack)
		{
			if (stack == null || !(stack.getItem() instanceof ItemIC2FluidContainer))
				return false;

			FluidStack contents = ((ItemIC2FluidContainer) stack.getItem()).getFluid(stack);
			return contents != null && contents.getFluid() == this.fluid && contents.amount >= this.amount;
		}

		@Override
		public int getAmount()
		{
			return 1;
		}

		@Override
		public List<ItemStack> getInputs()
		{
			return Arrays.asList(ItemFluidCell.getUniversalFluidCell(new FluidStack(this.fluid, this.amount)));
		}
	}

	/** Coal coke burns twice as long as coal (3200 ticks vs 1600). */
	public static class CokeFuelHandler implements IFuelHandler
	{
		@Override
		public int getBurnTime(ItemStack fuel)
		{
			return fuel != null && fuel.getItem() == coalCoke ? 3200 : 0;
		}
	}
}
