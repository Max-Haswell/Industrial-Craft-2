package ic2.core.uu;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import java.util.Iterator;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import ic2.core.AdvRecipe;
import ic2.core.IC2;
import ic2.core.util.LogCategory;
import ic2.core.util.StackUtil;

public class ForgeCraftingResolver implements IRecipeResolver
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
			if (recipe instanceof ShapedOreRecipe)
			{
				ShapedOreRecipe shaped = (ShapedOreRecipe) recipe;
				List<List<ItemStack>> input = fixSize(AdvRecipe.expandArray(shaped.getInput()));
				ItemStack output = shaped.getRecipeOutput();
				if (output == null || output.stackSize == 0)
				{
					continue;
				}

				if (!StackUtil.check2(input) || !StackUtil.check(output))
				{
					IC2.log.warn(LogCategory.Uu, "Invalid itemstack detected, shaped forge crafting recipe %s -> %s", StackUtil.toStringSafe2(input), StackUtil.toStringSafe(output));
					continue;
				}

				ret.add(new RecipeTransformation(1.0D, input, new ItemStack[] { output }));
			}
			else if (recipe instanceof ShapelessOreRecipe)
			{
				ShapelessOreRecipe shapeless = (ShapelessOreRecipe) recipe;
				List<List<ItemStack>> input = fixSize(AdvRecipe.expandArray(shapeless.getInput().toArray()));
				ItemStack output = shapeless.getRecipeOutput();
				if (output == null || output.stackSize == 0)
				{
					continue;
				}

				if (!StackUtil.check2(input) || !StackUtil.check(output))
				{
					IC2.log.warn(LogCategory.Uu, "Invalid itemstack detected, shapeless forge crafting recipe %s -> %s", StackUtil.toStringSafe2(input), StackUtil.toStringSafe(output));
					continue;
				}

				ret.add(new RecipeTransformation(1.0D, input, new ItemStack[] { output }));
			}
		}

		return ret;
	}

	private static List<List<ItemStack>> fixSize(List<ItemStack>[] array)
	{
		List<List<ItemStack>> ret = new ArrayList<>(array.length);

		for (List<ItemStack> list : array)
		{
			if (list == null)
			{
				continue;
			}

			List<ItemStack> newList = new ArrayList<>();

			for (ItemStack stack : list)
			{
				if (stack.stackSize == 1)
				{
					newList.add(stack);
				}
				else
				{
					newList.add(StackUtil.copyWithSize(stack, 1));
				}
			}

			ret.add(newList);
		}

		return ret;
	}
}
