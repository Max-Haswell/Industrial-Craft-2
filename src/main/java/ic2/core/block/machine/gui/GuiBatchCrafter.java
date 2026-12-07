package ic2.core.block.machine.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.machine.container.ContainerBatchCrafter;
import ic2.core.block.machine.tileentity.TileEntityBatchCrafterAdded;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;

/** Batch crafter GUI: template grid, ingredients, outputs, progress. */
@SideOnly(Side.CLIENT)
public class GuiBatchCrafter extends GuiContainer {

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("ic2", "textures/gui/container/batch_crafter.png");

    private final TileEntityBatchCrafterAdded tile;

    public GuiBatchCrafter(EntityPlayer player, TileEntityBatchCrafterAdded tile) {
        super(new ContainerBatchCrafter(player, tile));
        this.tile = tile;
        this.xSize = 176;
        this.ySize = 232;
    }

    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal(this.tile.getInventoryName());
        this.fontRendererObj.drawString(title, 8, 6, 0x404040);
        this.fontRendererObj.drawString(
                StatCollector.translateToLocal("container.inventory"), 8, 140, 0x404040);
        this.fontRendererObj.drawString(this.tile.getEnergyStored() + " EU", 8, 124, 0x404040);
        ItemStack output = this.tile.recipeOutput;
        if (output != null) {
            String name = output.getDisplayName();
            this.fontRendererObj.drawString(name, 92, 76, 0x404040);
        }
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(BACKGROUND);
        ic2.core.client.gui.CustomTexture.draw(this.guiLeft, this.guiTop, this.xSize, this.ySize); // exact-size texture, not a 256x256 sheet (see CustomTexture)
        int progress = (int) (this.tile.getGuiProgress() * 24);
        if (progress > 0) {
            drawRect(this.guiLeft + 88, this.guiTop + 40, this.guiLeft + 88 + progress,
                    this.guiTop + 44, 0xFF7AC74F);
        }
    }
}
