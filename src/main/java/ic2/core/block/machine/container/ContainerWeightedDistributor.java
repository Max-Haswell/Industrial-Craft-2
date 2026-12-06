package ic2.core.block.machine.container;

import ic2.core.ContainerBase;
import ic2.core.block.machine.tileentity.TileEntityWeightedDistributor;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Shared weighted distributor container: only the player inventory plus
 * the synced priority order (the priority list itself is pure GUI).
 */
public abstract class ContainerWeightedDistributor<T extends TileEntityWeightedDistributor> extends ContainerBase<T> {

    public final T tile;

    protected ContainerWeightedDistributor(EntityPlayer player, T tile) {
        super(tile);
        this.tile = tile;
        this.addPlayerInventorySlots(player, 166);
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = super.getNetworkedFields();
        ret.add("priorityData");
        return ret;
    }
}
