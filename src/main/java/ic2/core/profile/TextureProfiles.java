package ic2.core.profile;

import ic2.core.init.MainConfig;
import ic2.core.util.ConfigUtil;
import net.minecraft.client.Minecraft;

/**
 * Texture profile selection (point 37 of the 2.8.222 port). Mirrors
 * upstream's [profiles] section: set "selected = Classic" under
 * [profiles] in config/IC2.ini to get the classic look; anything
 * else (or a missing entry) keeps the default Experimental look.
 * Only ever called on the client.
 */
public class TextureProfiles {

    public static boolean isClassicSelected() {
        try {
            String selected = ConfigUtil.getString(MainConfig.get(), "profiles/selected");
            return selected != null && selected.trim().equalsIgnoreCase("Classic");
        } catch (Throwable ignored) {
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    public static void applyClient() {
        if (!isClassicSelected()) {
            return;
        }
        try {
            java.lang.reflect.Field packs = null;
            for (String name : new String[]{"defaultResourcePacks", "field_110449_ao"}) {
                try {
                    packs = Minecraft.class.getDeclaredField(name);
                    break;
                } catch (NoSuchFieldException ignored) {
                }
            }
            if (packs == null) {
                return;
            }
            packs.setAccessible(true);
            ((java.util.List) packs.get(Minecraft.getMinecraft())).add(new ClassicTexturePack());
        } catch (Throwable ignored) {
        }
    }
}
