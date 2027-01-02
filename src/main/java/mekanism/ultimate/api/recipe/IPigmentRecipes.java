package mekanism.ultimate.api.recipe;

import javax.annotation.Nullable;
import mekanism.ultimate.api.chemical.IChemicalStackCE;
import mekanism.ultimate.api.recipe.ingredient.ChemicalIngredientCE;
import mekanism.ultimate.api.recipe.ingredient.ItemIngredientCE;
import mekanism.ultimate.api.recipe.input.ChemicalChemicalInputCE;
import mekanism.ultimate.api.recipe.type.IItemChemicalInputRecipeCE;
import mekanism.ultimate.api.recipe.type.IItemInputRecipeCE;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * Add recipes during post-init using registered pigments and unique IDs.
 * Lookups match ingredient types. Check amounts before consuming inputs.
 */
public interface IPigmentRecipes {
    interface Extraction extends IItemInputRecipeCE {
        IChemicalStackCE getOutput();
    }

    interface Mixing extends IRecipeCE<ChemicalChemicalInputCE> {
        ChemicalIngredientCE getLeftInput();
        ChemicalIngredientCE getRightInput();
        IChemicalStackCE getOutput();

        /** Checks both kinds and amounts in the declared order. Swap arguments for reversed tanks. */
        default boolean hasRequiredAmounts(IChemicalStackCE left, IChemicalStackCE right) {
            return getLeftInput().hasRequiredAmount(left) && getRightInput().hasRequiredAmount(right);
        }
    }

    interface Painting extends IItemChemicalInputRecipeCE {
        ItemStack getOutput();
        int getDuration();
    }

    void addExtraction(ResourceLocation id, ItemIngredientCE input, IChemicalStackCE output);
    void addMixing(ResourceLocation id, ChemicalIngredientCE left, ChemicalIngredientCE right, IChemicalStackCE output);
    void addPainting(ResourceLocation id, ItemIngredientCE item, ChemicalIngredientCE pigment, ItemStack output, int ticks);

    @Nullable
    Extraction getExtraction(ItemStack input);

    @Nullable
    Mixing getMixing(IChemicalStackCE left, IChemicalStackCE right);

    @Nullable
    Painting getPainting(ItemStack item, IChemicalStackCE pigment);
}
