package ic2.core.uu;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;

import ic2.core.AdvRecipe;
import ic2.core.IC2;
import ic2.core.util.LogCategory;
import ic2.core.util.StackUtil;

public class VanillaSmeltingResolver implements IRecipeResolver
{
	private static final double transformCost = 14.0D;

	public List<RecipeTransformation> getTransformations()
	{
		List<RecipeTransformation> ret = new ArrayList<>();
		Map<ItemStack, ItemStack> smelting = FurnaceRecipes.smelting().getSmeltingList();

		for (Map.Entry<ItemStack, ItemStack> entry : smelting.entrySet())
		{
			List<List<ItemStack>> input = Arrays.asList(AdvRecipe.expand(entry.getKey()));
			ItemStack output = entry.getValue();
			if (!StackUtil.check2(input) || !StackUtil.check(output))
			{
				IC2.log.warn(LogCategory.Uu, "Invalid itemstack detected, vanilla smelting recipe %s -> %s", StackUtil.toStringSafe2(input), StackUtil.toStringSafe(output));
				continue;
			}

			ret.add(new RecipeTransformation(14.0D, input, new ItemStack[] { output }));
		}

		return ret;
	}
}
