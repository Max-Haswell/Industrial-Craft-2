package ic2.core.block.reactor.tileentity;

import ic2.core.Ic2Items;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

/** Reactor coolant injector (RSH): redstone blocks restore RSH-condensators. */
public class TileEntityRciRshAdded extends TileEntityRciAdded {

    public TileEntityRciRshAdded() {
        super(Ic2Items.reactorCondensator.copy(), new ItemStack(Blocks.redstone_block));
    }

    @Override
    public String getInventoryName() {
        return "tile.rci_rsh.name";
    }
}
