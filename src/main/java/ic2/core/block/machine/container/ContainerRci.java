package ic2.core.block.machine.container;

import ic2.core.block.reactor.tileentity.TileEntityRciAdded;
import ic2.core.slot.SlotInvSlot;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;

/** Reactor coolant injector container (2.8.222 guidef layout). */
public class ContainerRci extends ContainerElectricMachine<TileEntityRciAdded> {

    public final TileEntityRciAdded base;

    public ContainerRci(EntityPlayer player, TileEntityRciAdded base) {
        super(player, base, 166, 152, 29);
        this.base = base;
        for (int index = 0; index < 9; index++) {
            this.addSlotToContainer(new SlotInvSlot(base.inputSlot, index,
                    61 + (index % 3) * 18, 16 + (index / 3) * 18));
        }
        this.addSlotToContainer(new SlotInvSlot(base.upgradeSlot, 0, 152, 7));
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = super.getNetworkedFields();
        ret.add("energy");
        return ret;
    }
}
