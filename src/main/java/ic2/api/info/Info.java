package ic2.api.info;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.LoaderState;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;

/**
 * IC2 API info. Behaviour-identical to the 2.2.828 class, plus the
 * recipe-API flavour marker requested by UniDict (IC2-FORK-TASK):
 * addons can check {@link #API_FLAVOUR} (or
 * {@link ic2.api.recipe.RecipeApiVersion#API_FLAVOUR}) instead of
 * probing several classes reflectively.
 */
public class Info {

    /** Recipe/API layout flavour of this build: the legacy 1.7.10 API. */
    public static final String API_FLAVOUR = "legacy";

    public static IEnergyValueProvider itemEnergy;
    public static IFuelValueProvider itemFuel;
    public static Object ic2ModInstance;
    public static DamageSource DMG_ELECTRIC;
    public static DamageSource DMG_NUKE_EXPLOSION;
    public static DamageSource DMG_RADIATION;
    public static Potion POTION_RADIATION;
    public static Boolean ic2Available = null;

    public static boolean isIc2Available() {
        if (ic2Available != null) {
            return ic2Available.booleanValue();
        }
        boolean loaded = Loader.isModLoaded("IC2");
        if (Loader.instance().hasReachedState(LoaderState.CONSTRUCTING)) {
            ic2Available = Boolean.valueOf(loaded);
        }
        return loaded;
    }
}
