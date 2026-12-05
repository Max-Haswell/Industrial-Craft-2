package ic2.core.item.armor.jetpack;

import ic2.api.item.ElectricItem;
import ic2.core.Ic2Items;
import ic2.core.init.AddedContent;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;

/**
 * Attaching an electric jetpack to a chestplate with a jetpack
 * attachment plate, ported from IC2 2.8.222: jetpack + chestplate +
 * plate in any crafting grid slots gives the chestplate with the
 * jetpack attached and its charge transferred. The jetpack itself,
 * the electric jetpack and the quantum chestplate cannot take one.
 */
public class JetpackAttachmentRecipe implements IRecipe
{
	@Override
	public boolean matches(InventoryCrafting grid, World world)
	{
		return this.getCraftingResult(grid) != null;
	}

	@Override
	public ItemStack getCraftingResult(InventoryCrafting grid)
	{
		ItemStack jetpack = null;
		ItemStack armor = null;
		boolean plate = false;

		for (int i = 0; i < grid.getSizeInventory(); i++)
		{
			ItemStack stack = grid.getStackInSlot(i);

			if (stack == null)
			{
				continue;
			}

			if (stack.getItem() == Ic2Items.electricJetpack.getItem())
			{
				if (jetpack != null)
				{
					return null;
				}

				jetpack = stack;
			}
			else if (stack.getItem() == AddedContent.jetpackAttachmentPlate)
			{
				if (plate)
				{
					return null;
				}

				plate = true;
			}
			else if (stack.getItem() instanceof ItemArmor && ((ItemArmor) stack.getItem()).armorType == 1
					&& stack.getItem() != Ic2Items.jetpack.getItem()
					&& stack.getItem() != Ic2Items.quantumBodyarmor.getItem())
			{
				if (armor != null)
				{
					return null;
				}

				armor = stack;
			}
			else
			{
				return null;
			}
		}

		if (jetpack == null || armor == null || !plate || JetpackHandler.hasJetpackAttached(armor))
		{
			return null;
		}

		ItemStack result = armor.copy();
		result.stackSize = 1;
		JetpackHandler.setJetpackAttached(result, true);
		double charge = ElectricItem.manager.getCharge(jetpack);
		ElectricItem.manager.charge(result, charge, Integer.MAX_VALUE, true, false);
		return result;
	}

	@Override
	public int getRecipeSize()
	{
		return 3;
	}

	@Override
	public ItemStack getRecipeOutput()
	{
		return null;
	}
}
