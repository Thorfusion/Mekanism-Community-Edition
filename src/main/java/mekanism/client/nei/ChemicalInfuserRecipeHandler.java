package mekanism.client.nei;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import mekanism.api.gas.GasStack;
import mekanism.client.gui.GuiChemicalInfuser;
import mekanism.common.recipe.RecipeHandler.Recipe;
import mekanism.common.recipe.inputs.ChemicalPairInput;
import mekanism.common.recipe.machines.ChemicalInfuserRecipe;
import mekanism.common.util.LangUtils;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.util.Collection;

import static codechicken.lib.gui.GuiDraw.changeTexture;
import static codechicken.lib.gui.GuiDraw.drawTexturedModalRect;

public class ChemicalInfuserRecipeHandler extends BaseRecipeHandler
{
	private int ticksPassed;

	public static int xOffset = 5;
	public static int yOffset = 3;

	@Override
	public String getRecipeName()
	{
		return LangUtils.localize("tile.MachineBlock2.ChemicalInfuser.name");
	}

	@Override
	public String getOverlayIdentifier()
	{
		return "chemicalinfuser";
	}

	@Override
	public String getGuiTexture()
	{
		return "mekanism:gui/nei/GuiChemicalInfuser.png";
	}

	@Override
	public Class getGuiClass()
	{
		return GuiChemicalInfuser.class;
	}

	public String getRecipeId()
	{
		return "mekanism.chemicalinfuser";
	}

	public Collection<ChemicalInfuserRecipe> getRecipes()
	{
		return Recipe.CHEMICAL_INFUSER.get().values();
	}

	@Override
	public void drawBackground(int i)
	{
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		changeTexture(getGuiTexture());
		drawTexturedModalRect(-2, 0, 3, yOffset, 170, 80);
	}

	@Override
	public void drawExtras(int i)
	{
		CachedIORecipe recipe = (CachedIORecipe)arecipes.get(i);

		drawTexturedModalRect(47-xOffset, 39-yOffset, 176, 71, 28, 8);
		drawTexturedModalRect(101-xOffset, 39-yOffset, 176, 63, 28, 8);

		if(recipe.chemicalInput.leftGas != null)
		{
			displayGauge(58, 26-xOffset, 14-yOffset, 176, 4, 58, null, recipe.chemicalInput.leftGas);
		}

		if(recipe.outputStack != null)
		{
			displayGauge(58, 80-xOffset, 5-yOffset, 176, 4, 58, null, recipe.outputStack);
		}

		if(recipe.chemicalInput.rightGas != null)
		{
			displayGauge(58, 134-xOffset, 14-yOffset, 176, 4, 58, null, recipe.chemicalInput.rightGas);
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
		transferRects.add(new TemplateRecipeHandler.RecipeTransferRect(new Rectangle(47-xOffset, 39-yOffset, 28, 8), getRecipeId(), new Object[0]));
		transferRects.add(new TemplateRecipeHandler.RecipeTransferRect(new Rectangle(101-xOffset, 39-yOffset, 28, 8), getRecipeId(), new Object[0]));
	}

	@Override
	public void loadCraftingRecipes(String outputId, Object... results)
	{
		if(outputId.equals(getRecipeId()))
		{
			for(ChemicalInfuserRecipe irecipe : getRecipes())
			{
				arecipes.add(new CachedIORecipe(irecipe));
			}
		}
		else if(outputId.equals("gas") && results.length == 1 && results[0] instanceof GasStack)
		{
			for(ChemicalInfuserRecipe irecipe : getRecipes())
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
			for(ChemicalInfuserRecipe irecipe : getRecipes())
			{
				if(irecipe.getInput().containsType((GasStack)ingredients[0]))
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
		hit.gas(26 - xOffset, 14 - yOffset, 58, cached.chemicalInput.leftGas);
		hit.gas(80 - xOffset, 5 - yOffset, 58, cached.outputStack);
		hit.gas(134 - xOffset, 14 - yOffset, 58, cached.chemicalInput.rightGas);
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
		public ChemicalPairInput chemicalInput;
		public GasStack outputStack;

		@Override
		public PositionedStack getResult()
		{
			return null;
		}

		public CachedIORecipe(ChemicalPairInput input, GasStack output)
		{
			chemicalInput = input;
			outputStack = output;
		}

		public CachedIORecipe(ChemicalInfuserRecipe recipe)
		{
			this(recipe.getInput(), recipe.getOutput().output);
		}
	}
}
