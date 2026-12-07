package ic2.core.block.machine.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.machine.tileentity.TileEntityWeightedDistributor;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Container;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;

/**
 * Shared weighted distributor GUI: the six faces listed in priority order
 * with up/down buttons (sent to the server as tile entity events
 * 1 + faceOrdinal*2 + (raise ? 0 : 1)).
 */
@SideOnly(Side.CLIENT)
public abstract class GuiWeightedDistributor extends GuiContainer {

    protected static final int ROW_X = 70;
    protected static final int ROW_Y = 17;
    protected static final int ROW_HEIGHT = 18;

    protected final TileEntityWeightedDistributor tile;
    private final ResourceLocation background;

    protected GuiWeightedDistributor(Container container, TileEntityWeightedDistributor tile, String texture) {
        super(container);
        this.tile = tile;
        this.xSize = 216;
        this.ySize = 166;
        this.background = new ResourceLocation("ic2", "textures/gui/container/" + texture);
    }

    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal(this.tile.getInventoryName());
        this.fontRendererObj.drawString(title, 8, 6, 0x404040);
        this.fontRendererObj.drawString(
                StatCollector.translateToLocal("container.inventory"), 8, this.ySize - 94, 0x404040);

        for (int pos = 0; pos < 6; pos++) {
            ForgeDirection face = TileEntityWeightedDistributor.faceAt(this.tile.priorityData, pos);
            int y = ROW_Y + pos * ROW_HEIGHT;
            String label = (pos + 1) + ". " + faceName(face);
            this.fontRendererObj.drawString(label, ROW_X, y + 2, 0x404040);
        }
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(this.background);
        ic2.core.client.gui.CustomTexture.draw(this.guiLeft, this.guiTop, this.xSize, this.ySize); // exact-size texture, not a 256x256 sheet (see CustomTexture)

        for (int pos = 0; pos < 6; pos++) {
            int y = this.guiTop + ROW_Y + pos * ROW_HEIGHT;
            drawButton(this.guiLeft + 176, y, "^");
            drawButton(this.guiLeft + 192, y, "v");
        }
    }

    private void drawButton(int x, int y, String text) {
        drawRect(x, y, x + 14, y + 12, 0xFF8B8B8B);
        drawRect(x, y, x + 14, y + 1, 0xFFFFFFFF);
        drawRect(x, y, x + 1, y + 12, 0xFFFFFFFF);
        drawRect(x, y + 11, x + 14, y + 12, 0xFF555555);
        drawRect(x + 13, y, x + 14, y + 12, 0xFF555555);
        this.fontRendererObj.drawString(text,
                x + 7 - this.fontRendererObj.getStringWidth(text) / 2, y + 2, 0xFFFFFF);
    }

    protected void mouseClicked(int mouseX, int mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);
        if (button != 0) {
            return;
        }
        for (int pos = 0; pos < 6; pos++) {
            int y = this.guiTop + ROW_Y + pos * ROW_HEIGHT;
            ForgeDirection face = TileEntityWeightedDistributor.faceAt(this.tile.priorityData, pos);
            if (mouseY >= y && mouseY < y + 12) {
                if (mouseX >= this.guiLeft + 176 && mouseX < this.guiLeft + 190) {
                    IC2.network.get().initiateClientTileEntityEvent(this.tile, 1 + face.ordinal() * 2);
                    return;
                }
                if (mouseX >= this.guiLeft + 192 && mouseX < this.guiLeft + 206) {
                    IC2.network.get().initiateClientTileEntityEvent(this.tile, 2 + face.ordinal() * 2);
                    return;
                }
            }
        }
    }

    static String faceName(ForgeDirection face) {
        return StatCollector.translateToLocal("weighted.dir." + face.name().toLowerCase(java.util.Locale.ENGLISH));
    }
}
