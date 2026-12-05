package ic2.core.init;

import cpw.mods.fml.common.registry.GameRegistry;
import ic2.api.recipe.RecipeInputItemStack;
import ic2.api.recipe.Recipes;
import ic2.core.Ic2Items;
import ic2.core.block.BlockAddedMetal;
import ic2.core.item.ItemAdded;
import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;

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

	public static void initBlocks()
	{
		steelBlock = new BlockAddedMetal("blockSteel", "resource/steel_block");
		silverBlock = new BlockAddedMetal("blockSilver", "resource/silver_block");
	}

	public static void initItems()
	{
		OreDictionary.registerOre("blockSilver", new ItemStack(silverBlock));
		steelIngot = new ItemAdded("itemIngotSteel", "resource/ingot/steel");
		steelPlate = new ItemAdded("itemPlateSteel", "resource/plate/steel");
		steelDensePlate = new ItemAdded("itemDensePlateSteel", "resource/plate/dense_steel");
		steelCasing = new ItemAdded("itemCasingSteel", "resource/casing/steel");
		steelShaft = new ItemAdded("itemShaftSteel", "crafting/steel_shaft");
		steelCuttingBlade = new ItemAdded("itemBlockCuttingBladeSteel", "crafting/steel_block_cutting_blade");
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

		// Block cutting blade (steel), same pattern as the refined iron one.
		GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(steelCuttingBlade),
				"AAA", "ABA", "AAA", 'A', new ItemStack(steelPlate), 'B', new ItemStack(Items.iron_ingot)));
	}
}
