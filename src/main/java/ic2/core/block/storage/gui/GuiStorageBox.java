package ic2.core.block.storage.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.storage.container.ContainerStorageBox;
import ic2.core.block.storage.tileentity.TileEntityStorageBox;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;

/**
 * Storage box GUI (2.8.222 port). Backgrounds are generated matching the
 * 2.8.222 layout: 9 columns (18 for the iridium box), then the player
 * inventory.
 */
@SideOnly(Side.CLIENT)
public class GuiStorageBox extends GuiContainer {

    private final TileEntityStorageBox tile;
    private final ResourceLocation background;

    public GuiStorageBox(EntityPlayer player, TileEntityStorageBox tile) {
        super(new ContainerStorageBox(player, tile));
        this.tile = tile;
        int size = tile.getInvSize();
        if (size > 63) {
            this.xSize = 338;
            this.ySize = 238;
            this.background = new ResourceLocation("ic2", "textures/gui/container/storage_box_iridium.png");
        } else {
            int rows = size / 9;
            this.xSize = 176;
            this.ySize = 112 + rows * 18;
            this.background = new ResourceLocation("ic2", "textures/gui/container/storage_box_" + size + ".png");
        }
    }

    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal(this.tile.getInventoryName());
        this.fontRendererObj.drawString(title, 8, 6, 0x404040);
        int rows = this.tile.getInvSize() > 63 ? 7 : this.tile.getInvSize() / 9;
        this.fontRendererObj.drawString(
                StatCollector.translateToLocal("container.inventory"),
                8, this.ySize - 94 + 32, 0x404040);
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(this.background);
        int left = (this.width - this.xSize) / 2;
        int top = (this.height - this.ySize) / 2;
        ic2.core.client.gui.CustomTexture.draw(left, top, this.xSize, this.ySize); // exact-size texture, not a 256x256 sheet (see CustomTexture)
    }
}
