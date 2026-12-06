package ic2.core.config;

import ic2.core.init.MainConfig;
import ic2.core.util.Config;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.StatCollector;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * One section of the IC2 config editor: subsections as buttons that
 * drill deeper, and every value of the section as a labelled text field.
 * Values are stored as strings in the config file, so the editor edits
 * the string form (same freedom - and same responsibility - as editing
 * IC2.ini by hand). "Done" writes changed values back through
 * {@link Config.Value#set(Object)} and saves via {@link MainConfig#save()};
 * most settings are read at startup and apply on the next game start.
 */
public class GuiIc2ConfigSection extends GuiScreen {

    private static class FieldHolder {
        final Config.Value value;
        final GuiTextField field;

        FieldHolder(Config.Value value, GuiTextField field) {
            this.value = value;
            this.field = field;
        }
    }

    private final GuiScreen parent;
    private final Config section;
    private final String path;
    private final List<Config> subsections = new ArrayList<Config>();
    private final List<Config.Value> values = new ArrayList<Config.Value>();
    private final List<FieldHolder> fields = new ArrayList<FieldHolder>();
    /** Unapplied edits, kept across scroll rebuilds of the field list. */
    private final Map<Config.Value, String> pending = new IdentityHashMap<Config.Value, String>();
    private int scrollOffset;

    public GuiIc2ConfigSection(GuiScreen parent, Config section, String path) {
        this.parent = parent;
        this.section = section;
        this.path = path;
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        this.subsections.clear();
        this.values.clear();
        Iterator<Config> sections = this.section.sectionIterator();
        while (sections.hasNext()) {
            this.subsections.add(sections.next());
        }
        Iterator<Config.Value> vals = this.section.valueIterator();
        while (vals.hasNext()) {
            this.values.add(vals.next());
        }
        this.refreshRows();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    private int totalRows() {
        return this.subsections.size() + this.values.size();
    }

    private int rowsVisible() {
        return Math.max(1, (this.height - 96) / 24);
    }

    private int contentLeft() {
        return Math.max(8, this.width / 2 - 196);
    }

    private void stashEdits() {
        for (FieldHolder holder : this.fields) {
            this.pending.put(holder.value, holder.field.getText());
        }
    }

    @SuppressWarnings("unchecked")
    private void refreshRows() {
        stashEdits();
        this.buttonList.clear();
        this.fields.clear();
        int visible = Math.min(rowsVisible(), totalRows() - this.scrollOffset);
        int top = 52;
        for (int i = 0; i < visible; i++) {
            int row = this.scrollOffset + i;
            int y = top + i * 24;
            if (row < this.subsections.size()) {
                this.buttonList.add(new GuiButton(2000 + row, contentLeft(), y, 392, 20,
                        this.subsections.get(row).name + " >"));
            } else {
                Config.Value value = this.values.get(row - this.subsections.size());
                GuiTextField field = new GuiTextField(this.fontRendererObj,
                        contentLeft() + 188, y + 1, 204, 18);
                String pendingText = this.pending.get(value);
                field.setText(pendingText != null ? pendingText : value.getString());
                field.setMaxStringLength(512);
                this.fields.add(new FieldHolder(value, field));
            }
        }
        this.buttonList.add(new GuiButton(1000, this.width / 2 - 202, this.height - 28, 200, 20,
                StatCollector.translateToLocal("gui.done")));
        this.buttonList.add(new GuiButton(1001, this.width / 2 + 2, this.height - 28, 200, 20,
                StatCollector.translateToLocal("gui.cancel")));
    }

    private void applyChanges() {
        stashEdits();
        boolean changed = false;
        for (Map.Entry<Config.Value, String> entry : this.pending.entrySet()) {
            Config.Value value = entry.getKey();
            String text = entry.getValue();
            if (!text.equals(value.getString())) {
                value.set(text);
                changed = true;
            }
        }
        this.pending.clear();
        if (changed) {
            MainConfig.save();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 1000) {
            this.applyChanges();
            this.mc.displayGuiScreen(this.parent);
        } else if (button.id == 1001) {
            this.mc.displayGuiScreen(this.parent);
        } else if (button.id >= 2000) {
            Config target = this.subsections.get(button.id - 2000);
            this.mc.displayGuiScreen(new GuiIc2ConfigSection(this, target,
                    this.path + "/" + target.name));
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        for (FieldHolder holder : this.fields) {
            holder.field.mouseClicked(mouseX, mouseY, mouseButton);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) { // ESC acts as Cancel
            this.mc.displayGuiScreen(this.parent);
            return;
        }
        for (FieldHolder holder : this.fields) {
            if (holder.field.isFocused()) {
                holder.field.textboxKeyTyped(typedChar, keyCode);
                return;
            }
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public void handleMouseInput() {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            int maxOffset = Math.max(0, totalRows() - rowsVisible());
            int step = wheel > 0 ? -1 : 1;
            int next = Math.min(maxOffset, Math.max(0, this.scrollOffset + step));
            if (next != this.scrollOffset) {
                this.scrollOffset = next;
                // refreshRows() first stashes the visible fields' texts
                // into `pending`, so scrolling never loses an edit.
                this.refreshRows();
            }
        }
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        for (FieldHolder holder : this.fields) {
            holder.field.updateCursorCounter();
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        String title = StatCollector.translateToLocal("ic2.configGui.title") + " - " + this.path;
        this.drawCenteredString(this.fontRendererObj, title, this.width / 2, 16, 0xFFFFFF);
        this.drawCenteredString(this.fontRendererObj,
                StatCollector.translateToLocal("ic2.configGui.hint"),
                this.width / 2, 30, 0xA0A0A0);

        int top = 52;
        int visible = Math.min(rowsVisible(), totalRows() - this.scrollOffset);
        for (int i = 0; i < visible; i++) {
            int row = this.scrollOffset + i;
            if (row >= this.subsections.size()) {
                Config.Value value = this.values.get(row - this.subsections.size());
                int y = top + i * 24 + 6;
                String name = this.fontRendererObj.trimStringToWidth(value.name, 180);
                this.drawString(this.fontRendererObj, name, contentLeft(), y, 0xFFFFFF);
            }
        }
        for (FieldHolder holder : this.fields) {
            holder.field.drawTextBox();
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}
