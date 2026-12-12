package ic2.core.item.resources;

import ic2.api.item.ICustomDamageItem;
import ic2.api.item.IKineticRotor;
import ic2.core.IC2;
import ic2.core.item.ItemAdded;
import ic2.core.util.StackUtil;
import ic2.core.util.Util;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;

import java.util.List;

/**
 * Kinetic Gearbox Rotor (Bronze), ported from IC2 2.8.222. Sits between
 * the wooden and iron wind rotors; damage handling mirrors ItemGradualInt
 * (NBT-backed custom damage), rendering uses the 2.8.222 model texture.
 */
public class ItemBronzeRotor extends ItemAdded implements IKineticRotor, ICustomDamageItem
{
	private static final int DIAMETER = 6;
	private static final int MAX_DAMAGE = 43200;
	private static final float EFFICIENCY = 0.35F;
	private static final int MIN_WIND = 12;
	private static final int MAX_WIND = 70;

	public ItemBronzeRotor()
	{
		super("itemRotorBronze", "rotor/bronze_rotor");
		this.setMaxStackSize(1);
		this.setMaxDamage(MAX_DAMAGE);
	}

	@Override
	public int getDiameter(ItemStack stack)
	{
		return DIAMETER;
	}

	@Override
	public ResourceLocation getRotorRenderTexture(ItemStack stack)
	{
		return new ResourceLocation(IC2.textureDomain, "textures/items/rotor/bronze_rotor_model.png");
	}

	@Override
	public float getEfficiency(ItemStack stack)
	{
		return EFFICIENCY;
	}

	@Override
	public int getMinWindStrength(ItemStack stack)
	{
		return MIN_WIND;
	}

	@Override
	public int getMaxWindStrength(ItemStack stack)
	{
		return MAX_WIND;
	}

	@Override
	public boolean isAcceptedType(ItemStack stack, GearboxType type)
	{
		return type == GearboxType.WIND;
	}

	@Override
	public int getCustomDamage(ItemStack stack)
	{
		// Audit round 16 (Luxinfine #131/#157): read-only like
		// ItemGradualInt.getCustomDamage; never create NBT on a read.
		NBTTagCompound nbt = stack.getTagCompound();

		if (nbt == null || !nbt.hasKey("advDmg"))
		{
			return stack.getItemDamage();
		}

		return nbt.getInteger("advDmg");
	}

	@Override
	public int getMaxCustomDamage(ItemStack stack)
	{
		return MAX_DAMAGE;
	}

	@Override
	public void setCustomDamage(ItemStack stack, int damage)
	{
		NBTTagCompound nbt = StackUtil.getOrCreateNbtData(stack);
		nbt.setInteger("advDmg", damage);
		int maxStackDamage = stack.getMaxDamage();

		if (maxStackDamage > 2)
		{
			stack.setItemDamage(1 + (int) Util.map(damage, MAX_DAMAGE, maxStackDamage - 2));
		}
	}

	@Override
	public boolean applyCustomDamage(ItemStack stack, int damage, EntityLivingBase src)
	{
		this.setCustomDamage(stack, this.getCustomDamage(stack) + damage);
		return true;
	}

	@Override
	@SuppressWarnings({ "unchecked", "rawtypes" })
	public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean adv)
	{
		list.add(StatCollector.translateToLocalFormatted("ic2.itemrotor.wind.info", MIN_WIND, MAX_WIND));
	}
}
