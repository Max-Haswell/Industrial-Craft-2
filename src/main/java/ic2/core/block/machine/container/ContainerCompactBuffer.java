package ic2.core.block.machine.container;

import ic2.core.ContainerBase;
import ic2.core.block.machine.tileentity.TileEntityCompactBuffer;
import ic2.core.slot.SlotInvSlot;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Compact buffer container mirroring the 2.8.222 layout: 3x3 buffer grid
 * in the middle, upgrade column on the right, player inventory below.
 */
public class ContainerCompactBuffer extends ContainerBase<TileEntityCompactBuffer> {

    public final TileEntityCompactBuffer tile;

    public ContainerCompactBuffer(EntityPlayer player, TileEntityCompactBuffer tile) {
        super(tile);
        this.tile = tile;

        for (int index = 0; index < 9; index++) {
            this.addSlotToContainer(new SlotInvSlot(tile.buffer, index,
                    62 + (index % 3) * 18, 17 + (index / 3) * 18));
        }
        for (int i = 0; i < 4; i++) {
            this.addSlotToContainer(new SlotInvSlot(tile.upgradeSlot, i, 152, 8 + i * 18));
        }
        this.addPlayerInventorySlots(player, 166);
    }
}
