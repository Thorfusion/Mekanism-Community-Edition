package mekanism.client.nei;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;
import mekanism.client.gui.GuiRotaryCondensentrator;
import mekanism.common.recipe.RotaryRecipes;
import mekanism.common.util.LangUtils;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;

import java.awt.*;

import static codechicken.lib.gui.GuiDraw.*;

public class RotaryCondensentratorRecipeHandler extends BaseRecipeHandler
{
	private int ticksPassed;

	public static int xOffset = 5;
	public static int yOffset = 12;

	@Override
	public String getRecipeName()
	{
		return LangUtils.localize("nei.rotaryCondensentrator");
	}

	@Override
	public String getOverlayIdentifier()
	{
		return "rotarycondensentrator";
	}

	@Override
	public String getGuiTexture()
	{
		return "mekanism:gui/nei/GuiRotaryCondensentrator.png";
	}

	@Override
	public Class getGuiClass()
	{
		return GuiRotaryCondensentrator.class;
	}

	public String getRecipeId()
	{
		return "mekanism.rotarycondensentrator";
	}

	@Override
	public void drawBackground(int i)
	{
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		changeTexture(getGuiTexture());
		drawTexturedModalRect(-2, 0, 3, yOffset, 170, 71);
	}

	@Override
	public void drawExtras(int i)
	{
		CachedIORecipe recipe = (CachedIORecipe)arecipes.get(i);

		if(recipe.type)
		{
			drawTexturedModalRect(64-xOffset, 39-yOffset, 176, 123, 48, 8);
		}
		else {
			drawTexturedModalRect(64-xOffset, 39-yOffset, 176, 115, 48, 8);
		}

		if(recipe.gasStack != null)
		{
			displayGauge(58, 26-xOffset, 14-yOffset, 176, 40, 58, null, recipe.gasStack);
		}

		if(recipe.fluidStack != null)
		{
			displayGauge(58, 134-xOffset, 14-yOffset, 176, 40, 58, recipe.fluidStack, null);
		}

		drawString(recipe.type ? LangUtils.localize("gui.condensentrating") : LangUtils.localize("gui.decondensentrating"), 6-xOffset, 74-yOffset, 0x404040, false);
	}

	@Override
	public void onUpdate()
	{
		super.onUpdate();

		ticksPassed++;
	}

	@Override
	public void loadTransferRects()
	{
		transferRects.add(new TemplateRecipeHandler.RecipeTransferRect(new Rectangle(64-xOffset, 39-yOffset, 48, 8), getRecipeId(), new Object[0]));
	}

	@Override
	public void loadCraftingRecipes(String outputId, Object... results)
	{
		if(outputId.equals(getRecipeId()))
		{
			for(Gas gas : GasRegistry.getRegisteredGasses())
			{
				if(gas.hasFluid())
				{
					arecipes.add(new CachedIORecipe(new GasStack(gas, 1), new FluidStack(gas.getFluid(), 1), true));
					arecipes.add(new CachedIORecipe(new GasStack(gas, 1), new FluidStack(gas.getFluid(), 1), false));
				}
			}
		}
		else if(outputId.equals("gas") && results.length == 1 && results[0] instanceof GasStack)
		{
			GasStack gas = (GasStack)results[0];

			if(gas.getGas().hasFluid())
			{
				arecipes.add(new CachedIORecipe(new GasStack(gas.getGas(), 1), new FluidStack(gas.getGas().getFluid(), 1), false));
			}
		}
		else if(isFluidLookup(outputId) && results.length == 1 && results[0] instanceof FluidStack)
		{
			FluidStack fluid = (FluidStack)results[0];

			if(fluid.getFluid() == null)
			{
				return;
			}

			Gas gas = RotaryRecipes.gasFor(fluid);

			if(gas != null)
			{
				arecipes.add(new CachedIORecipe(new GasStack(gas, 1), new FluidStack(fluid.getFluid(), 1), true));
			}
		}
		else {
			super.loadCraftingRecipes(outputId, results);
		}
	}

	@Override
	public void loadUsageRecipes(String inputId, Object... ingredients)
	{
		if(inputId.equals("gas") && ingredients.length == 1 && ingredients[0] instanceof GasStack)
		{
			GasStack gas = (GasStack)ingredients[0];

			if(gas.getGas().hasFluid())
			{
				arecipes.add(new CachedIORecipe(new GasStack(gas.getGas(), 1), new FluidStack(gas.getGas().getFluid(), 1), true));
			}
		}
		else if(isFluidLookup(inputId) && ingredients.length == 1 && ingredients[0] instanceof FluidStack)
		{
			FluidStack fluid = (FluidStack)ingredients[0];

			if(fluid.getFluid() == null)
			{
				return;
			}

			Gas gas = RotaryRecipes.gasFor(fluid);

			if(gas != null)
			{
				arecipes.add(new CachedIORecipe(new GasStack(gas, 1), new FluidStack(fluid.getFluid(), 1), false));
			}
		}
		else {
			super.loadUsageRecipes(inputId, ingredients);
		}
	}

	@Override
	protected void findGauge(int recipe, GaugeHit hit)
	{
		CachedIORecipe cached = (CachedIORecipe)arecipes.get(recipe);
		hit.gas(26 - xOffset, 14 - yOffset, 58, cached.gasStack);
		hit.fluid(134 - xOffset, 14 - yOffset, 58, cached.fluidStack);
	}

	@Override
	public int recipiesPerPage()
	{
		return 1;
	}

	@Override
	public void addGuiElements()
	{

	}

	public class CachedIORecipe extends TemplateRecipeHandler.CachedRecipe
	{
		public GasStack gasStack;
		public FluidStack fluidStack;

		/* true = condensentrating, false = decondensentrating */
		public boolean type;

		@Override
		public PositionedStack getResult()
		{
			return null;
		}

		public CachedIORecipe(GasStack gas, FluidStack fluid, boolean b)
		{
			gasStack = gas;
			fluidStack = fluid;
			type = b;
		}
	}
}
