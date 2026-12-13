package mekanism.common.integration.crafttweaker.handlers;

import crafttweaker.annotations.ZenRegister;
import crafttweaker.api.liquid.ILiquidStack;
import mekanism.common.integration.crafttweaker.helpers.IngredientHelper;
import mekanism.common.recipe.RotaryRecipes;
import net.minecraftforge.fluids.FluidStack;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

@ZenClass("mods.mekanism.rotarycondensentrator")
@ZenRegister
public final class RotaryCondensentrator {
    @ZenMethod
    public static void addFluid(ILiquidStack liquid) {
        if (IngredientHelper.checkNotNull("Rotary Condensentrator", liquid)) {
            FluidStack stack = IngredientHelper.toFluid(liquid);
            if (stack != null && stack.tag == null) {
                RotaryRecipes.addFluid(stack.getFluid().getName());
            }
        }
    }
}
