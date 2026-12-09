package ic2.core.item.block;

import ic2.core.Ic2Items;
import ic2.core.block.BlockBase;
import ic2.core.util.StackUtil;
import net.minecraft.block.Block;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

public class ItemBlockIC2 extends ItemBlock
{
	protected final Block block;

	// Dye colors of the construction foam wall subtypes (metadata 0..15),
	// in the same order as Util.getColorName and the blockWall textures.
	private static final String[] wallColors = { "black", "red", "green", "brown", "blue", "purple", "cyan", "lightGray", "gray", "pink", "lime", "yellow", "lightBlue", "magenta", "orange", "white" };

	public ItemBlockIC2(Block block)
	{
		super(block);
		this.block = block;
	}

	@Override
	public String getUnlocalizedName()
	{
		return "ic2." + super.getUnlocalizedName();
	}

	@Override
	public String getUnlocalizedName(ItemStack stack)
	{
		String name = this.getUnlocalizedName();

		// The construction foam wall has one subtype per dye color. Without a
		// color suffix all of them resolve to the (missing) base key and show
		// up nameless, so give every color its own localization key.
		if (stack != null && this.block == Block.blockRegistry.getObject("IC2:blockWall"))
		{
			int meta = stack.getItemDamage();

			if (meta >= 0 && meta < wallColors.length)
			{
				name += "." + wallColors[meta];
			}
		}

		return name;
	}

	@Override
	public String getItemStackDisplayName(ItemStack stack)
	{
		return StatCollector.translateToLocal(this.getUnlocalizedName(stack));
	}

	@Override
	public float getDigSpeed(ItemStack stack, Block block, int meta)
	{
		return this.canHarvestBlock(block, stack) ? 1.01F : 1.0F;
	}

	@Override
	public boolean canHarvestBlock(Block block, ItemStack stack)
	{
		return StackUtil.equals(block, Ic2Items.scaffold) || StackUtil.equals(block, Ic2Items.ironScaffold);
	}

	@Override
	public EnumRarity getRarity(ItemStack stack)
	{
		if (this.block instanceof BlockBase)
		{
			try
			{
				return ((BlockBase) this.block).getRarity(stack);
			}
			catch (LinkageError ignored)
			{
				// The BlockBase class on this classpath does not provide
				// getRarity (a second, older IC2 jar in mods/ or a core mod
				// transformer replaced the class). Rarity is cosmetic -
				// degrade to common instead of killing the connection with
				// NoSuchMethodError (hit via NEI give-item).
			}
		}

		return super.getRarity(stack);
	}
}
