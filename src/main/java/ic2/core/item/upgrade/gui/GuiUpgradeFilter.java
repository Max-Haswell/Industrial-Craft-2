package ic2.core.item.upgrade.gui;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ic2.core.item.upgrade.HandHeldUpgradeFilter;
import ic2.core.item.upgrade.container.ContainerUpgradeFilter;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import org.lwjgl.opengl.GL11;

/** Advanced upgrade filter GUI (point 32). */
@SideOnly(Side.CLIENT)
public class GuiUpgradeFilter extends GuiContainer {

    private static final ResourceLocation BACKGROUND =
            new ResourceLocation("ic2", "textures/gui/container/upgrade_filter.png");
    private static final String[] MODES = {"direct", "comparison", "range"};
    private static final String[] PROPS = {"meta", "damage", "energy", "ore", "nbt"};
    private static final String[] OPS = {"less", "less_or_equal", "greater", "greater_or_equal"};
    private static final String[] NBT_MODES = {"ignored", "fuzzy", "exact"};

    private final ContainerUpgradeFilter container;

    public GuiUpgradeFilter(EntityPlayer player, HandHeldUpgradeFilter base) {
        super(new ContainerUpgradeFilter(player, base));
        this.container = (ContainerUpgradeFilter) this.inventorySlots;
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.buttonList.clear();
        int x = this.guiLeft;
        int y = this.guiTop;
        this.buttonList.add(new GuiButton(0, x + 66, y + 16, 100, 16, "Mode"));
        this.buttonList.add(new GuiButton(1, x + 66, y + 34, 100, 16, "Property"));
        this.buttonList.add(new GuiButton(2, x + 66, y + 52, 48, 16, "Operator"));
        this.buttonList.add(new GuiButton(3, x + 118, y + 52, 48, 16, "NBT"));
        String[] adj = {"-16", "-1", "+1", "+16"};
        for (int i = 0; i < 4; i++) {
            this.buttonList.add(new GuiButton(10 + i, x + 8 + i * 24, y + 88, 22, 14, adj[i]));
            this.buttonList.add(new GuiButton(20 + i, x + 8 + i * 24, y + 118, 22, 14, adj[i]));
            this.buttonList.add(new GuiButton(30 + i, x + 104 + i * 24, y + 118, 22, 14, adj[i]));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        super.actionPerformed(button);
        this.mc.playerController.sendEnchantPacket(this.inventorySlots.windowId, button.id);
    }

    private String tr(String key) {
        return StatCollector.translateToLocal("upgrade.advancedGUI." + key);
    }

    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        this.fontRendererObj.drawString("Filter", 8, 6, 0x404040);
        this.fontRendererObj.drawString(tr(MODES[this.container.mode]), 8, 20, 0x404040);
        this.fontRendererObj.drawString(tr(PROPS[this.container.property]), 8, 38, 0x404040);
        this.fontRendererObj.drawString(
                OPS[this.container.op] + " / " + NBT_MODES[this.container.nbtMode], 8, 56, 0x404040);
        this.fontRendererObj.drawString("Value: " + this.container.value, 112, 78, 0x404040);
        this.fontRendererObj.drawString(this.container.min + " .. " + this.container.max, 112, 108, 0x404040);
        this.fontRendererObj.drawString(
                StatCollector.translateToLocal("container.inventory"), 8, 74, 0x404040);
    }

    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(BACKGROUND);
        ic2.core.client.gui.CustomTexture.draw(this.guiLeft, this.guiTop, this.xSize, this.ySize); // exact-size texture, not a 256x256 sheet (see CustomTexture)
    }
}
