package ic2.core.item;

import ic2.core.IC2Potion;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

/**
 * Iodine tablet, ported from IC2 2.8.222: eating tablets removes the
 * radiation effect, one tablet per second of remaining radiation.
 */
public class ItemIodineTablet extends ItemAdded
{
	public ItemIodineTablet()
	{
		super("itemIodineTablet", "iodine_tablet");
	}

	@Override
	public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player)
	{
		if (!world.isRemote)
		{
			PotionEffect effect = player.getActivePotionEffect(IC2Potion.radiation);

			if (effect != null)
			{
				int seconds = effect.getDuration() / 20;
				int eaten = Math.min(stack.stackSize, seconds);

				if (eaten > 0)
				{
					player.removePotionEffect(IC2Potion.radiation.id);

					if (eaten < seconds)
					{
						player.addPotionEffect(new PotionEffect(IC2Potion.radiation.id,
								(seconds - eaten) * 20, effect.getAmplifier()));
					}

					if (!player.capabilities.isCreativeMode)
					{
						stack.stackSize -= eaten;
						if (stack.stackSize <= 0)
							return null;
					}
					world.playSoundAtEntity(player, "random.eat", 0.5F, 1.0F);
				}
			}
		}

		return stack;
	}
}
