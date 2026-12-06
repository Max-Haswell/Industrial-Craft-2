package ic2.api.recipe;

/**
 * Recipe manager registry. Behaviour-identical field set to the 2.2.828
 * class (this source replaces the upstream overlay class in the release
 * jars), plus the {@link #blockCutter} compatibility alias requested by
 * UniDict (IC2-FORK-TASK-2 item P4).
 *
 * <p>The field names are API: the historical misspelling
 * {@code blastfurance} (and lowercase {@code blockcutter}) must not be
 * renamed. The managers behind these fields are
 * {@code ic2.core.BasicMachineRecipeManager} instances assigned during
 * mod init; their {@code getRecipes()} map stays mutable through
 * {@code put} (UniDict relies on that, CI-tested).</p>
 */
public class Recipes {

    public static IMachineRecipeManager macerator;
    public static IMachineRecipeManager extractor;
    public static IMachineRecipeManager compressor;
    public static IMachineRecipeManager centrifuge;
    public static IMachineRecipeManager blockcutter;
    public static IMachineRecipeManager blastfurance;
    public static IMachineRecipeManager recycler;
    public static IMachineRecipeManager metalformerExtruding;
    public static IMachineRecipeManager metalformerCutting;
    public static IMachineRecipeManager metalformerRolling;
    public static IMachineRecipeManager oreWashing;
    public static ICannerBottleRecipeManager cannerBottle;
    public static ICannerEnrichRecipeManager cannerEnrich;
    public static IMachineRecipeManager matterAmplifier;
    public static IScrapboxManager scrapboxDrops;
    public static IListRecipeManager recyclerBlacklist;
    public static IListRecipeManager recyclerWhitelist;
    public static ICraftingRecipeManager advRecipes;
    public static ISemiFluidFuelManager semiFluidGenerator;
    public static IFluidHeatManager FluidHeatGenerator;
    public static ILiquidHeatExchangerManager liquidCooldownManager;
    public static ILiquidHeatExchangerManager liquidHeatupManager;

    /**
     * Compatibility alias for pre-2.2.8xx addons that look up the metal
     * former cutting manager under this name. Assigned in
     * {@code ic2.core.IC2#init} to the same object as
     * {@link #metalformerCutting}; do not assign anything else to it.
     *
     * @deprecated use {@link #metalformerCutting}
     */
    @Deprecated
    public static IMachineRecipeManager blockCutter;
}
