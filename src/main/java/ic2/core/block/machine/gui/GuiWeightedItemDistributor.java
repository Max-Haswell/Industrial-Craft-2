package ic2.core.block.machine.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.machine.container.ContainerWeightedItemDistributor;
import ic2.core.block.machine.tileentity.TileEntityWeightedItemDistributorAdded;
import net.minecraft.entity.player.EntityPlayer;

/** Weighted item distributor GUI (2.8.222 port). */
@SideOnly(Side.CLIENT)
public class GuiWeightedItemDistributor extends GuiWeightedDistributor {

    public GuiWeightedItemDistributor(EntityPlayer player, TileEntityWeightedItemDistributorAdded tile) {
        super(new ContainerWeightedItemDistributor(player, tile), tile, "weighted_item_distributor.png");
    }
}
