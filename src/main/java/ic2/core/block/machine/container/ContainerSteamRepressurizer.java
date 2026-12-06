package ic2.core.block.machine.container;

import ic2.core.ContainerBase;
import ic2.core.block.machine.tileentity.TileEntitySteamRepressurizerAdded;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;

/** Steam re-pressurizer container: player inventory, tanks are synced. */
public class ContainerSteamRepressurizer extends ContainerBase<TileEntitySteamRepressurizerAdded> {

    public final TileEntitySteamRepressurizerAdded tile;

    public ContainerSteamRepressurizer(EntityPlayer player, TileEntitySteamRepressurizerAdded tile) {
        super(tile);
        this.tile = tile;
        this.addPlayerInventorySlots(player, 166);
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = super.getNetworkedFields();
        ret.add("input");
        ret.add("output");
        ret.add("currentHeat");
        return ret;
    }
}
