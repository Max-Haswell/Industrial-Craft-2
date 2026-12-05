package ic2.core.item.block;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

/**
 * Item form for blocks added by this build. Follows the ItemBlockIC2
 * naming scheme ("ic2." + block name is the localization key).
 */
public class ItemBlockAdded extends ItemBlock
{
	private final Block addedBlock;

	public ItemBlockAdded(Block block)
	{
		super(block);
		this.addedBlock = block;
	}

	@Override
	public String getUnlocalizedName()
	{
		String name = this.addedBlock.getUnlocalizedName();

		if (name.startsWith("tile."))
		{
			name = name.substring("tile.".length());
		}

		return "ic2." + name;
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
}
