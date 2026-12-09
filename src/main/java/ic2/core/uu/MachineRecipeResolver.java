package ic2.core.uu;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;

import ic2.api.recipe.IMachineRecipeManager;
import ic2.api.recipe.IRecipeInput;
import ic2.api.recipe.RecipeOutput;
import ic2.core.IC2;
import ic2.core.util.LogCategory;
import ic2.core.util.StackUtil;

public class MachineRecipeResolver implements IRecipeResolver
{
	private static final double transformCost = 14.0D;

	private final IMachineRecipeManager manager;

	public MachineRecipeResolver(IMachineRecipeManager manager)
	{
		this.manager = manager;
	}

	public List<RecipeTransformation> getTransformations()
	{
		List<RecipeTransformation> ret = new ArrayList<>();
		Map<IRecipeInput, RecipeOutput> recipes = this.manager.getRecipes();

		for (Map.Entry<IRecipeInput, RecipeOutput> entry : recipes.entrySet())
		{
			List<List<ItemStack>> input = fixSizeExpand(entry.getKey().getInputs(), entry.getKey().getAmount());
			ItemStack[] outputs = entry.getValue().items.toArray(new ItemStack[0]);
			if (!StackUtil.check2(input) || !StackUtil.check(outputs))
			{
				IC2.log.warn(LogCategory.Uu, "Invalid itemstack detected, shaped vanilla crafting recipe %s -> %s", StackUtil.toStringSafe2(input), StackUtil.toStringSafe(outputs));
				continue;
			}

			ret.add(new RecipeTransformation(14.0D, input, outputs));
		}

		return ret;
	}

	private static List<List<ItemStack>> fixSizeExpand(List<ItemStack> list, int amount)
	{
		List<ItemStack> inner = new ArrayList<>(list.size());

		for (ItemStack stack : list)
		{
			if (stack.stackSize == amount)
			{
				inner.add(stack);
			}
			else
			{
				inner.add(StackUtil.copyWithSize(stack, amount));
			}
		}

		List<List<ItemStack>> ret = new ArrayList<>(1);
		ret.add(inner);
		return ret;
	}
}
