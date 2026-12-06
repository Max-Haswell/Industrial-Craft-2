package ic2.core.block.machine.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.machine.tileentity.TileEntityUuAssemblyBenchAdded;
import net.minecraft.entity.player.EntityPlayer;

/** UU assembly bench GUI: batch crafter layout, bench title. */
@SideOnly(Side.CLIENT)
public class GuiUuAssemblyBench extends GuiBatchCrafter {

    public GuiUuAssemblyBench(EntityPlayer player, TileEntityUuAssemblyBenchAdded tile) {
        super(player, tile);
    }
}
