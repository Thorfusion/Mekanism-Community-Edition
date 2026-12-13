package mekanism.client.nei;

import codechicken.nei.NEIClientConfig;
import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.GuiRecipe;
import codechicken.nei.recipe.GuiUsageRecipe;
import codechicken.nei.recipe.TemplateRecipeHandler;
import cpw.mods.fml.relauncher.ReflectionHelper;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.IGasItem;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.render.MekanismRenderer;
import mekanism.common.ObfuscatedNames;
import mekanism.common.util.LangUtils;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import java.awt.Point;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static codechicken.lib.gui.GuiDraw.*;

public abstract class BaseRecipeHandler extends TemplateRecipeHandler implements IGuiWrapper
{
	public static final String FLUID_LOOKUP_ID = "mekanism.fluid";

	public BaseRecipeHandler()
	{
		addGuiElements();
	}

	public Set<GuiElement> guiElements = new HashSet<GuiElement>();

	public abstract void addGuiElements();

	// Classic NEI declares GuiRecipe without type parameters; GTNH NEI uses GuiRecipe<?>.
	@Override
	@SuppressWarnings({"rawtypes", "unchecked"})
	public List<String> handleTooltip(GuiRecipe gui, List tooltip, int recipe)
	{
		addRecipeTooltips(gui, tooltip, recipe);
		return super.handleTooltip(gui, tooltip, recipe);
	}

	/** Coordinates relative to one recipe, including its actual NEI scroll position. */
	protected static final class GaugeHit
	{
		private final int x, y;
		FluidStack fluid;
		GasStack gas;

		GaugeHit(int x, int y)
		{
			this.x = x;
			this.y = y;
		}

		private boolean inside(int left, int top, int width, int height)
		{
			return x >= left && x < left + width && y >= top && y < top + height;
		}

		public void fluid(int left, int top, int height, FluidStack stack)
		{
			if(inside(left, top, 16, height) && stack != null && stack.getFluid() != null && stack.amount > 0)
			{
				fluid = stack;
			}
		}

		public void gas(int left, int top, int height, GasStack stack)
		{
			gas(left, top, 16, height, stack);
		}

		public void gas(int left, int top, int width, int height, GasStack stack)
		{
			if(inside(left, top, width, height) && stack != null && stack.getGas() != null && stack.amount > 0)
			{
				gas = stack;
			}
		}
	}

	protected void findGauge(int recipe, GaugeHit hit) {}

	private static final Field GUI_LEFT = ReflectionHelper.findField(GuiContainer.class, ObfuscatedNames.GuiContainer_guiLeft);
	private static final Field GUI_TOP = ReflectionHelper.findField(GuiContainer.class, ObfuscatedNames.GuiContainer_guiTop);

	final GaugeHit gaugeAt(GuiRecipe gui, int recipe, Point mouse)
	{
		if(recipe < 0 || recipe >= arecipes.size())
		{
			return null;
		}
		Point origin = gui.getRecipePosition(recipe);
		if(origin == null)
		{
			return null;
		}
		try {
			return gaugeAt(recipe, mouse, GUI_LEFT.getInt(gui), GUI_TOP.getInt(gui), origin);
		} catch(IllegalAccessException ex) {
			return null;
		}
	}

	final GaugeHit gaugeAt(int recipe, Point mouse, int left, int top, Point origin)
	{
		GaugeHit hit = new GaugeHit(mouse.x - left - origin.x, mouse.y - top - origin.y);
		findGauge(recipe, hit);
		return hit.gas == null && hit.fluid == null ? null : hit;
	}

	protected void addRecipeTooltips(GuiRecipe gui, List<String> tooltip, int recipe)
	{
		GaugeHit hit = gaugeAt(gui, recipe, getMousePosition());
		if(hit != null)
		{
			if(hit.gas != null)
			{
				tooltip.add(LangUtils.localizeGasStack(hit.gas) + " (" + hit.gas.amount + " mB)");
			}
			else if(!NEIFluidDisplay.isAvailable() || tooltip.isEmpty())
			{
				tooltip.add(LangUtils.localizeFluidStack(hit.fluid) + " (" + hit.fluid.amount + " mB)");
			}
		}
	}

	private boolean lookup(GuiRecipe gui, int recipe, boolean usage)
	{
		GaugeHit hit = gaugeAt(gui, recipe, getMousePosition());
		return hit != null && (hit.gas != null ? doGasLookup(hit.gas.copy(), usage) : doFluidLookup(hit.fluid, usage));
	}

	@Override
	public boolean keyTyped(GuiRecipe gui, char keyChar, int keyCode, int recipe)
	{
		if(keyCode == NEIClientConfig.getKeyBinding("gui.recipe") && lookup(gui, recipe, false)
			|| keyCode == NEIClientConfig.getKeyBinding("gui.usage") && lookup(gui, recipe, true))
		{
			return true;
		}
		return super.keyTyped(gui, keyChar, keyCode, recipe);
	}

	@Override
	public boolean mouseClicked(GuiRecipe gui, int button, int recipe)
	{
		return (button == 0 || button == 1) && lookup(gui, recipe, button == 1)
				|| super.mouseClicked(gui, button, recipe);
	}

