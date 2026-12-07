package ic2.core.block.personal.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.block.personal.TileEntityTradingTerminalAdded;
import ic2.core.block.personal.container.ContainerTradingTerminal;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;

/** Trading terminal GUI: nearby Trade-O-Mat offers with trade buttons. */
@SideOnly(Side.CLIENT)
public class GuiTradingTerminal extends GuiContainer {

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("ic2", "textures/gui/container/trading_terminal.png");

    private final ContainerTradingTerminal container;
    private final TileEntityTradingTerminalAdded tile;

    public GuiTradingTerminal(EntityPlayer player, TileEntityTradingTerminalAdded tile) {
        super(new ContainerTradingTerminal(player, tile));
        this.container = (ContainerTradingTerminal) this.inventorySlots;
        this.tile = tile;
        this.xSize = 176;
        this.ySize = 224;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.buttonList.clear();
        int shown = Math.min(8, this.container.traderCount);
        for (int i = 0; i < shown; i++) {
            this.buttonList.add(new GuiButton(i + 1, this.guiLeft + 108,
                    this.guiTop + 16 + i * 18, 58, 16, "Trade"));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        super.actionPerformed(button);
        ic2.core.IC2.network.get().initiateClientTileEntityEvent(
                this.tile, button.id);
        this.mc.playerController.sendEnchantPacket(this.inventorySlots.windowId, 0);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        int wanted = Math.min(8, this.container.traderCount);
        if (this.buttonList.size() != wanted) {
            initGui();
        }
    }

    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = StatCollector.translateToLocal(this.tile.getInventoryName());
        this.fontRendererObj.drawString(title, 8, 6, 0x404040);
        this.fontRendererObj.drawString("Range: " + this.container.range, 120, 6, 0x404040);
        for (int i = 0; i < Math.min(8, this.container.traderCount); i++) {
            int y = 20 + i * 18;
            ItemStack demand = this.container.getDemand(i);
            ItemStack offer = this.container.getOffer(i);
            String demandName = demand == null ? "-" : demand.getDisplayName();
            String offerName = offer == null ? "-" : offer.getDisplayName();
            String row = demandName + " -> " + offerName;
            this.fontRendererObj.drawString(row, 10, y, 0x404040);
        }
        this.fontRendererObj.drawString(
                StatCollector.translateToLocal("container.inventory"), 8, 130, 0x404040);
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(BACKGROUND);
        ic2.core.client.gui.CustomTexture.draw(this.guiLeft, this.guiTop, this.xSize, this.ySize); // exact-size texture, not a 256x256 sheet (see CustomTexture)
    }
}
