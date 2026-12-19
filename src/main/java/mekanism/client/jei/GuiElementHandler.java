package mekanism.client.jei;

import java.awt.Rectangle;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import mekanism.api.gas.GasStack;
import mekanism.client.gui.GuiMekanism;
import mekanism.common.config.MekanismConfig;
import mezz.jei.api.gui.IAdvancedGuiHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fluids.FluidStack;

public class GuiElementHandler implements IAdvancedGuiHandler<GuiMekanism> {
    private static Function<Object, Object> chemicalIngredient;

    public static void setChemicalIngredient(Function<Object, Object> mapper) {
        chemicalIngredient = mapper;
    }

    @Override
    public Class<GuiMekanism> getGuiContainerClass() {
        return GuiMekanism.class;
    }

    @Override
    public List<Rectangle> getGuiExtraAreas(GuiMekanism gui) {
        return gui.getGuiElements().stream().map(element -> element.getBounds(gui.guiLeft, gui.guiTop).toRectangle()).collect(Collectors.toList());
    }

    @Nullable
    @Override
    public Object getIngredientUnderMouse(GuiMekanism gui, int mouseX, int mouseY) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (!MekanismConfig.local().mekce.recipeGaugeLookups.val() || player == null || !player.inventory.getItemStack().isEmpty()) {
            return null;
        }
        Object ingredient = gui.getIngredientAt(mouseX - gui.guiLeft, mouseY - gui.guiTop);
        if (ingredient instanceof FluidStack) {
            FluidStack fluid = (FluidStack) ingredient;
            return fluid.amount > 0 && fluid.getFluid() != null ? fluid.copy() : null;
        }
        if (ingredient instanceof GasStack) {
            GasStack gas = (GasStack) ingredient;
            return gas.amount > 0 && gas.getGas() != null ? gas.copy() : null;
        }
        return ingredient == null || chemicalIngredient == null ? null : chemicalIngredient.apply(ingredient);
    }
}
