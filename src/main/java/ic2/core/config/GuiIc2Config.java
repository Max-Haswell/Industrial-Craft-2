package ic2.core.config;

import ic2.core.init.MainConfig;
import ic2.core.util.Config;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.StatCollector;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Top level of the in-game IC2 config editor: one button per section of
 * the {@code ic2.core.util.Config} tree behind {@link MainConfig}. Values
 * stored directly on the root section are offered as a leading
 * "general" entry. Opened via the Mods list Config button (see
 * {@link ConfigGuiFactory}); each section is edited in
 * {@link GuiIc2ConfigSection}.
 */
public class GuiIc2Config extends GuiScreen {

    private final GuiScreen parent;
    private final List<Config> sections = new ArrayList<Config>();
    private boolean rootHasValues;
    private int scrollOffset;

    public GuiIc2Config(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        this.sections.clear();
        Config root = MainConfig.get();
        if (root != null) {
            Iterator<Config> it = root.sectionIterator();
            while (it.hasNext()) {
                this.sections.add(it.next());
            }
            this.rootHasValues = root.valueIterator().hasNext();
        }
        this.refreshButtons();
    }

    private int rowsVisible() {
        return Math.max(1, (this.height - 84) / 24);
    }

    @SuppressWarnings("unchecked")
    private void refreshButtons() {
        this.buttonList.clear();
        int entries = this.sections.size() + (this.rootHasValues ? 1 : 0);
        int visible = Math.min(rowsVisible(), entries - this.scrollOffset);
        int x = this.width / 2 - 120;
        int y = 48;
        for (int i = 0; i < visible; i++) {
            int index = this.scrollOffset + i;
            String label;
            if (this.rootHasValues) {
                label = index == 0
                        ? StatCollector.translateToLocal("ic2.configGui.general")
                        : this.sections.get(index - 1).name;
            } else {
                label = this.sections.get(index).name;
            }
            this.buttonList.add(new GuiButton(index, x, y + i * 24, 240, 20, label));
        }
        this.buttonList.add(new GuiButton(1000, this.width / 2 - 100, this.height - 28, 200, 20,
                StatCollector.translateToLocal("gui.done")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 1000) {
            this.mc.displayGuiScreen(this.parent);
            return;
        }
        Config root = MainConfig.get();
        if (root == null) {
            return;
        }
        Config target;
        String path;
        if (this.rootHasValues) {
            if (button.id == 0) {
                target = root;
                path = StatCollector.translateToLocal("ic2.configGui.general");
            } else {
                target = this.sections.get(button.id - 1);
                path = target.name;
            }
        } else {
            target = this.sections.get(button.id);
            path = target.name;
        }
        this.mc.displayGuiScreen(new GuiIc2ConfigSection(this, target, path));
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int entries = this.sections.size() + (this.rootHasValues ? 1 : 0);
            int maxOffset = Math.max(0, entries - rowsVisible());
            int step = wheel > 0 ? -1 : 1;
            int next = Math.min(maxOffset, Math.max(0, this.scrollOffset + step));
            if (next != this.scrollOffset) {
                this.scrollOffset = next;
                this.refreshButtons();
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) { // ESC: back to the mods screen instead of closing the game GUI entirely
            this.mc.displayGuiScreen(this.parent);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        this.drawCenteredString(this.fontRendererObj,
                StatCollector.translateToLocal("ic2.configGui.title"),
                this.width / 2, 16, 0xFFFFFF);
        this.drawCenteredString(this.fontRendererObj,
                StatCollector.translateToLocal("ic2.configGui.hint"),
                this.width / 2, 30, 0xA0A0A0);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
