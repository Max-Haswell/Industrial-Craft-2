package ic2.core.block.steam.container;

import ic2.core.ContainerBase;
import ic2.core.block.steam.tileentity.TileEntityCokeKilnGrateAdded;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;

/** Coke kiln grate container: player inventory only, tank is synced. */
public class ContainerCokeKilnGrate extends ContainerBase<TileEntityCokeKilnGrateAdded> {

    public final TileEntityCokeKilnGrateAdded tile;

    public ContainerCokeKilnGrate(EntityPlayer player, TileEntityCokeKilnGrateAdded tile) {
        super(tile);
        this.tile = tile;
        this.addPlayerInventorySlots(player, 166);
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = super.getNetworkedFields();
        ret.add("tank");
        return ret;
    }
}
