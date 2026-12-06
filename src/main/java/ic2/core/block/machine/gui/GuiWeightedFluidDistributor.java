package ic2.core.block.machine.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.machine.container.ContainerWeightedFluidDistributor;
import ic2.core.block.machine.tileentity.TileEntityWeightedFluidDistributorAdded;
import java.util.Arrays;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;

/** Weighted fluid distributor GUI: priority list + tank gauge. */
@SideOnly(Side.CLIENT)
public class GuiWeightedFluidDistributor extends GuiWeightedDistributor {

    private static final int TANK_WIDTH = 34;
    private static final int TANK_HEIGHT = 52;

    private final TileEntityWeightedFluidDistributorAdded fluidTile;

    public GuiWeightedFluidDistributor(EntityPlayer player, TileEntityWeightedFluidDistributorAdded tile) {
        super(new ContainerWeightedFluidDistributor(player, tile), tile, "weighted_fluid_distributor.png");
        this.fluidTile = tile;
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        super.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
        int x = this.guiLeft + 30;
        int y = this.guiTop + 17;
        drawRect(x - 1, y - 1, x + TANK_WIDTH + 1, y + TANK_HEIGHT + 1, 0xFF5A5A5A);
        drawRect(x, y, x + TANK_WIDTH, y + TANK_HEIGHT, 0xFFBFBFBF);
        FluidStack stack = this.fluidTile.tank.getFluid();
        if (stack != null && stack.amount > 0) {
            int filled = (int) ((long) stack.amount * TANK_HEIGHT / this.fluidTile.tank.getCapacity());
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
        int x = this.guiLeft + 30;
        int y = this.guiTop + 17;
        if (mouseX >= x && mouseX < x + TANK_WIDTH && mouseY >= y && mouseY < y + TANK_HEIGHT) {
            FluidStack stack = this.fluidTile.tank.getFluid();
            String name = stack == null
                    ? StatCollector.translateToLocal("ic2.Electrolyzer.gui.empty")
                    : stack.getFluid().getLocalizedName(stack);
            int amount = stack == null ? 0 : stack.amount;
            this.drawHoveringText(Arrays.asList(name, amount + " / " + this.fluidTile.tank.getCapacity() + " mB"),
                    mouseX, mouseY, this.fontRendererObj);
        }
    }
}
