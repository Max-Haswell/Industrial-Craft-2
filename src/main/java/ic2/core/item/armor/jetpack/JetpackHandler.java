package ic2.core.item.armor.jetpack;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import ic2.api.item.ElectricItem;
import ic2.api.item.IBackupElectricItemManager;
import ic2.core.IC2;
import ic2.core.Ic2Items;
import ic2.core.item.armor.ItemArmorJetpack;
import ic2.core.util.StackUtil;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

/**
 * Jetpack attachment support, ported from IC2 2.8.222: a chestplate with
 * an electric jetpack attached (see JetpackAttachmentRecipe) stores the
 * jetpack charge in its NBT and flies with the real jetpack physics.
 * The charge is exposed through a backup electric item manager, exactly
 * like upstream does it, so charging machines and the jetpack drain code
 * see the chestplate as the jetpack.
 */
public class JetpackHandler implements IBackupElectricItemManager
{
	public static final JetpackHandler instance = new JetpackHandler();

	private static final String ATTACHED_KEY = "hasIC2Jetpack";
	private static final String CHARGE_KEY = "charge";
	public static final double MAX_CHARGE = 30000.0D;
	private static final double TRANSFER_LIMIT = 60.0D;

	public static void setJetpackAttached(ItemStack stack, boolean attached)
	{
		NBTTagCompound nbt = StackUtil.getOrCreateNbtData(stack);

		if (attached)
		{
			nbt.setBoolean(ATTACHED_KEY, true);
		}
		else
		{
			nbt.removeTag(ATTACHED_KEY);
		}
	}

	public static boolean hasJetpackAttached(ItemStack stack)
	{
		return stack != null && stack.hasTagCompound() && stack.getTagCompound().getBoolean(ATTACHED_KEY);
	}

	@Override
	public boolean handles(ItemStack stack)
	{
		return hasJetpackAttached(stack);
	}

	@Override
	public double charge(ItemStack stack, double amount, int tier, boolean ignoreTransferLimit, boolean simulate)
	{
		double charge = this.getCharge(stack);

		if (!ignoreTransferLimit)
		{
			amount = Math.min(amount, TRANSFER_LIMIT);
		}

		amount = Math.min(amount, MAX_CHARGE - charge);

		if (amount <= 0.0D)
		{
			return 0.0D;
		}

		if (!simulate)
		{
			StackUtil.getOrCreateNbtData(stack).setDouble(CHARGE_KEY, charge + amount);
		}

		return amount;
	}

	@Override
	public double discharge(ItemStack stack, double amount, int tier, boolean ignoreTransferLimit, boolean externally, boolean simulate)
	{
		double charge = this.getCharge(stack);

		if (!ignoreTransferLimit)
		{
			amount = Math.min(amount, TRANSFER_LIMIT);
		}

		amount = Math.min(amount, charge);

		if (amount <= 0.0D)
		{
			return 0.0D;
		}

		if (!simulate)
		{
			StackUtil.getOrCreateNbtData(stack).setDouble(CHARGE_KEY, charge - amount);
		}

		return amount;
	}

	@Override
	public double getCharge(ItemStack stack)
	{
if (stack == null || !stack.hasTagCompound())
		{
			return 0.0D;
		}

		double charge = stack.getTagCompound().getDouble(CHARGE_KEY);

		// The charge lives in item NBT, which creative players can edit:
		// a NaN here would poison every energy calculation the stack
		// touches (machine energy, grid voltages), and out-of-range
		// values break the charge/discharge clamps. Sanitize on read.
		if (Double.isNaN(charge) || charge < 0.0D)
		{
			return 0.0D;
		}

		return Math.min(charge, MAX_CHARGE);
	}

	@Override
	public boolean canUse(ItemStack stack, double amount)
	{
		return this.getCharge(stack) >= amount;
	}

	@Override
	public boolean use(ItemStack stack, double amount, EntityLivingBase entity)
	{
		if (this.canUse(stack, amount))
		{
			this.discharge(stack, amount, Integer.MAX_VALUE, true, false, false);
			return true;
		}

		return false;
	}

	@Override
	public void chargeFromArmor(ItemStack stack, EntityLivingBase entity)
	{
	}

	@Override
	public String getToolTip(ItemStack stack)
	{
		return (int) this.getCharge(stack) + " / " + (int) MAX_CHARGE + " EU";
	}

	@SubscribeEvent
	public void onPlayerTick(TickEvent.PlayerTickEvent event)
	{
		if (event.phase != TickEvent.Phase.END)
		{
			return;
		}

		EntityPlayer player = event.player;
		ItemStack chest = player.inventory.armorInventory[2];

		if (!hasJetpackAttached(chest))
		{
			return;
		}

		NBTTagCompound nbt = StackUtil.getOrCreateNbtData(chest);
		boolean hover = nbt.getBoolean("hoverMode");
		byte toggleTimer = nbt.getByte("toggleTimer");

		if (IC2.keyboard.isJumpKeyDown(player) && IC2.keyboard.isModeSwitchKeyDown(player) && toggleTimer == 0)
		{
			toggleTimer = 10;
			hover = !hover;

			if (IC2.platform.isSimulating())
			{
				nbt.setBoolean("hoverMode", hover);
				IC2.platform.messagePlayer(player, hover ? "Hover Mode enabled." : "Hover Mode disabled.");
			}
		}

		if (IC2.keyboard.isJumpKeyDown(player) || hover)
		{
			((ItemArmorJetpack) Ic2Items.electricJetpack.getItem()).useJetpack(player, hover);
		}

		if (IC2.platform.isSimulating() && toggleTimer > 0)
		{
			nbt.setByte("toggleTimer", --toggleTimer);
		}
	}

	@SubscribeEvent
	public void onTooltip(ItemTooltipEvent event)
	{
		if (hasJetpackAttached(event.itemStack))
		{
			event.toolTip.add(net.minecraft.util.StatCollector.translateToLocal("jetpackAttached"));
			event.toolTip.add(ElectricItem.manager.getToolTip(event.itemStack));
		}
	}
}
