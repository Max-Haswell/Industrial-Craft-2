import ic2.api.recipe.IMachineRecipeManager;
import ic2.api.recipe.IRecipeInput;
import ic2.api.recipe.RecipeInputItemStack;
import ic2.api.recipe.RecipeOutput;
import ic2.api.recipe.Recipes;
import ic2.core.BasicMachineRecipeManager;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.Map;

/**
 * UniDict contract test (IC2-FORK-TASK-2 item P3): UniDict replaces machine
 * outputs through {@code Recipes.<manager>.getRecipes().put(key, newValue)}.
 * In 2.9.38 UniDict dropped Entry#setValue because getRecipes() returns a
 * live wrapper; if put ever stops writing through to the backing recipe
 * map, UniDict silently stops unifying machine outputs.
 *
 * This harness reproduces exactly what the game does at runtime: during
 * tile-entity registration Recipes.macerator is assigned a
 * BasicMachineRecipeManager, recipes are added, and addons put() replaced
 * outputs. It then asserts the replacement is visible via a fresh
 * getRecipes() call and through the manager's own lookup.
 *
 * Outside the FML lifecycle the item registry delegates may not be wired,
 * so the probe below picks the first item construction that yields a
 * usable stack (and fails loudly if none does). The recipe-manager logic
 * under test does not care which items are used.
 *
 * Compiled and run by scripts/test_recipe_api.sh against the built -dev
 * jar (MCP names) plus the ForgeGradle workspace jars.
 */
public class RecipeMutabilityTest {

    private static Item usableItem(String label, Item item) {
        boolean ok = false;
        try {
            ok = item != null && new ItemStack(item).getItem() != null;
        } catch (Throwable t) {
            System.out.println("probe " + label + ": threw " + t);
        }
        System.out.println("probe " + label + ": item=" + item + " usable=" + ok);
        return ok ? item : null;
    }

    public static void main(String[] args) {
        Item inItem = usableItem("Items.iron_ingot", Items.iron_ingot);
        if (inItem == null) {
            inItem = usableItem("registry iron_ingot",
                    (Item) Item.itemRegistry.getObject("iron_ingot"));
        }
        if (inItem == null) {
            inItem = usableItem("fresh Item", new Item());
        }
        Item outItem = usableItem("Items.gold_ingot", Items.gold_ingot);
        if (outItem == null || outItem == inItem) {
            outItem = usableItem("fresh Item (out)", new Item());
        }
        Item replItem = usableItem("Items.diamond", Items.diamond);
        if (replItem == null || replItem == inItem || replItem == outItem) {
            replItem = usableItem("fresh Item (replacement)", new Item());
        }
        if (inItem == null || outItem == null || replItem == null) {
            throw new AssertionError("no usable items outside the FML lifecycle; "
                    + "cannot exercise the recipe manager");
        }

        // What the macerator tile-entity class initializer does in game.
        Recipes.macerator = new BasicMachineRecipeManager();
        IMachineRecipeManager macerator = Recipes.macerator;

        IRecipeInput input = new RecipeInputItemStack(new ItemStack(inItem));
        macerator.addRecipe(input, null, new ItemStack(outItem));

        Map<IRecipeInput, RecipeOutput> recipes = macerator.getRecipes();
        if (!recipes.containsKey(input)) {
            throw new AssertionError("added recipe not visible via getRecipes()");
        }
        if (recipes.get(input).items.get(0).getItem() != outItem) {
            throw new AssertionError("unexpected initial output: " + recipes.get(input));
        }

        // The UniDict operation: replace the output of an existing key.
        RecipeOutput replacement = new RecipeOutput(null, new ItemStack(replItem));
        recipes.put(input, replacement);

        RecipeOutput readBack = macerator.getRecipes().get(input);
        if (readBack != replacement) {
            throw new AssertionError("getRecipes().put did not stick: read back "
                    + readBack + ", expected the replacement instance");
        }
        RecipeOutput lookedUp = macerator.getOutputFor(new ItemStack(inItem), false);
        if (lookedUp == null || lookedUp.items.get(0).getItem() != replItem) {
            throw new AssertionError("manager lookup does not see the replaced output: " + lookedUp);
        }

        System.out.println("RECIPE MUTABILITY TEST OK: getRecipes().put writes through");
    }
}
