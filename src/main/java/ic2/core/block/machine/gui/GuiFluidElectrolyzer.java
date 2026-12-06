package ic2.core.block.machine.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.machine.container.ContainerFluidElectrolyzer;
import ic2.core.block.machine.tileentity.TileEntityFluidElectrolyzer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import org.lwjgl.opengl.GL11;

import java.util.Arrays;

/**
 * GUI for the added fluid electrolyzer (2.8.222 port). The background is
 * the 2.8.222 electrolyzer GUI texture with the unused upgrade column
 * removed and container slots added; the three tank gauges (water in,
 * hydrogen and oxygen out), the operation progress and the charge level
 * are drawn dynamically over it.
 */
@SideOnly(Side.CLIENT)
public class GuiFluidElectrolyzer extends GuiContainer
{
	private static final ResourceLocation background = new ResourceLocation("ic2", "textures/gui/GUIFluidElectrolyzer.png");
	private static final int TANK_WIDTH = 16;
	private static final int TANK_HEIGHT = 48;
	private final ContainerFluidElectrolyzer container;

	public GuiFluidElectrolyzer(ContainerFluidElectrolyzer container)
	{
		super(container);
		this.container = container;
		this.ySize = 166;
	}

	@Override
	protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY)
	{
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		this.mc.getTextureManager().bindTexture(background);
		this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, this.xSize, this.ySize);
		TileEntityFluidElectrolyzer base = this.container.base;


		// Operation progress and charge level bars between the tanks.
		drawBar(this.guiLeft + 54, this.guiTop + 34, 44, 6, (float) base.progress / TileEntityFluidElectrolyzer.OPERATION_LENGTH, 0xFF7AC74F);
		drawBar(this.guiLeft + 54, this.guiTop + 44, 44, 6, base.getChargeFraction(), 0xFFF2C14E);


		this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
		drawTank(this.guiLeft + 32, this.guiTop + 12, base.inputTank);
		drawTank(this.guiLeft + 102, this.guiTop + 12, base.hydrogenTank);
		drawTank(this.guiLeft + 124, this.guiTop + 12, base.oxygenTank);
	}

	private static void drawBar(int x, int y, int width, int height, float fraction, int color)
	{
		drawRect(x, y, x + width, y + height, 0xFF4A4A4A);
		int filled = (int) (fraction * width);
		if (filled > 0)
			drawRect(x, y, x + filled, y + height, color);
	}

	private void drawTank(int x, int y, FluidTank tank)
	{
		drawRect(x - 1, y - 1, x + TANK_WIDTH + 1, y + TANK_HEIGHT + 1, 0xFF5A5A5A);
		drawRect(x, y, x + TANK_WIDTH, y + TANK_HEIGHT, 0xFFBFBFBF);
		FluidStack stack = tank.getFluid();
		if (stack != null && stack.amount > 0)
		{
			int filled = (int) ((long) stack.amount * TANK_HEIGHT / tank.getCapacity());
			if (filled > 0)
			{
				IIcon icon = stack.getFluid().getIcon(stack);
				if (icon != null)
					this.drawTexturedModelRectFromIcon(x, y + TANK_HEIGHT - filled, icon, TANK_WIDTH, filled);
				else
					drawRect(x, y + TANK_HEIGHT - filled, x + TANK_WIDTH, y + TANK_HEIGHT, 0xFF3F76E4);
			}
		}
	}

	@Override
	protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY)
	{
		this.fontRendererObj.drawString(StatCollector.translateToLocal("ic2.Electrolyzer.gui.name"), 8, 6, 4210752);
		this.fontRendererObj.drawString(this.container.base.getEnergyStored() + " EU", 30, 67, 4210752);
	}

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks)
	{
		super.drawScreen(mouseX, mouseY, partialTicks);
		TileEntityFluidElectrolyzer base = this.container.base;
		this.drawTankTooltip(mouseX, mouseY, this.guiLeft + 32, this.guiTop + 12, base.inputTank);
		this.drawTankTooltip(mouseX, mouseY, this.guiLeft + 102, this.guiTop + 12, base.hydrogenTank);
		this.drawTankTooltip(mouseX, mouseY, this.guiLeft + 124, this.guiTop + 12, base.oxygenTank);
	}

	private void drawTankTooltip(int mouseX, int mouseY, int x, int y, FluidTank tank)
	{
		if (mouseX >= x && mouseX < x + TANK_WIDTH && mouseY >= y && mouseY < y + TANK_HEIGHT)
		{
			FluidStack stack = tank.getFluid();
			String name = stack == null ? StatCollector.translateToLocal("ic2.Electrolyzer.gui.empty") : stack.getFluid().getLocalizedName(stack);
			int amount = stack == null ? 0 : stack.amount;
			this.drawHoveringText(Arrays.asList(name, amount + " / " + tank.getCapacity() + " mB"), mouseX, mouseY, this.fontRendererObj);
		}
	}
}
