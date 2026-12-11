package mekanism.common.content.assemblicator;

import java.util.ArrayList;
import java.util.List;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.RecipeUtils;
import mekanism.common.util.StackUtils;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;

public class RecipeFormula {

    public NonNullList<ItemStack> input = NonNullList.withSize(9, ItemStack.EMPTY);
    public IRecipe recipe;
    private InventoryCrafting dummy = MekanismUtils.getDummyCraftingInv();

    public RecipeFormula(World world, NonNullList<ItemStack> inv) {
        this(world, inv, 0);
    }

    public RecipeFormula(World world, NonNullList<ItemStack> inv, int start) {
        for (int i = 0; i < 9; i++) {
            input.set(i, StackUtils.size(inv.get(start + i), 1));
        }
        resetToRecipe();
        recipe = RecipeUtils.getRecipeFromGrid(dummy, world);
    }

    private void resetToRecipe() {
        for (int i = 0; i < 9; i++) {
            dummy.setInventorySlotContents(i, input.get(i));
        }
    }

    public boolean matches(World world, NonNullList<ItemStack> newInput, int start) {
        for (int i = 0; i < 9; i++) {
            dummy.setInventorySlotContents(i, newInput.get(start + i));
        }
        return recipe.matches(dummy, world);
    }

    public boolean isIngredientInPos(World world, ItemStack stack, int i) {
        resetToRecipe();
        dummy.setInventorySlotContents(i, stack);
        return recipe.matches(dummy, world);
    }

    public boolean isIngredient(World world, ItemStack stack) {
        return getIngredientPositions(world, stack) != 0;
    }

    public int getIngredientPositions(World world, ItemStack stack) {
        int positions = 0;
        resetToRecipe();
        for (int i = 0; i < input.size(); i++) {
            if (input.get(i).isEmpty()) {
                continue;
            }
            dummy.setInventorySlotContents(i, stack);
            if (recipe.matches(dummy, world)) {
                positions |= 1 << i;
            }
            dummy.setInventorySlotContents(i, input.get(i));
        }
        return positions;
    }

    public List<Integer> getIngredientIndices(World world, ItemStack stack) {
        List<Integer> indices = new ArrayList<>();
        int positions = getIngredientPositions(world, stack);
        for (int i = 0; i < input.size(); i++) {
            if ((positions & (1 << i)) != 0) {
                indices.add(i);
            }
        }
        return indices;
    }

    public boolean isValidFormula(World world) {
        return getRecipe(world) != null;
    }

    public IRecipe getRecipe(World world) {
        return recipe;
    }

    public boolean isFormulaEqual(World world, RecipeFormula formula) {
        return formula.getRecipe(world) == getRecipe(world);
    }
}