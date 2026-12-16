package ic2.core.init;

import ic2.api.recipe.IMachineRecipeManager;
import ic2.api.recipe.IMachineRecipeManagerExt;
import ic2.api.recipe.IRecipeInput;
import ic2.core.IC2;
import ic2.core.util.LogCategory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Register ported default recipes without replacing recipes installed earlier. */
public final class AddedMachineRecipes {
    private AddedMachineRecipes() {
    }

    public static boolean add(IMachineRecipeManager manager, IRecipeInput input,
                              NBTTagCompound metadata, ItemStack... outputs) {
        if (manager instanceof IMachineRecipeManagerExt) {
            boolean added = ((IMachineRecipeManagerExt) manager).addRecipe(input, metadata, false, outputs);
            if (!added) warnConflict(input);
            return added;
        }
        // Some addons replace the manager with an implementation of the older
        // API. Check its exposed inputs before using its non-overwrite method.
        for (ItemStack candidate : input.getInputs()) {
            for (IRecipeInput existing : manager.getRecipes().keySet()) {
                if (existing.matches(candidate)) {
                    warnConflict(input);
                    return false;
                }
            }
        }
        manager.addRecipe(input, metadata, outputs);
        return true;
    }

    private static void warnConflict(IRecipeInput input) {
        IC2.log.warn(LogCategory.Recipe, "Skipping added machine recipe; an input is already registered: " + input.getInputs());
    }
}
