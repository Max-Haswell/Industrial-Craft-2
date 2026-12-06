package ic2.core.item;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

/**
 * Base class for items added by this build (content ported from IC2 2.8.222).
 * Upstream items register through the InternalName enum, which is fixed in
 * the upstream jar, so added items register themselves by name here and
 * follow the ItemIC2 naming scheme ("ic2." + name is the localization key).
 */
public class ItemAdded extends Item
{
	private final String addedName;
	private final String iconPath;

	public ItemAdded(String name, String iconPath)
	{
		this.addedName = name;
		this.iconPath = iconPath;
		this.setUnlocalizedName(name);
		this.setCreativeTab(IC2.tabIC2);
		GameRegistry.registerItem(this, name);
	}

	@Override
	public String getUnlocalizedName()
	{
		return "ic2." + this.addedName;
	}

	@Override
	public String getUnlocalizedName(ItemStack stack)
	{
		return this.getUnlocalizedName();
	}

	@Override
	public String getItemStackDisplayName(ItemStack stack)
	{
		return StatCollector.translateToLocal(this.getUnlocalizedName(stack));
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerIcons(IIconRegister reg)
	{
		this.itemIcon = reg.registerIcon("ic2:" + this.iconPath);
	}
}
