package ic2.core.uu;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;

import ic2.api.recipe.ICannerBottleRecipeManager;
import ic2.api.recipe.RecipeOutput;
import ic2.api.recipe.Recipes;
import ic2.core.IC2;
import ic2.core.util.LogCategory;
import ic2.core.util.StackUtil;

public class CannerBottleSolidResolver implements IRecipeResolver
{
	private static final double transformCost = 0.0D;

	public List<RecipeTransformation> getTransformations()
	{
		List<RecipeTransformation> ret = new ArrayList<>();
		Map<ICannerBottleRecipeManager.Input, RecipeOutput> recipes = Recipes.cannerBottle.getRecipes();

		for (Map.Entry<ICannerBottleRecipeManager.Input, RecipeOutput> entry : recipes.entrySet())
		{
			List<ItemStack> containerList = entry.getKey().container.getInputs();
			List<ItemStack> fillList = entry.getKey().fill.getInputs();
			if (containerList.isEmpty() || fillList.isEmpty())
			{
				continue;
			}

			if (!StackUtil.check(containerList) || !StackUtil.check(fillList))
			{
				IC2.log.warn(LogCategory.Uu, "Invalid itemstack detected, cannerBottle recipe %s -> %s", StackUtil.toStringSafe(containerList), StackUtil.toStringSafe(fillList));
				continue;
			}

			List<List<ItemStack>> inputs = new ArrayList<>(2);
			inputs.add(containerList);
			inputs.add(fillList);
			ret.add(new RecipeTransformation(0.0D, inputs, entry.getValue().items));
		}

		return ret;
	}
}
