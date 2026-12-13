package mekanism.client.nei;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import mekanism.client.gui.GuiThermalEvaporationController;
import mekanism.common.recipe.RecipeHandler.Recipe;
import mekanism.common.recipe.machines.ThermalEvaporationRecipe;
import mekanism.common.util.LangUtils;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.util.Collection;

import static codechicken.lib.gui.GuiDraw.changeTexture;
import static codechicken.lib.gui.GuiDraw.drawTexturedModalRect;

public class ThermalEvaporationRecipeHandler extends BaseRecipeHandler
{
	private int ticksPassed;

	public static int xOffset = 5;
	public static int yOffset = 12;

	@Override
	public String getRecipeName()
	{
		return LangUtils.localize("gui.thermalEvaporationController.short");
	}

	@Override
	public String getOverlayIdentifier()
	{
		return "thermalevaporation";
	}

	@Override
	public String getGuiTexture()
	{
		return "mekanism:gui/nei/GuiThermalEvaporationController.png";
	}

	@Override
	public Class getGuiClass()
	{
		return GuiThermalEvaporationController.class;
	}

	public String getRecipeId()
	{
		return "mekanism.thermalevaporation";
	}

	public Collection<ThermalEvaporationRecipe> getRecipes()
	{
		return Recipe.THERMAL_EVAPORATION_PLANT.get().values();
	}
	
	@Override
	public void loadTransferRects()
	{
		transferRects.add(new TemplateRecipeHandler.RecipeTransferRect(new Rectangle(49-xOffset, 20-yOffset, 78, 38), getRecipeId(), new Object[0]));
	}

	@Override
	public void drawBackground(int i)
	{
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		changeTexture(getGuiTexture());
		drawTexturedModalRect(-2, 0, 3, yOffset, 170, 62);
	}

	@Override
	public void drawExtras(int i)
	{
		CachedIORecipe recipe = (CachedIORecipe)arecipes.get(i);

		drawProgressBar(49-xOffset, 64-yOffset, 176, 59, 78, 8, ticksPassed < 20 ? ticksPassed % 20 / 20.0F : 1.0F, 0);

		if(recipe.fluidInput != null)
		{
			displayGauge(58, 7-xOffset, 14-yOffset, 176, 0, 58, recipe.fluidInput, null);
		}

		if(recipe.fluidOutput != null)
		{
			displayGauge(58, 153-xOffset, 14-yOffset, 176, 0, 58, recipe.fluidOutput, null);
		}
	}

	@Override
	public void onUpdate()
	{
		super.onUpdate();

		ticksPassed++;
	}

	@Override
	public void loadCraftingRecipes(String outputId, Object... results)
	{
		if(outputId.equals(getRecipeId()))
		{
			for(ThermalEvaporationRecipe irecipe : getRecipes())
			{
				arecipes.add(new CachedIORecipe(irecipe));
			}
		}
		else if(isFluidLookup(outputId) && results.length == 1 && results[0] instanceof FluidStack)
		{
			FluidStack fluid = (FluidStack)results[0];

			if(fluid.getFluid() == null)
			{
				return;
			}

			for(ThermalEvaporationRecipe irecipe : getRecipes())
			{
				if(irecipe != null && irecipe.recipeOutput != null && irecipe.recipeOutput.output != null && fluid.isFluidEqual(irecipe.recipeOutput.output))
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
		if(isFluidLookup(inputId) && ingredients.length == 1 && ingredients[0] instanceof FluidStack)
		{
			FluidStack fluid = (FluidStack)ingredients[0];

			if(fluid.getFluid() == null)
			{
				return;
			}

			for(ThermalEvaporationRecipe irecipe : getRecipes())
			{
				if(irecipe != null && irecipe.recipeInput != null && irecipe.recipeInput.ingredient != null && irecipe.recipeInput.ingredient.isFluidEqual(fluid))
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
		hit.fluid(7 - xOffset, 14 - yOffset, 58, cached.fluidInput);
		hit.fluid(153 - xOffset, 14 - yOffset, 58, cached.fluidOutput);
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
		public FluidStack fluidInput;
		public FluidStack fluidOutput;

		@Override
		public PositionedStack getResult()
		{
			return null;
		}

		public CachedIORecipe(FluidStack input, FluidStack output)
		{
			fluidInput = input;
			fluidOutput = output;
		}

		public CachedIORecipe(ThermalEvaporationRecipe recipe)
		{
			this((FluidStack)recipe.recipeInput.ingredient, (FluidStack)recipe.recipeOutput.output);
		}
	}
}
