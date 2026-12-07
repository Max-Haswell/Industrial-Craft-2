package ic2.core.block.steam.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.steam.container.ContainerCokeKilnGrate;
import ic2.core.block.steam.tileentity.TileEntityCokeKilnGrateAdded;
import java.util.Arrays;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;

/** Coke kiln grate GUI: creosote tank gauge. */
@SideOnly(Side.CLIENT)
public class GuiCokeKilnGrate extends GuiContainer {

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("ic2", "textures/gui/container/coke_kiln_grate.png");
    private static final int TANK_WIDTH = 34;
    private static final int TANK_HEIGHT = 52;

    private final TileEntityCokeKilnGrateAdded tile;

    public GuiCokeKilnGrate(EntityPlayer player, TileEntityCokeKilnGrateAdded tile) {
        super(new ContainerCokeKilnGrate(player, tile));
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
        FluidStack stack = this.tile.tank.getFluid();
        if (stack != null) {
            String amount = stack.amount + " mB";
            this.fontRendererObj.drawString(amount,
                    88 - this.fontRendererObj.getStringWidth(amount) / 2, 72, 0x404040);
        }
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(BACKGROUND);
        ic2.core.client.gui.CustomTexture.draw(this.guiLeft, this.guiTop, this.xSize, this.ySize); // exact-size texture, not a 256x256 sheet (see CustomTexture)

        this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        int x = this.guiLeft + 71;
        int y = this.guiTop + 17;
        drawRect(x - 1, y - 1, x + TANK_WIDTH + 1, y + TANK_HEIGHT + 1, 0xFF5A5A5A);
        drawRect(x, y, x + TANK_WIDTH, y + TANK_HEIGHT, 0xFFBFBFBF);
        FluidStack stack = this.tile.tank.getFluid();
        if (stack != null && stack.amount > 0) {
            int filled = (int) ((long) stack.amount * TANK_HEIGHT / this.tile.tank.getCapacity());
            if (filled > 0) {
                IIcon icon = stack.getFluid().getIcon(stack);
                if (icon != null) {
                    this.drawTexturedModelRectFromIcon(x, y + TANK_HEIGHT - filled, icon, TANK_WIDTH, filled);
                } else {
                    drawRect(x, y + TANK_HEIGHT - filled, x + TANK_WIDTH, y + TANK_HEIGHT, 0xFF3F76E4);
                }
            }
        }
    }

    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        int x = this.guiLeft + 71;
        int y = this.guiTop + 17;
        if (mouseX >= x && mouseX < x + TANK_WIDTH && mouseY >= y && mouseY < y + TANK_HEIGHT) {
            FluidStack stack = this.tile.tank.getFluid();
            String name = stack == null
                    ? StatCollector.translateToLocal("ic2.Electrolyzer.gui.empty")
                    : stack.getFluid().getLocalizedName(stack);
            int amount = stack == null ? 0 : stack.amount;
            this.drawHoveringText(Arrays.asList(name, amount + " / " + this.tile.tank.getCapacity() + " mB"),
                    mouseX, mouseY, this.fontRendererObj);
        }
    }
}
