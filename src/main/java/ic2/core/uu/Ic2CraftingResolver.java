package ic2.core.uu;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import java.util.Iterator;

import ic2.core.AdvRecipe;
import ic2.core.AdvShapelessRecipe;
import ic2.core.IC2;
import ic2.core.util.LogCategory;
import ic2.core.util.StackUtil;

public class Ic2CraftingResolver implements IRecipeResolver
{
	private static final double transformCost = 1.0D;

	public List<RecipeTransformation> getTransformations()
	{
		List<RecipeTransformation> ret = new ArrayList<>();

		Iterator<IRecipe> it = CraftingManager.getInstance().getRecipeList().iterator();
		while (it.hasNext())
		{
			IRecipe recipe = it.next();
		{
			if (recipe instanceof AdvRecipe)
			{
				AdvRecipe shaped = (AdvRecipe) recipe;
				List<List<ItemStack>> input = Arrays.asList(AdvRecipe.expandArray(shaped.input));
				ItemStack output = shaped.getRecipeOutput();
				if (output == null || output.stackSize == 0)
				{
					continue;
				}

				if (!StackUtil.check2(input) || !StackUtil.check(output))
				{
					IC2.log.warn(LogCategory.Uu, "Invalid itemstack detected, shaped ic2 crafting recipe %s -> %s", StackUtil.toStringSafe2(input), StackUtil.toStringSafe(output));
					continue;
				}

				ret.add(new RecipeTransformation(1.0D, input, new ItemStack[] { output }));
			}
			else if (recipe instanceof AdvShapelessRecipe)
			{
				AdvShapelessRecipe shapeless = (AdvShapelessRecipe) recipe;
				List<List<ItemStack>> input = Arrays.asList(AdvRecipe.expandArray(shapeless.input));
				ItemStack output = shapeless.getRecipeOutput();
				if (output == null || output.stackSize == 0)
				{
					continue;
				}

				if (!StackUtil.check2(input) || !StackUtil.check(output))
				{
					IC2.log.warn(LogCategory.Uu, "Invalid itemstack detected, shapeless ic2 crafting recipe %s -> %s", StackUtil.toStringSafe2(input), StackUtil.toStringSafe(output));
					continue;
				}

				ret.add(new RecipeTransformation(1.0D, input, new ItemStack[] { output }));
			}
		}

		return ret;
	}
}
