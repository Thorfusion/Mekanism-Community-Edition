package mekanism.client.nei;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.guihook.GuiContainerManager;
import codechicken.nei.guihook.IContainerObjectHandler;
import codechicken.nei.recipe.GuiRecipe;
import java.awt.Point;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import mekanism.client.gui.GuiMekanism;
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

    static boolean isDisplayItem(ItemStack stack)
    {
        return instance != null && instance.createStack.getDeclaringClass().isInstance(stack.getItem());
    }

    static ItemStack stackFor(FluidStack fluid) throws ReflectiveOperationException
    {
        return (ItemStack)instance.createStack.invoke(null, fluid.copy());
    }

    static ItemStack displayStack(FluidStack fluid)
    {
        // The native display item only retains the fluid ID and amount.
        if (instance == null || fluid.amount <= 0 || fluid.getFluid() == null || fluid.tag != null && !fluid.tag.hasNoTags())
        {
            return null;
        }
        try {
            return stackFor(fluid);
        } catch (ReflectiveOperationException ex) {
            disable(ex);
            return null;
        }
    }

    private static void disable(Exception ex)
    {
        instance = null;
        LogManager.getLogger("Mekanism").warn("Using classic NEI fluid tooltips", ex);
    }

    @Override
    public ItemStack getStackUnderMouse(GuiContainer gui, int x, int y)
    {
        if (gui instanceof GuiMekanism)
        {
            Object stack = NEIGaugeHandler.ingredientAt(gui, x, y);
            return stack instanceof FluidStack ? displayStack((FluidStack)stack) : null;
        }
        if (!(gui instanceof GuiRecipe))
        {
            return null;
        }
        GuiRecipe recipes = (GuiRecipe)gui;
        BaseRecipeHandler handler = activeHandler(recipes);
        if (handler == null)
        {
            return null;
        }
        Point mouse = new Point(x, y);
        for (Object index : indices(recipes))
        {
            BaseRecipeHandler.GaugeHit hit = handler.gaugeAt(recipes, (Integer)index, mouse);
            if (hit != null && hit.fluid != null)
            {
                return displayStack(hit.fluid);
            }
        }
        return null;
    }

    // GTNH NEI routes recipe keys through container input handlers instead of IRecipeHandler.keyTyped.
    static boolean recipeKeyTyped(GuiRecipe recipes, char keyChar, int keyCode)
    {
        BaseRecipeHandler handler = activeHandler(recipes);
        if (handler == null)
        {
            return false;
        }
        for (Object index : indices(recipes))
        {
            if (handler.keyTyped(recipes, keyChar, keyCode, (Integer)index))
            {
                return true;
            }
        }
        return false;
    }

    private static BaseRecipeHandler activeHandler(GuiRecipe recipes)
    {
        if (instance == null || recipes.currenthandlers == null || recipes.recipetype < 0
              || recipes.recipetype >= recipes.currenthandlers.size())
        {
            return null;
        }
        Object handler = recipes.currenthandlers.get(recipes.recipetype);
        return handler instanceof BaseRecipeHandler ? (BaseRecipeHandler)handler : null;
    }

    private static List<?> indices(GuiRecipe recipes)
    {
        try {
            return (List<?>)instance.visibleRecipes.invoke(recipes);
        } catch (ReflectiveOperationException ex) {
            disable(ex);
            return Collections.emptyList();
        }
    }

    @Override
    public boolean objectUnderMouse(GuiContainer gui, int x, int y)
    {
        return false;
    }

    @Override
    public boolean shouldShowTooltip(GuiContainer gui)
    {
        // Live gauges already draw their own tooltip, including any machine-specific details.
        if (gui instanceof GuiMekanism)
        {
            Point mouse = GuiDraw.getMousePosition();
            return !(NEIGaugeHandler.ingredientAt(gui, mouse.x, mouse.y) instanceof FluidStack);
        }
        return true;
    }

    @Override
    public void guiTick(GuiContainer gui) {}

    @Override
    public void refresh(GuiContainer gui) {}

    @Override
    public void load(GuiContainer gui) {}
}
