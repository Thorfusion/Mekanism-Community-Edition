package mekanism.client.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIClientConfig;
import codechicken.nei.NEIClientUtils;
import codechicken.nei.guihook.IContainerInputHandler;
import codechicken.nei.recipe.GuiRecipe;
import java.awt.Point;
import java.util.function.BiPredicate;
import mekanism.api.MekanismConfig.mekce_client;
import mekanism.api.gas.GasStack;
import mekanism.client.gui.GuiMekanism;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraftforge.fluids.FluidStack;

/** Live machine gauges use the same lookups as the corresponding recipe gauges. */
public final class NEIGaugeHandler implements IContainerInputHandler
{
    private static BiPredicate<Object, Boolean> chemicalLookup;

    public static void setChemicalLookup(BiPredicate<Object, Boolean> lookup)
    {
        chemicalLookup = lookup;
    }

    static Object ingredientAt(GuiContainer gui, int x, int y)
    {
        if (!mekce_client.recipeGaugeLookups || !(gui instanceof GuiMekanism) || Minecraft.getMinecraft().thePlayer == null
              || Minecraft.getMinecraft().thePlayer.inventory.getItemStack() != null)
        {
            return null;
        }
        GuiMekanism machine = (GuiMekanism)gui;
        return machine.getIngredientAt(x - machine.getXPos(), y - machine.getYPos());
    }

    private boolean lookup(Object ingredient, boolean usage)
    {
        if (ingredient instanceof FluidStack)
        {
            return BaseRecipeHandler.doFluidLookup((FluidStack)ingredient, usage);
        }
        if (ingredient instanceof GasStack)
        {
            return BaseRecipeHandler.doGasLookup((GasStack)ingredient, usage);
        }
        return ingredient != null && chemicalLookup != null && chemicalLookup.test(ingredient, usage);
    }

    @Override
    public boolean lastKeyTyped(GuiContainer gui, char keyChar, int keyCode)
    {
        if (keyCode == 0 || !(gui instanceof GuiMekanism || gui instanceof GuiRecipe))
        {
            return false;
        }
        boolean usage = keyCode == NEIClientConfig.getKeyBinding("gui.usage");
        if (!usage && keyCode != NEIClientConfig.getKeyBinding("gui.recipe"))
        {
            return false;
        }
        if (gui instanceof GuiRecipe)
        {
            return NEIFluidDisplay.recipeKeyTyped((GuiRecipe)gui, keyChar, keyCode);
        }
        Point mouse = GuiDraw.getMousePosition();
        return lookup(ingredientAt(gui, mouse.x, mouse.y), usage || NEIClientUtils.shiftKey());
    }

    @Override
    public boolean mouseClicked(GuiContainer gui, int x, int y, int button)
    {
        return (button == 0 || button == 1) && lookup(ingredientAt(gui, x, y), button == 1);
    }

    @Override public boolean keyTyped(GuiContainer gui, char c, int key) { return false; }
    @Override public void onKeyTyped(GuiContainer gui, char c, int key) {}
    @Override public void onMouseClicked(GuiContainer gui, int x, int y, int button) {}
    @Override public void onMouseUp(GuiContainer gui, int x, int y, int button) {}
    @Override public void onMouseDragged(GuiContainer gui, int x, int y, int button, long time) {}
    @Override public boolean mouseScrolled(GuiContainer gui, int x, int y, int scroll) { return false; }
    @Override public void onMouseScrolled(GuiContainer gui, int x, int y, int scroll) {}
}
