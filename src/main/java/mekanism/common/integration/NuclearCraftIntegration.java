package mekanism.common.integration;

import mekanism.common.recipe.RecipeHandler;
import mekanism.common.recipe.RecipeHandler.Recipe;
import mekanism.common.recipe.inputs.FluidInput;
import mekanism.common.recipe.machines.SeparatorRecipe;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

public final class NuclearCraftIntegration {
    private NuclearCraftIntegration() {}

    /** Overhauled uses heavy_water. Mirror the installed recipe, including pack changes. */
    public static void register() {
        Fluid alternate = FluidRegistry.getFluid("heavy_water");
        Fluid original = FluidRegistry.getFluid("heavywater");
        if (alternate == null || original == null || Recipe.ELECTROLYTIC_SEPARATOR.containsRecipe(alternate)) {
            return;
        }
        SeparatorRecipe recipe = RecipeHandler.getElectrolyticSeparatorRecipe(new FluidInput(new FluidStack(original, 1)));
        if (recipe != null) {
            RecipeHandler.addElectrolyticSeparatorRecipe(new FluidStack(alternate, recipe.recipeInput.ingredient.amount),
                  recipe.energyUsage, recipe.recipeOutput.leftGas.copy(), recipe.recipeOutput.rightGas.copy());
        }
    }
}
