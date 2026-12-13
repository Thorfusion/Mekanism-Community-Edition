package mekanism.client.nei;

import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import mekanism.api.gas.GasStack;
import mekanism.client.gui.GuiChemicalCrystallizer;
import mekanism.common.recipe.RecipeHandler.Recipe;
import mekanism.common.recipe.machines.CrystallizerRecipe;
import mekanism.common.util.LangUtils;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.util.Collection;

import static codechicken.lib.gui.GuiDraw.changeTexture;
import static codechicken.lib.gui.GuiDraw.drawTexturedModalRect;

public class ChemicalCrystallizerRecipeHandler extends BaseRecipeHandler
{
	private int ticksPassed;

	public static int xOffset = 5;
	public static int yOffset = 3;

	@Override
	public String getRecipeName()
	{
		return LangUtils.localize("tile.MachineBlock2.ChemicalCrystallizer.name");
	}

	@Override
	public String getOverlayIdentifier()
	{
		return "chemicalcrystallizer";
	}

	@Override
	public String getGuiTexture()
	{
		return "mekanism:gui/nei/GuiChemicalCrystallizer.png";
	}

	@Override
	public Class getGuiClass()
	{
		return GuiChemicalCrystallizer.class;
	}

	public String getRecipeId()
	{
		return "mekanism.chemicalcrystallizer";
	}

	public Collection<CrystallizerRecipe> getRecipes()
	{
		return Recipe.CHEMICAL_CRYSTALLIZER.get().values();
	}

	@Override
	public void drawBackground(int i)
	{
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		changeTexture(getGuiTexture());
		drawTexturedModalRect(-2, 0, 3, yOffset, 147, 79);
	}

	@Override
	public void drawExtras(int i)
	{
		GasStack gas = ((CachedIORecipe)arecipes.get(i)).inputStack;

		float f = ticksPassed % 20 / 20.0F;
		drawProgressBar(53-xOffset, 61-yOffset, 176, 63, 48, 8, f, 0);

		if(gas != null)
		{
			displayGauge(58, 6-xOffset, 5-yOffset, 176, 4, 58, null, gas);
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
		transferRects.add(new TemplateRecipeHandler.RecipeTransferRect(new Rectangle(53-xOffset, 61-yOffset, 48, 8), getRecipeId(), new Object[0]));
	}

	@Override
	public void loadCraftingRecipes(String outputId, Object... results)
	{
		if(outputId.equals(getRecipeId()))
		{
			for(CrystallizerRecipe irecipe : getRecipes())
			{
				arecipes.add(new CachedIORecipe(irecipe));
			}
		}
		else {
			super.loadCraftingRecipes(outputId, results);
		}
	}

	@Override
	public void loadCraftingRecipes(ItemStack result)
	{
		for(CrystallizerRecipe irecipe : getRecipes())
		{
			if(NEIServerUtils.areStacksSameTypeCrafting(irecipe.getOutput().output, result))
			{
				arecipes.add(new CachedIORecipe(irecipe));
			}
		}
	}

	@Override
	protected void findGauge(int recipe, GaugeHit hit)
	{
		CachedIORecipe cached = (CachedIORecipe)arecipes.get(recipe);
		hit.gas(6 - xOffset, 5 - yOffset, 58, cached.inputStack);
	}

	@Override
	public int recipiesPerPage()
	{
		return 1;
	}

	@Override
	public void loadUsageRecipes(String inputId, Object... ingredients)
	{
		if(inputId.equals("gas") && ingredients.length == 1 && ingredients[0] instanceof GasStack)
		{
			for(CrystallizerRecipe irecipe : getRecipes())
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
	public void addGuiElements()
	{

	}

	public class CachedIORecipe extends TemplateRecipeHandler.CachedRecipe
	{
		public GasStack inputStack;
		public PositionedStack outputStack;

		@Override
		public PositionedStack getResult()
		{
			return outputStack;
		}

		public CachedIORecipe(GasStack input, ItemStack output)
		{
			inputStack = input;
			outputStack = new PositionedStack(output, 131-xOffset, 57-yOffset);
		}

		public CachedIORecipe(CrystallizerRecipe recipe)
		{
			this(recipe.getInput().ingredient, recipe.getOutput().output);
		}
	}
}
