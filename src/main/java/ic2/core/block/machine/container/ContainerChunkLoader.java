package ic2.core.block.machine.container;

import ic2.core.block.machine.tileentity.TileEntityChunkLoaderAdded;
import ic2.core.slot.SlotInvSlot;
import java.util.List;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Chunk loader container: discharge slot (from ContainerElectricMachine)
 * plus the four upgrade slots; the chunk grid itself is pure GUI.
 */
public class ContainerChunkLoader extends ContainerElectricMachine<TileEntityChunkLoaderAdded> {

    public final TileEntityChunkLoaderAdded base;

    public ContainerChunkLoader(EntityPlayer player, TileEntityChunkLoaderAdded base) {
        super(player, base, 248, 152, 84);
        this.base = base;
        for (int i = 0; i < 4; i++) {
            this.addSlotToContainer(new SlotInvSlot(base.upgradeSlot, i, 152, 8 + i * 18));
        }
    }

    @Override
    public List<String> getNetworkedFields() {
        List<String> ret = super.getNetworkedFields();
        ret.add("energy");
        ret.add("chunksLow");
        ret.add("chunksHigh");
        return ret;
    }
}
