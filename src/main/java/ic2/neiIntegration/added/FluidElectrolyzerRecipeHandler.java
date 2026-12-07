package ic2.neiIntegration.added;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import ic2.core.init.AddedContent;
import ic2.core.item.ItemFluidCell;
import java.util.Collections;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/**
 * NEI recipe for the fluid electrolyzer (queue point 12), mirroring
 * TileEntityFluidElectrolyzer: water is split into hydrogen and
 * oxygen (40 mB -> 26 mB + 13 mB per operation). Shown scaled by 25
 * operations - one full universal fluid cell of water in, 650 mB
 * hydrogen and 325 mB oxygen out - with the cells sitting on the
 * GUI's tank positions (recipe coordinates are texture coordinates
 * shifted by NEI's (-5, -11) origin). The machine itself works on
 * tank fluids; the cells are the container representation of them.
 */
public class FluidElectrolyzerRecipeHandler extends TemplateRecipeHandler {

    private class CachedElectrolyzerRecipe extends CachedRecipe {
        private final PositionedStack ingredient;
        private final PositionedStack result;
        private final PositionedStack oxygen;

        CachedElectrolyzerRecipe() {
            this.ingredient = new PositionedStack(
                    ItemFluidCell.getUniversalFluidCell(
                            new FluidStack(FluidRegistry.WATER, 1000)), 27, 1);
            this.result = new PositionedStack(
                    ItemFluidCell.getUniversalFluidCell(
                            new FluidStack(AddedContent.hydrogen, 650)), 97, 1);
            this.oxygen = new PositionedStack(
                    ItemFluidCell.getUniversalFluidCell(
                            new FluidStack(AddedContent.oxygen, 325)), 119, 1);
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
            return Collections.singletonList(this.oxygen);
        }
    }

    private static Fluid fluidOf(ItemStack stack) {
        if (stack == null) {
            return null;
        }
        FluidStack fluid = FluidContainerRegistry.getFluidForFilledItem(stack);
        return fluid != null ? fluid.getFluid() : null;
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        Fluid fluid = fluidOf(result);
        if (fluid == AddedContent.hydrogen || fluid == AddedContent.oxygen) {
            this.arecipes.add(new CachedElectrolyzerRecipe());
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        if (fluidOf(ingredient) == FluidRegistry.WATER) {
            this.arecipes.add(new CachedElectrolyzerRecipe());
        }
    }

    @Override
    public String getGuiTexture() {
        return "ic2:textures/gui/GUIFluidElectrolyzer.png";
    }

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("ic2.Electrolyzer.gui.name");
    }
}
