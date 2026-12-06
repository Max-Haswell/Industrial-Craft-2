package ic2.core.block.machine.container;

import ic2.core.block.machine.tileentity.TileEntityWeightedItemDistributorAdded;
import ic2.core.slot.SlotInvSlot;
import net.minecraft.entity.player.EntityPlayer;

/** Weighted item distributor container: 3x3 buffer grid + player inventory. */
public class ContainerWeightedItemDistributor extends ContainerWeightedDistributor<TileEntityWeightedItemDistributorAdded> {

    public ContainerWeightedItemDistributor(EntityPlayer player, TileEntityWeightedItemDistributorAdded tile) {
        super(player, tile);
        for (int index = 0; index < 9; index++) {
            this.addSlotToContainer(new SlotInvSlot(tile.buffer, index,
                    8 + (index % 3) * 18, 17 + (index / 3) * 18));
        }
    }
}
