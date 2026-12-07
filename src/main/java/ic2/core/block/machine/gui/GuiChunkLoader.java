package ic2.core.block.machine.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.machine.container.ContainerChunkLoader;
import ic2.core.block.machine.tileentity.TileEntityChunkLoaderAdded;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;

/**
 * Chunk loader GUI (2.8.222 port): a 9x9 chunk grid around the loader's
 * own chunk; clicking a cell toggles it via a tile entity network event.
 * Selected chunks are tinted green (red while unpowered).
 */
@SideOnly(Side.CLIENT)
public class GuiChunkLoader extends GuiContainer {

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("ic2", "textures/gui/container/chunk_loader.png");
    private static final int GRID_X = 4;
    private static final int GRID_Y = 18;
    private static final int CELL = 15;

    private final TileEntityChunkLoaderAdded tile;

    public GuiChunkLoader(EntityPlayer player, TileEntityChunkLoaderAdded tile) {
        super(new ContainerChunkLoader(player, tile));
        this.tile = tile;
        this.xSize = 176;
        this.ySize = 248;
    }

    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal(this.tile.getInventoryName());
        this.fontRendererObj.drawString(title, 8, 6, 0x404040);
        this.fontRendererObj.drawString(
                StatCollector.translateToLocal("container.inventory"), 8, 157, 0x404040);
        String energy = this.tile.getEnergyStored() + " EU";
        this.fontRendererObj.drawString(energy, 168 - this.fontRendererObj.getStringWidth(energy), 116, 0x404040);
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(BACKGROUND);
        ic2.core.client.gui.CustomTexture.draw(this.guiLeft, this.guiTop, this.xSize, this.ySize); // exact-size texture, not a 256x256 sheet (see CustomTexture)

        boolean active = this.tile.getActive();
        for (int dz = -4; dz <= 4; dz++) {
            for (int dx = -4; dx <= 4; dx++) {
                int x = this.guiLeft + GRID_X + (dx + 4) * CELL;
                int y = this.guiTop + GRID_Y + (dz + 4) * CELL;
                if (this.tile.isChunkMarked(dx, dz)) {
                    drawRect(x, y, x + CELL - 1, y + CELL - 1,
                            active ? 0x8064C864 : 0x80C86464);
                }
                if (dx == 0 && dz == 0) {
                    drawRect(x - 1, y - 1, x + CELL, y, 0xFFFFFFFF);
                    drawRect(x - 1, y + CELL - 1, x + CELL, y + CELL, 0xFFFFFFFF);
                    drawRect(x - 1, y, x, y + CELL - 1, 0xFFFFFFFF);
                    drawRect(x + CELL - 1, y, x + CELL, y + CELL - 1, 0xFFFFFFFF);
                }
            }
        }
    }

    protected void mouseClicked(int mouseX, int mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);
        if (button != 0) {
            return;
        }
        int relX = mouseX - (this.guiLeft + GRID_X);
        int relY = mouseY - (this.guiTop + GRID_Y);
        if (relX < 0 || relY < 0 || relX >= 9 * CELL || relY >= 9 * CELL) {
            return;
        }
        int dx = relX / CELL - 4;
        int dz = relY / CELL - 4;
        IC2.network.get().initiateClientTileEntityEvent(this.tile, 1 + (dz + 4) * 9 + (dx + 4));
    }
}
