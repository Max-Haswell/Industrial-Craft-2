package ic2.api.recipe;

/**
 * Recipe API flavour marker (added for UniDict per IC2-FORK-TASK).
 *
 * This fork keeps the legacy 1.7.10 recipe API:
 * <ul>
 * <li>{@code ic2.api.recipe.Recipes} keeps its public static manager
 * fields ({@code macerator}, {@code compressor}, {@code extractor},
 * {@code centrifuge}, {@code oreWashing}, {@code blockCutter},
 * {@code metalformerRolling}, {@code metalformerExtruding} and
 * {@code blastfurance} - the historical misspelling is part of the
 * API and will not be renamed).</li>
 * <li>Recipe managers keep {@code Map<IRecipeInput, RecipeOutput>
 * getRecipes()}; no {@code getRecipeMap()} with 1.12.2 types is
 * introduced.</li>
 * <li>{@code ic2.core.AdvRecipe} / {@code ic2.core.AdvShapelessRecipe}
 * stay in place with their public {@code input} fields.</li>
 * </ul>
 * If this ever changes, {@link #API_FLAVOUR} will change with it and
 * the UniDict maintainers will be notified in the fork task.
 */
public final class RecipeApiVersion {

    /** API layout flavour of this build: the legacy 1.7.10 API. */
    public static final String API_FLAVOUR = "legacy";

    private RecipeApiVersion() {
    }
}
