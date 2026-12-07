package ic2.neiIntegration.added;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import ic2.core.init.AddedContent;
import ic2.core.item.ItemFluidCell;
import java.util.Collections;
import java.util.List;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * NEI recipes for the coke kiln (queue point 22), mirroring
 * TileEntityCokeKilnAdded.findRecipe: coal -> coal coke + 500 mB
 * creosote, any logWood -> charcoal + 250 mB creosote. The creosote
 * is shown as a universal fluid cell (the kiln outputs it as fluid
 * through the hatch). Recipe coordinates are GUI texture coordinates
 * shifted by NEI's (-5, -11) recipe origin; the result sits on the
 * controller's real output slot frame.
 */
public class CokeKilnRecipeHandler extends TemplateRecipeHandler {

    private static final int INPUT_X = 39;
    private static final int RESULT_X = 75;
    private static final int BYPRODUCT_X = 111;
    private static final int ROW_Y = 24;

    private class CachedCokeRecipe extends CachedRecipe {
        private final PositionedStack ingredient;
        private final PositionedStack result;
        private final PositionedStack byproduct;

        CachedCokeRecipe(Object input, ItemStack output, int creosoteMb) {
            this.ingredient = new PositionedStack(input, INPUT_X, ROW_Y);
            this.result = new PositionedStack(output, RESULT_X, ROW_Y);
            this.byproduct = new PositionedStack(
                    ItemFluidCell.getUniversalFluidCell(
                            new FluidStack(AddedContent.creosote, creosoteMb)),
                    BYPRODUCT_X, ROW_Y);
        }

        @Override
        public PositionedStack getResult() {
            return this.result;
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return Collections.singletonList(this.ingredient);
        }

        @Override
        public List<PositionedStack> getOtherStacks() {
            return Collections.singletonList(this.byproduct);
        }
    }

    private void addCoalRecipe() {
        this.arecipes.add(new CachedCokeRecipe(
                new ItemStack(Items.coal, 1, 0),
                new ItemStack(AddedContent.coalCoke), 500));
    }

    private void addLogRecipe() {
        this.arecipes.add(new CachedCokeRecipe(
                OreDictionary.getOres("logWood"),
                new ItemStack(Items.coal, 1, 1), 250));
    }

    private static boolean isCreosoteCell(ItemStack stack) {
        if (stack == null) {
            return false;
        }
        FluidStack fluid = FluidContainerRegistry.getFluidForFilledItem(stack);
        return fluid != null && fluid.getFluid() == AddedContent.creosote;
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        if (result.getItem() == AddedContent.coalCoke) {
            addCoalRecipe();
        } else if (result.getItem() == Items.coal && result.getItemDamage() == 1) {
            addLogRecipe();
        } else if (isCreosoteCell(result)) {
            addCoalRecipe();
            addLogRecipe();
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        if (ingredient.getItem() == Items.coal && ingredient.getItemDamage() == 0) {
            addCoalRecipe();
        } else {
            for (int id : OreDictionary.getOreIDs(ingredient)) {
                if ("logWood".equals(OreDictionary.getOreName(id))) {
                    addLogRecipe();
                    break;
                }
            }
        }
    }

    @Override
    public String getGuiTexture() {
        return "ic2:textures/gui/container/coke_kiln.png";
    }

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("ic2.coke_kiln");
    }
}
