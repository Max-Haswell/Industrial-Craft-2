package ic2.core.block.machine.container;

import ic2.core.block.machine.tileentity.TileEntityBatchCrafterAdded;
import ic2.core.slot.SlotInvSlot;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Batch crafter container: recipe template grid, ingredient row,
 * outputs, upgrade column and the discharge slot from
 * ContainerElectricMachine.
 */
public class ContainerBatchCrafter extends ContainerElectricMachine<TileEntityBatchCrafterAdded> {

    public final TileEntityBatchCrafterAdded base;

    public ContainerBatchCrafter(EntityPlayer player, TileEntityBatchCrafterAdded base) {
        super(player, base, 232, 152, 110);
        this.base = base;

        for (int index = 0; index < 9; index++) {
            this.addSlotToContainer(new SlotInvSlot(base.craftingGrid, index,
                    30 + (index % 3) * 18, 17 + (index / 3) * 18));
        }
        this.addSlotToContainer(new SlotInvSlot(base.craftingOutput, 0, 116, 17));
        this.addSlotToContainer(new SlotInvSlot(base.craftingOutput, 1, 116, 35));
        this.addSlotToContainer(new SlotInvSlot(base.containerOutput, 0, 116, 53));
        for (int i = 0; i < 4; i++) {
            this.addSlotToContainer(new SlotInvSlot(base.upgradeSlot, i, 152, 17 + i * 18));
        }
        for (int index = 0; index < 9; index++) {
            this.addSlotToContainer(new SlotInvSlot(base.ingredients, index, 8 + index * 18, 92));
        }
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = super.getNetworkedFields();
        ret.add("energy");
        ret.add("progress");
        ret.add("guiProgress");
        ret.add("recipeOutput");
        return ret;
    }
}
