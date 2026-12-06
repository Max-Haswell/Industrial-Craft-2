package ic2.core.block.steam.container;

import ic2.core.ContainerBase;
import ic2.core.block.steam.tileentity.TileEntityCokeKilnAdded;
import ic2.core.slot.SlotInvSlot;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;

/** Coke kiln controller container: output slot + player inventory. */
public class ContainerCokeKiln extends ContainerBase<TileEntityCokeKilnAdded> {

    public final TileEntityCokeKilnAdded tile;

    public ContainerCokeKiln(EntityPlayer player, TileEntityCokeKilnAdded tile) {
        super(tile);
        this.tile = tile;
        this.addSlotToContainer(new SlotInvSlot(tile.outputSlot, 0, 80, 35));
        this.addPlayerInventorySlots(player, 166);
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = super.getNetworkedFields();
        ret.add("progress");
        return ret;
    }
}
