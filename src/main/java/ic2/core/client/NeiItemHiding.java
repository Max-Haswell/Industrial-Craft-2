package ic2.core.client;

import ic2.core.Ic2Items;
import java.lang.reflect.Method;
import net.minecraft.item.ItemStack;

/**
 * Hides recipe-less creative-only items from the NEI item panel.
 *
 * <p>The plasma launcher is an upstream 2.2.828 creative weapon: no
 * recipe and not even a localization key upstream. It stays registered
 * (registry/API parity, and it works when spawned), but a nameless
 * recipe-less entry in the NEI grid only confuses players, so it is
 * hidden there. NEI is not a compile dependency of this build (and
 * neither is upstream's own {@code ic2.neiIntegration}, which uses the
 * same {@code API.hideItem} entry point), so the call is reflective
 * and silently does nothing when NEI is absent. It must run before
 * NEI builds its item list (NEI does that on load-complete; this runs
 * in pre-init). A wildcard-damage stack hides every variant of the
 * item, including the charged one NEI generates for electric tools.</p>
 *
 * <p>Client only in effect: called from the client branch of
 * {@code IC2.load}; the class itself references no client-only types,
 * so loading it on a server would be harmless.</p>
 */
public final class NeiItemHiding {

    private NeiItemHiding() {
    }

    public static void hideFromNei() {
        if (Ic2Items.plasmaLauncher == null) {
            return;
        }
        try {
            Class<?> api = Class.forName("codechicken.nei.api.API");
            Method hideItem = api.getMethod("hideItem", ItemStack.class);
            hideItem.invoke(null, new ItemStack(
                    Ic2Items.plasmaLauncher.getItem(), 1, Short.MAX_VALUE));
        } catch (Throwable ignored) {
            // NEI not installed or its API changed: nothing to hide from.
        }
    }
}