	@Override
	public void loadCraftingRecipes(String id, Object... results)
	{
		super.loadCraftingRecipes(id, results);
		if("item".equals(id) && results.length == 1 && results[0] instanceof ItemStack)
		{
			loadContents((ItemStack)results[0], false);
		}
	}

	@Override
	public void loadUsageRecipes(String id, Object... ingredients)
	{
		super.loadUsageRecipes(id, ingredients);
		if("item".equals(id) && ingredients.length == 1 && ingredients[0] instanceof ItemStack)
		{
			loadContents((ItemStack)ingredients[0], true);
		}
	}

	private void loadContents(ItemStack stack, boolean usage)
	{
		if(stack.getItem() instanceof IGasItem)
		{
			GasStack gas = ((IGasItem)stack.getItem()).getGas(stack);
			if(gas != null && gas.getGas() != null && gas.amount > 0)
			{
				if(usage)
				{
					loadUsageRecipes("gas", gas);
				}
				else {
					loadCraftingRecipes("gas", gas);
				}
				return;
			}
		}
		FluidStack fluid = stack.getItem() instanceof IFluidContainerItem
				? ((IFluidContainerItem)stack.getItem()).getFluid(stack) : FluidContainerRegistry.getFluidForFilledItem(stack);
		if(fluid != null && fluid.getFluid() != null && fluid.amount > 0)
		{
			if(usage)
			{
				loadUsageRecipes(FLUID_LOOKUP_ID, fluid);
			}
			else {
				loadCraftingRecipes(FLUID_LOOKUP_ID, fluid);
			}
		}
	}

	public static boolean isFluidLookup(String id)
	{
		return "fluid".equals(id) || FLUID_LOOKUP_ID.equals(id);
	}

	public void displayGauge(int length, int xPos, int yPos, int overlayX, int overlayY, int scale, FluidStack fluid, GasStack gas)
	{
		if(fluid == null && gas == null)
		{
			return;
		}

		int start = 0;

		while(true)
		{
			int renderRemaining = 0;

			if(scale > 16)
			{
				renderRemaining = 16;
				scale -= 16;
			}
			else {
				renderRemaining = scale;
				scale = 0;
			}

			changeTexture(MekanismRenderer.getBlocksTexture());

			if(fluid != null)
			{
				gui.drawTexturedModelRectFromIcon(xPos, yPos + length - renderRemaining - start, fluid.getFluid().getIcon(), 16, 16 - (16 - renderRemaining));
			}
			else if(gas != null)
			{
				gui.drawTexturedModelRectFromIcon(xPos, yPos + length - renderRemaining - start, gas.getGas().getIcon(), 16, 16 - (16 - renderRemaining));
			}

			start+=16;

			if(renderRemaining == 0 || scale == 0)
			{
				break;
			}
		}

		changeTexture(getGuiTexture());
		drawTexturedModalRect(xPos, yPos, overlayX, overlayY, 16, length+1);
	}

	/*
	 * true = usage, false = recipe
	 */
	public boolean doGasLookup(GasStack stack, boolean type)
	{
		if(stack != null && stack.amount > 0)
		{
			if(type)
			{
				if(!GuiUsageRecipe.openRecipeGui("gas", new Object[] {stack}))
				{
					return false;
				}
			}
			else {
				if(!GuiCraftingRecipe.openRecipeGui("gas", new Object[] {stack}))
				{
					return false;
				}
			}

			return true;
		}

		return false;
	}

	public void displayGauge(int xPos, int yPos, int sizeX, int sizeY, GasStack gas)
	{
		if(gas == null)
		{
			return;
		}

		changeTexture(MekanismRenderer.getBlocksTexture());
		gui.drawTexturedModelRectFromIcon(xPos, yPos, gas.getGas().getIcon(), sizeX, sizeY);
	}
	
	public String stripTexture()
	{
		return getGuiTexture().replace("mekanism:gui/", "");
	}

	/*
	 * true = usage, false = recipe
	 */
	public boolean doFluidLookup(FluidStack stack, boolean type)
	{
		if(stack != null && stack.amount > 0 && stack.getFluid() != null)
		{
			FluidStack copy = stack.copy();

			try
			{
				if(type)
				{
					if(!GuiUsageRecipe.openRecipeGui(FLUID_LOOKUP_ID, new Object[] {copy}))
					{
						return false;
					}
				}
				else {
					if(!GuiCraftingRecipe.openRecipeGui(FLUID_LOOKUP_ID, new Object[] {copy}))
					{
						return false;
					}
				}
			}
			catch(Throwable ignored)
			{
				return false;
			}

			return true;
		}

		return false;
	}
	
	@Override
	public void drawTexturedRect(int x, int y, int u, int v, int w, int h)
	{
		drawTexturedModalRect(x, y, u, v, w, h);
	}

	@Override
	public void drawTexturedRectFromIcon(int x, int y, IIcon icon, int w, int h)
	{
		gui.drawTexturedModelRectFromIcon(x, y, icon, w, h);
	}

	@Override
	public void displayTooltip(String s, int xAxis, int yAxis) {}

	@Override
	public void displayTooltips(List<String> list, int xAxis, int yAxis) {}

	@Override
	public FontRenderer getFont() 
	{ 
		return null; 
	}
}
