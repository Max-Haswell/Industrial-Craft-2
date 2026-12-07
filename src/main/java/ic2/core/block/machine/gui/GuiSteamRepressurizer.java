package ic2.core.block.machine.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.machine.container.ContainerSteamRepressurizer;
import ic2.core.block.machine.tileentity.TileEntitySteamRepressurizerAdded;
import java.util.Arrays;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import org.lwjgl.opengl.GL11;

/**
 * Steam re-pressurizer GUI (2.8.222 layout): input gauge on the left,
 * output gauge on the right; when no standard steam fluid is registered
 * the upstream "NO STEAM FOUND" notice is shown.
 */
@SideOnly(Side.CLIENT)
public class GuiSteamRepressurizer extends GuiContainer {

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("ic2", "textures/gui/container/steam_repressurizer.png");
    private static final int TANK_WIDTH = 34;
    private static final int TANK_HEIGHT = 52;

    private final TileEntitySteamRepressurizerAdded tile;

    public GuiSteamRepressurizer(EntityPlayer player, TileEntitySteamRepressurizerAdded tile) {
        super(new ContainerSteamRepressurizer(player, tile));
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
        if (!TileEntitySteamRepressurizerAdded.hasStandardSteam()) {
            String top = StatCollector.translateToLocal("ic2.SteamRepressurizer.te.top");
            String bottom = StatCollector.translateToLocal("ic2.SteamRepressurizer.te.bottom");
            this.fontRendererObj.drawString(top,
                    (this.xSize - this.fontRendererObj.getStringWidth(top)) / 2, 19, 0xA00000);
            this.fontRendererObj.drawString(bottom,
                    (this.xSize - this.fontRendererObj.getStringWidth(bottom)) / 2, 63, 0xA00000);
        }
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(BACKGROUND);
        ic2.core.client.gui.CustomTexture.draw(this.guiLeft, this.guiTop, this.xSize, this.ySize); // exact-size texture, not a 256x256 sheet (see CustomTexture)

        this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        drawTank(this.guiLeft + 17, this.guiTop + 17, this.tile.input);
        drawTank(this.guiLeft + 125, this.guiTop + 17, this.tile.output);
    }

    private void drawTank(int x, int y, FluidTank tank) {
        drawRect(x - 1, y - 1, x + TANK_WIDTH + 1, y + TANK_HEIGHT + 1, 0xFF5A5A5A);
        drawRect(x, y, x + TANK_WIDTH, y + TANK_HEIGHT, 0xFFBFBFBF);
        FluidStack stack = tank.getFluid();
        if (stack != null && stack.amount > 0) {
            int filled = (int) ((long) stack.amount * TANK_HEIGHT / tank.getCapacity());
            if (filled > 0) {
                IIcon icon = stack.getFluid().getIcon(stack);
                if (icon != null) {
                    this.drawTexturedModelRectFromIcon(x, y + TANK_HEIGHT - filled, icon, TANK_WIDTH, filled);
                } else {
                    drawRect(x, y + TANK_HEIGHT - filled, x + TANK_WIDTH, y + TANK_HEIGHT, 0xFFE8E8E8);
                }
            }
        }
    }

    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawTankTooltip(mouseX, mouseY, this.guiLeft + 17, this.guiTop + 17, this.tile.input);
        drawTankTooltip(mouseX, mouseY, this.guiLeft + 125, this.guiTop + 17, this.tile.output);
    }

    private void drawTankTooltip(int mouseX, int mouseY, int x, int y, FluidTank tank) {
        if (mouseX >= x && mouseX < x + TANK_WIDTH && mouseY >= y && mouseY < y + TANK_HEIGHT) {
            FluidStack stack = tank.getFluid();
            String name = stack == null
                    ? StatCollector.translateToLocal("ic2.Electrolyzer.gui.empty")
                    : stack.getFluid().getLocalizedName(stack);
            int amount = stack == null ? 0 : stack.amount;
            this.drawHoveringText(Arrays.asList(name, amount + " / " + tank.getCapacity() + " mB"),
                    mouseX, mouseY, this.fontRendererObj);
        }
    }
}
