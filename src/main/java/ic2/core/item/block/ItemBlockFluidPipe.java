package ic2.core.item.block;

import ic2.core.block.BlockFluidPipe;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

/** Fluid pipe item with bronze/steel x size variants as metadata. */
public class ItemBlockFluidPipe extends ItemBlockAdded {

    public ItemBlockFluidPipe(Block block) {
        super(block);
        this.setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return damage & 7;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        int meta = stack.getItemDamage() & 7;
        return "ic2.pipe." + BlockFluidPipe.TYPES[meta / 4] + "_pipe_" + BlockFluidPipe.SIZES[meta % 4];
    }
}
