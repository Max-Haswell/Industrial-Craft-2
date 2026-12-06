package ic2.core.block.reactor.tileentity;

import ic2.core.Ic2Items;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

/** Reactor coolant injector (LZH): lapis blocks restore LZH-condensators. */
public class TileEntityRciLzhAdded extends TileEntityRciAdded {

    public TileEntityRciLzhAdded() {
        super(Ic2Items.reactorCondensatorLap.copy(), new ItemStack(Blocks.lapis_block));
    }

    @Override
    public String getInventoryName() {
        return "tile.rci_lzh.name";
    }
}
