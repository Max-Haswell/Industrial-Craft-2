package ic2.core.block.steam.container;

import ic2.core.ContainerBase;
import ic2.core.block.steam.tileentity.TileEntityCokeKilnHatchAdded;
import ic2.core.slot.SlotInvSlot;
import net.minecraft.entity.player.EntityPlayer;

/** Coke kiln hatch container: single input slot + player inventory. */
public class ContainerCokeKilnHatch extends ContainerBase<TileEntityCokeKilnHatchAdded> {

    public final TileEntityCokeKilnHatchAdded tile;

    public ContainerCokeKilnHatch(EntityPlayer player, TileEntityCokeKilnHatchAdded tile) {
        super(tile);
        this.tile = tile;
        this.addSlotToContainer(new SlotInvSlot(tile.inventory, 0, 80, 35));
        this.addPlayerInventorySlots(player, 166);
    }
}
