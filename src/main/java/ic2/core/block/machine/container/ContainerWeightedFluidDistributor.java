package ic2.core.block.machine.container;

import ic2.core.block.machine.tileentity.TileEntityWeightedFluidDistributorAdded;
import ic2.core.slot.SlotInvSlot;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;

/** Weighted fluid distributor container: container in/out slots + player inventory. */
public class ContainerWeightedFluidDistributor extends ContainerWeightedDistributor<TileEntityWeightedFluidDistributorAdded> {

    public ContainerWeightedFluidDistributor(EntityPlayer player, TileEntityWeightedFluidDistributorAdded tile) {
        super(player, tile);
        this.addSlotToContainer(new SlotInvSlot(tile.containerSlot, 0, 8, 17));
        this.addSlotToContainer(new SlotInvSlot(tile.outputSlot, 0, 8, 53));
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = super.getNetworkedFields();
        ret.add("tank");
        return ret;
    }
}
