package mekanism.client.nei;

import codechicken.nei.guihook.GuiContainerManager;
import codechicken.nei.guihook.IContainerObjectHandler;
import codechicken.nei.recipe.GuiRecipe;
import java.awt.Point;
import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import org.apache.logging.log4j.LogManager;

/** GTNH NEI can represent a gauge as its native fluid item without drawing over the gauge. */
final class NEIFluidDisplay implements IContainerObjectHandler
{
    private static NEIFluidDisplay instance;
    private final Method visibleRecipes;
    private final Method createStack;

    private NEIFluidDisplay() throws ReflectiveOperationException
    {
        visibleRecipes = GuiRecipe.class.getMethod("getRecipeIndices");
        createStack = Class.forName("codechicken.nei.item.ItemFluidDisplay").getMethod("createStack", FluidStack.class);
    }

    static void register()
    {
        try {
            instance = new NEIFluidDisplay();
            GuiContainerManager.addObjectHandler(instance);
        } catch (ReflectiveOperationException ignored) {
            // Classic NEI uses the same gauge coordinates through the recipe handler itself.
        }
    }

    static boolean isAvailable()
    {
        return instance != null;
    }

    static ItemStack stackFor(FluidStack fluid) throws ReflectiveOperationException
    {
        return (ItemStack)instance.createStack.invoke(null, fluid.copy());
    }

    @Override
    public ItemStack getStackUnderMouse(GuiContainer gui, int x, int y)
    {
        if (instance == null || !(gui instanceof GuiRecipe))
        {
            return null;
        }
        GuiRecipe recipes = (GuiRecipe)gui;
        if (recipes.currenthandlers == null || recipes.recipetype < 0 || recipes.recipetype >= recipes.currenthandlers.size())
        {
            return null;
        }
        Object handler = recipes.currenthandlers.get(recipes.recipetype);
        if (!(handler instanceof BaseRecipeHandler))
        {
            return null;
        }
        try {
            Point mouse = new Point(x, y);
            for (Object index : (List<?>)visibleRecipes.invoke(recipes))
            {
                BaseRecipeHandler.GaugeHit hit = ((BaseRecipeHandler)handler).gaugeAt(recipes, (Integer)index, mouse);
                if (hit != null && hit.fluid != null)
                {
                    return stackFor(hit.fluid);
                }
            }
        } catch (ReflectiveOperationException ex) {
            instance = null;
            LogManager.getLogger("Mekanism").warn("Using classic NEI fluid tooltips", ex);
        }
        return null;
    }

    @Override
    public boolean objectUnderMouse(GuiContainer gui, int x, int y)
    {
        return false;
    }

    @Override
    public boolean shouldShowTooltip(GuiContainer gui)
    {
        return true;
    }

    @Override
    public void guiTick(GuiContainer gui) {}

    @Override
    public void refresh(GuiContainer gui) {}

    @Override
    public void load(GuiContainer gui) {}
}
