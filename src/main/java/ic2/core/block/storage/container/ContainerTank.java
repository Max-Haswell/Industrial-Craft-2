package ic2.core.block.storage.container;

import ic2.core.ContainerBase;
import ic2.core.block.storage.tileentity.TileEntityTankAdded;
import ic2.core.slot.SlotInvSlot;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Tank container mirroring the 2.8.222 layout: four upgrade slots in a
 * column on the right, the player inventory below. The fluid gauge itself
 * is client-rendered from the synced tile entity fields.
 */
public class ContainerTank extends ContainerBase<TileEntityTankAdded> {

    public final TileEntityTankAdded tile;

    public ContainerTank(EntityPlayer player, TileEntityTankAdded tile) {
        super(tile);
        this.tile = tile;

        for (int i = 0; i < 4; i++) {
            this.addSlotToContainer(new SlotInvSlot(tile.upgradeSlot, i, 152, 8 + i * 18));
        }
        this.addPlayerInventorySlots(player, 166);
    }

    public java.util.List<String> getNetworkedFields() {
        java.util.List<String> ret = super.getNetworkedFields();
        ret.add("tank");
        return ret;
    }
}
