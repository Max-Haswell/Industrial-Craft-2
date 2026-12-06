package ic2.core.block.storage.container;

import ic2.core.ContainerBase;
import ic2.core.block.invslot.InvSlot;
import ic2.core.block.storage.tileentity.TileEntityStorageBox;
import ic2.core.slot.SlotInvSlot;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Slot layout mirroring IndustrialCraft 2.8.222's storage box GUIs: a
 * 9-column grid (18 columns for the iridium box) followed by the player
 * inventory.
 */
public class ContainerStorageBox extends ContainerBase<TileEntityStorageBox> {

    public static final int COLUMNS = 9;

    public final TileEntityStorageBox tile;

    public ContainerStorageBox(EntityPlayer player, TileEntityStorageBox tile) {
        super(tile);
        this.tile = tile;

        int slots = tile.getInvSize();
        int columns = slots > 63 ? 18 : COLUMNS;
        int rows = slots / columns;
        InvSlot inv = tile.inventory;

            for (int index = 0; index < slots; index++) {
                int row = index / columns;
                int column = index % columns;
                this.addSlotToContainer(new SlotInvSlot(inv, index, 8 + column * 18, 17 + row * 18));
            }
            if (slots > 63) {
                this.addPlayerInventorySlots(player, 338, 238);
            } else {
                this.addPlayerInventorySlots(player, 112 + rows * 18);
            }
    }
}
