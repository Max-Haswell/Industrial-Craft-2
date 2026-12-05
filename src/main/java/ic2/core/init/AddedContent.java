package ic2.core.init;

import ic2.api.recipe.RecipeInputItemStack;
import ic2.api.recipe.Recipes;
import ic2.core.Ic2Items;
import ic2.core.item.ItemAdded;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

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

	public static void initBlocks()
	{
	}

	public static void initItems()
	{
		steelIngot = new ItemAdded("itemIngotSteel", "resource/ingot/steel");
	}

	public static void loadRecipes()
	{
		// Blast furnace: refined iron ingot -> steel ingot (+ slag), the
		// extra refining step 2.8.222 has on top of our refined iron.
		Recipes.blastfurance.addRecipe(new RecipeInputItemStack(Ic2Items.advIronIngot.copy()),
				null, new ItemStack(steelIngot), Ic2Items.slag.copy());
	}
}
