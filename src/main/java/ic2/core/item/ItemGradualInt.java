package ic2.core.item;

import ic2.api.item.ICustomDamageItem;
import ic2.core.init.InternalName;
import ic2.core.item.reactor.ItemReactorMOX;
import ic2.core.item.reactor.ItemReactorUranium;
import ic2.core.util.StackUtil;
import ic2.core.util.Util;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

public class ItemGradualInt extends ItemGradual implements ICustomDamageItem
{
	private final int maxDmg;

	public ItemGradualInt(InternalName internalName, int maxdmg)
	{
		super(internalName);
		this.maxDmg = maxdmg;
	}

	@Override
	public int getCustomDamage(ItemStack stack)
	{
		// Audit round 16 (Luxinfine #131/#157): reading the damage must not
		// create/persist NBT. Tooltips query this on the client; writing a
		// fresh tag there desyncs the stack from the server copy. The value
		// is derived from the vanilla damage until setCustomDamage stores it.
		NBTTagCompound nbt = stack.getTagCompound();
		if (nbt == null || !nbt.hasKey("advDmg"))
			// TODO gamerforEA code start (fixed by zoom4ikdan4ik)
			if (stack.getItem() instanceof ItemReactorUranium && !(stack.getItem() instanceof ItemReactorMOX))
				return stack.getItemDamage() * 2;
			else
				return stack.getItemDamage();
			// TODO gamerforEA code end

		return nbt.getInteger("advDmg");
	}

	@Override
	public int getMaxCustomDamage(ItemStack stack)
	{
		return this.maxDmg;
	}

	@Override
	public void setCustomDamage(ItemStack stack, int damage)
	{
		NBTTagCompound nbt = StackUtil.getOrCreateNbtData(stack);
		nbt.setInteger("advDmg", damage);
		int maxStackDamage = stack.getMaxDamage();
		if (maxStackDamage > 2)
			stack.setItemDamage(1 + (int) Util.map(damage, this.maxDmg, maxStackDamage - 2));

	}

	@Override
	public boolean applyCustomDamage(ItemStack stack, int damage, EntityLivingBase src)
	{
		this.setCustomDamage(stack, this.getCustomDamage(stack) + damage);
		return true;
	}
}
