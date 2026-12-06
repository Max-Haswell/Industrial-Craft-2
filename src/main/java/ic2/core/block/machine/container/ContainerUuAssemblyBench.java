package ic2.core.block.machine.container;

import ic2.core.block.machine.tileentity.TileEntityUuAssemblyBenchAdded;
import net.minecraft.entity.player.EntityPlayer;

/** UU assembly bench container: identical layout to the batch crafter. */
public class ContainerUuAssemblyBench extends ContainerBatchCrafter {

    public ContainerUuAssemblyBench(EntityPlayer player, TileEntityUuAssemblyBenchAdded base) {
        super(player, base);
    }
}
