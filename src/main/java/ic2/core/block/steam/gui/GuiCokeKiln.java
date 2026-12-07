package ic2.core.block.steam.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.steam.container.ContainerCokeKiln;
import ic2.core.block.steam.tileentity.TileEntityCokeKilnAdded;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;

/** Coke kiln controller GUI: output slot + progress arrow. */
@SideOnly(Side.CLIENT)
public class GuiCokeKiln extends GuiContainer {

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("ic2", "textures/gui/container/coke_kiln.png");

    private final TileEntityCokeKilnAdded tile;

    public GuiCokeKiln(EntityPlayer player, TileEntityCokeKilnAdded tile) {
        super(new ContainerCokeKiln(player, tile));
        this.tile = tile;
        this.xSize = 176;
        this.ySize = 166;
    }

    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal(this.tile.getInventoryName());
        this.fontRendererObj.drawString(title,
                (this.xSize - this.fontRendererObj.getStringWidth(title)) / 2, 6, 0x404040);
        this.fontRendererObj.drawString(
                StatCollector.translateToLocal("container.inventory"), 8, this.ySize - 94, 0x404040);
        if (!this.tile.getActive()) {
            String hint = StatCollector.translateToLocal("cokeKiln.gui.structure");
            this.fontRendererObj.drawString(hint,
                    (this.xSize - this.fontRendererObj.getStringWidth(hint)) / 2, 60, 0xA0A0A0);
        }
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(BACKGROUND);
        ic2.core.client.gui.CustomTexture.draw(this.guiLeft, this.guiTop, this.xSize, this.ySize); // exact-size texture, not a 256x256 sheet (see CustomTexture)
        int progress = (int) (this.tile.getProgressFraction() * 24);
        if (progress > 0) {
            drawRect(this.guiLeft + 56, this.guiTop + 40, this.guiLeft + 56 + progress,
                    this.guiTop + 44, 0xFFE08020);
        }
    }
}
