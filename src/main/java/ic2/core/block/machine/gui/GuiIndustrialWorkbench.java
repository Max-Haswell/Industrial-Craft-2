package ic2.core.block.machine.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.IC2;
import ic2.core.block.machine.container.ContainerIndustrialWorkbench;
import ic2.core.block.machine.tileentity.TileEntityIndustrialWorkbenchAdded;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;

/**
 * Industrial workbench GUI (2.8.222 port): crafting grid + result,
 * hammer/cutter tool slots, ingredient storage, and a row of buttons
 * opening the GUIs of adjacent machines.
 */
@SideOnly(Side.CLIENT)
public class GuiIndustrialWorkbench extends GuiContainer {

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("ic2", "textures/gui/container/industrial_workbench.png");
    private static final String[] DIR_LETTERS = {"D", "U", "N", "S", "W", "E"};

    private final TileEntityIndustrialWorkbenchAdded tile;
    private List<TileEntity> adjacentCache;

    public GuiIndustrialWorkbench(EntityPlayer player, TileEntityIndustrialWorkbenchAdded tile) {
        super(new ContainerIndustrialWorkbench(player, tile));
        this.tile = tile;
        this.xSize = 176;
        this.ySize = 232;
    }

    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal(this.tile.getInventoryName());
        this.fontRendererObj.drawString(title, 8, 6, 0x404040);
        this.fontRendererObj.drawString(
                StatCollector.translateToLocal("IndustrialWorkbench.gui.adjacent"), 8, 68, 0x404040);
        this.fontRendererObj.drawString(
                StatCollector.translateToLocal("container.inventory"), 8, 140, 0x404040);
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(BACKGROUND);
        ic2.core.client.gui.CustomTexture.draw(this.guiLeft, this.guiTop, this.xSize, this.ySize); // exact-size texture, not a 256x256 sheet (see CustomTexture)

        // Refreshed once per frame here; drawScreen reuses the cache
        // instead of rescanning the six neighbours a second time.
        List<TileEntity> adjacent = this.tile.getAdjacentMachines();
        this.adjacentCache = adjacent;
        for (int i = 0; i < 6; i++) {
            int x = this.guiLeft + 8 + i * 28;
            int y = this.guiTop + 78;
            boolean present = i < adjacent.size() && adjacent.get(i) != null;
            drawRect(x, y, x + 24, y + 12, present ? 0xFF8B8B8B : 0xFF6E6E6E);
            if (present) {
                drawRect(x, y, x + 24, y + 1, 0xFFFFFFFF);
                drawRect(x, y, x + 1, y + 12, 0xFFFFFFFF);
                drawRect(x, y + 11, x + 24, y + 12, 0xFF555555);
                drawRect(x + 23, y, x + 24, y + 12, 0xFF555555);
            }
            String letter = DIR_LETTERS[i];
            this.fontRendererObj.drawString(letter,
                    x + 12 - this.fontRendererObj.getStringWidth(letter) / 2, y + 2,
                    present ? 0xFFFFFF : 0xAAAAAA);
        }
    }

    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        List<TileEntity> adjacent = this.adjacentCache != null
                ? this.adjacentCache : this.tile.getAdjacentMachines();
        for (int i = 0; i < 6; i++) {
            int x = this.guiLeft + 8 + i * 28;
            int y = this.guiTop + 78;
            if (mouseX >= x && mouseX < x + 24 && mouseY >= y && mouseY < y + 12
                    && i < adjacent.size() && adjacent.get(i) instanceof ic2.core.block.TileEntityInventory) {
                String name = StatCollector.translateToLocal(
                        ((ic2.core.block.TileEntityInventory) adjacent.get(i)).getInventoryName());
                this.drawHoveringText(Arrays.asList(name), mouseX, mouseY, this.fontRendererObj);
            }
        }
    }

    protected void mouseClicked(int mouseX, int mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);
        if (button != 0) {
            return;
        }
        List<TileEntity> adjacent = this.tile.getAdjacentMachines();
        for (int i = 0; i < 6; i++) {
            int x = this.guiLeft + 8 + i * 28;
            int y = this.guiTop + 78;
            if (mouseX >= x && mouseX < x + 24 && mouseY >= y && mouseY < y + 12
                    && i < adjacent.size() && adjacent.get(i) != null) {
                ForgeDirection dir = ForgeDirection.getOrientation(i);
                IC2.network.get().initiateClientTileEntityEvent(this.tile, dir.ordinal() + 1);
                return;
            }
        }
    }
}
