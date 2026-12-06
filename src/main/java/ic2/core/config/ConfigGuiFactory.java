package ic2.core.config;

import cpw.mods.fml.client.IModGuiFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;

import java.util.Set;

/**
 * In-game configuration editor entry point (queue point 39), registered
 * through the {@code guiFactory} attribute of the {@code @Mod} annotation.
 * FML instantiates this class on the client only, when the player opens
 * Mods -&gt; IndustrialCraft 2 -&gt; Config, so the client-only GUI classes
 * behind it are never loaded on a dedicated server.
 *
 * <p>IC2 does not use Forge's {@code Configuration} (it has its own
 * {@code ic2.core.util.Config} tree behind {@code MainConfig}), so the
 * stock {@code GuiConfig} cannot drive it; {@link GuiIc2Config} is a
 * small bespoke editor over that tree instead.</p>
 */
public class ConfigGuiFactory implements IModGuiFactory {

    @Override
    public void initialize(Minecraft minecraftInstance) {
    }

    @Override
    public Class<? extends GuiScreen> mainConfigGuiClass() {
        return GuiIc2Config.class;
    }

    @Override
    public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
        return null;
    }

    @Override
    public RuntimeOptionGuiHandler getHandlerFor(RuntimeOptionCategoryElement element) {
        return null;
    }
}
