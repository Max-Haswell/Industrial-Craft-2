import ic2.api.recipe.IMachineRecipeManager;
import ic2.api.recipe.IRecipeInput;
import ic2.api.recipe.RecipeInputItemStack;
import ic2.api.recipe.RecipeOutput;
import ic2.api.recipe.Recipes;
import ic2.core.BasicMachineRecipeManager;
import net.minecraft.init.Items;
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
 * Compiled and run by scripts/test_recipe_api.sh against the built -dev
 * jar (MCP names) plus the ForgeGradle workspace jars. Any failure throws
 * and the script exits non-zero.
 */
public class RecipeMutabilityTest {

    public static void main(String[] args) {
        // What the macerator tile-entity class initializer does in game.
        Recipes.macerator = new BasicMachineRecipeManager();
        IMachineRecipeManager macerator = Recipes.macerator;

        IRecipeInput input = new RecipeInputItemStack(new ItemStack(Items.iron_ingot));
        macerator.addRecipe(input, null, new ItemStack(Items.gold_ingot));

        Map<IRecipeInput, RecipeOutput> recipes = macerator.getRecipes();
        if (!recipes.containsKey(input)) {
            throw new AssertionError("added recipe not visible via getRecipes()");
        }
        if (recipes.get(input).items.get(0).getItem() != Items.gold_ingot) {
            throw new AssertionError("unexpected initial output: " + recipes.get(input));
        }

        // The UniDict operation: replace the output of an existing key.
        RecipeOutput replacement = new RecipeOutput(null, new ItemStack(Items.diamond));
        recipes.put(input, replacement);

        RecipeOutput readBack = macerator.getRecipes().get(input);
        if (readBack != replacement) {
            throw new AssertionError("getRecipes().put did not stick: read back "
                    + readBack + ", expected the replacement instance");
        }
        RecipeOutput lookedUp = macerator.getOutputFor(new ItemStack(Items.iron_ingot), false);
        if (lookedUp == null || lookedUp.items.get(0).getItem() != Items.diamond) {
            throw new AssertionError("manager lookup does not see the replaced output: " + lookedUp);
        }

        System.out.println("RECIPE MUTABILITY TEST OK: getRecipes().put writes through");
    }
}
