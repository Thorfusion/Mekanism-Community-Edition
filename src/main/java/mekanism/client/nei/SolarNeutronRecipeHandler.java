package mekanism.client.nei;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import mekanism.api.gas.GasStack;
import mekanism.client.gui.GuiSolarNeutronActivator;
import mekanism.common.recipe.RecipeHandler.Recipe;
import mekanism.common.recipe.machines.SolarNeutronRecipe;
import mekanism.common.util.LangUtils;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.util.Collection;

import static codechicken.lib.gui.GuiDraw.changeTexture;
import static codechicken.lib.gui.GuiDraw.drawTexturedModalRect;

public class SolarNeutronRecipeHandler extends BaseRecipeHandler
{
	private int ticksPassed;

	public static int xOffset = 5;
	public static int yOffset = 12;

	@Override
	public String getRecipeName()
	{
		return LangUtils.localize("tile.MachineBlock3.SolarNeutronActivator.name");
	}

	@Override
	public String getOverlayIdentifier()
	{
		return "solarneutron";
	}

	@Override
	public String getGuiTexture()
	{
		return "mekanism:gui/nei/GuiSolarNeutronActivator.png";
	}

	@Override
	public Class getGuiClass()
	{
		return GuiSolarNeutronActivator.class;
	}

	public String getRecipeId()
	{
		return "mekanism.solarneutron";
	}

	public Collection<SolarNeutronRecipe> getRecipes()
	{
		return Recipe.SOLAR_NEUTRON_ACTIVATOR.get().values();
	}

	@Override
	public void drawBackground(int i)
	{
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		changeTexture(getGuiTexture());
		drawTexturedModalRect(-2, 0, 3, yOffset, 170, 70);
	}

	@Override
	public void drawExtras(int i)
	{
		CachedIORecipe recipe = (CachedIORecipe)arecipes.get(i);

		drawTexturedModalRect(64-xOffset, 39-yOffset, 176, 58, 55, 8);

		if(recipe.inputStack != null)
		{
			displayGauge(58, 26-xOffset, 14-yOffset, 176, 0, 58, null, recipe.inputStack);
		}

		if(recipe.inputStack != null)
		{
			displayGauge(58, 134-xOffset, 14-yOffset, 176, 0, 58, null, recipe.outputStack);
		}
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
			for(SolarNeutronRecipe irecipe : getRecipes())
			{
				arecipes.add(new CachedIORecipe(irecipe));
			}
		}
		else if(outputId.equals("gas") && results.length == 1 && results[0] instanceof GasStack)
		{
			for(SolarNeutronRecipe irecipe : getRecipes())
			{
				if(((GasStack)results[0]).isGasEqual(irecipe.getOutput().output))
				{
					arecipes.add(new CachedIORecipe(irecipe));
				}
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
			for(SolarNeutronRecipe irecipe : getRecipes())
			{
				if(irecipe.getInput().ingredient.isGasEqual((GasStack)ingredients[0]))
				{
					arecipes.add(new CachedIORecipe(irecipe));
				}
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
		hit.gas(26 - xOffset, 14 - yOffset, 58, cached.inputStack);
		hit.gas(134 - xOffset, 14 - yOffset, 58, cached.outputStack);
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
		public GasStack inputStack;
		public GasStack outputStack;

		@Override
		public PositionedStack getResult()
		{
			return null;
		}

		public CachedIORecipe(GasStack input, GasStack output)
		{
			inputStack = input;
			outputStack = output;
		}

		public CachedIORecipe(SolarNeutronRecipe recipe)
		{
			this(recipe.getInput().ingredient, recipe.getOutput().output);
		}
	}
}
