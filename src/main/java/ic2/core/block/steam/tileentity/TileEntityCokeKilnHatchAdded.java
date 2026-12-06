package ic2.core.block.steam.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IHasGui;
import ic2.core.block.TileEntityInventory;
import ic2.core.block.invslot.InvSlot;
import ic2.core.block.steam.container.ContainerCokeKilnHatch;
import ic2.core.block.steam.gui.GuiCokeKilnHatch;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;

/** Coke kiln hatch (2.8.222 port): the single input slot of the kiln. */
public class TileEntityCokeKilnHatchAdded extends TileEntityInventory implements IHasGui {

    public final InvSlot inventory = new InvSlot(this, "inventory", 1, InvSlot.Access.IO, 1, InvSlot.InvSide.ANY);

    @Override
    public String getInventoryName() {
        return "tile.coke_kiln_hatch.name";
    }

    public ContainerCokeKilnHatch getGuiContainer(EntityPlayer player) {
        return new ContainerCokeKilnHatch(player, this);
    }

    @SideOnly(Side.CLIENT)
    public GuiScreen getGui(EntityPlayer player, boolean isAdmin) {
        return new GuiCokeKilnHatch(player, this);
    }

    public void onGuiClosed(EntityPlayer player) {
    }
}
