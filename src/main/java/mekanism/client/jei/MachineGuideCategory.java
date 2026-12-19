package mekanism.client.jei;

import mekanism.api.gas.GasStack;
import mekanism.client.jei.gas.GasStackRenderer;
import mekanism.common.util.LangUtils;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiIngredientGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.IRecipeCategory;

public final class MachineGuideCategory implements IRecipeCategory<MachineGuide> {
    public static final String UID = "mekanism.machine_uses";
    private final IDrawable background;

    public MachineGuideCategory(IGuiHelper helper) {
        background = helper.createBlankDrawable(164, 68);
    }

    @Override
    public String getUid() {
        return UID;
    }

    @Override
    public String getTitle() {
        return LangUtils.localize("guide.mekanism.title");
    }

    @Override
    public String getModName() {
        return "Mekanism";
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public void setRecipe(IRecipeLayout layout, MachineGuide guide, IIngredients ingredients) {
        layout.getItemStacks().init(0, true, 4, 2);
        if (guide.part != null) {
            layout.getItemStacks().init(1, true, 27, 2);
        }
        layout.getItemStacks().set(ingredients);
        if (guide.fluid != null) {
            layout.getFluidStacks().init(0, true, 53, 3, 16, 16, guide.fluid.amount, false, null);
        }
        if (guide.output != null) {
            layout.getFluidStacks().init(1, false, 125, 3, 16, 16, guide.output.amount, false, null);
        }
        layout.getFluidStacks().set(ingredients);
        IGuiIngredientGroup<GasStack> gases = layout.getIngredientsGroup(MekanismJEI.TYPE_GAS);
        addGas(gases, 0, true, 53, guide.gas);
        addGas(gases, 1, true, 76, guide.secondGas);
        addGas(gases, 2, false, 125, guide.gasOutput);
    }

    private void addGas(IGuiIngredientGroup<GasStack> gases, int slot, boolean input, int x, GasStack stack) {
        if (stack != null) {
            gases.init(slot, input, new GasStackRenderer(stack.amount, false, 16, 16, null), x, 3, 16, 16, 0, 0);
            gases.set(slot, stack);
        }
    }
}
