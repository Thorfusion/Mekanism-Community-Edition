package mekanism.client.nei;

import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import mekanism.api.gas.GasStack;
import mekanism.client.gui.GuiPRC;
import mekanism.client.gui.element.*;
import mekanism.client.gui.element.GuiPowerBar.IPowerInfoHandler;
import mekanism.client.gui.element.GuiProgress.IProgressInfoHandler;
import mekanism.client.gui.element.GuiProgress.ProgressBar;
import mekanism.client.gui.element.GuiSlot.SlotOverlay;
import mekanism.client.gui.element.GuiSlot.SlotType;
import mekanism.common.recipe.RecipeHandler.Recipe;
import mekanism.common.recipe.inputs.PressurizedInput;
import mekanism.common.recipe.machines.PressurizedRecipe;
import mekanism.common.util.LangUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.MekanismUtils.ResourceType;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import static codechicken.lib.gui.GuiDraw.changeTexture;
import static codechicken.lib.gui.GuiDraw.drawTexturedModalRect;

public class PRCRecipeHandler extends BaseRecipeHandler
{
	private int ticksPassed;
	
	public GuiFluidGauge fluidInput;
	public GuiGasGauge gasInput;
	public GuiGasGauge gasOutput;
	
	public static int xOffset = 5;
	public static int yOffset = 11;
	
	@Override
	public void addGuiElements()
	{
		guiElements.add(new GuiSlot(SlotType.INPUT, this, MekanismUtils.getResource(ResourceType.GUI, stripTexture()), 53, 34));
		guiElements.add(new GuiSlot(SlotType.POWER, this, MekanismUtils.getResource(ResourceType.GUI, stripTexture()), 140, 18).with(SlotOverlay.POWER));
		guiElements.add(new GuiSlot(SlotType.OUTPUT, this, MekanismUtils.getResource(ResourceType.GUI, stripTexture()), 115, 34));
		
		guiElements.add(fluidInput = GuiFluidGauge.getDummy(GuiGauge.Type.STANDARD, this, MekanismUtils.getResource(ResourceType.GUI, "GuiPRC.png"), 5, 10));
		guiElements.add(gasInput = GuiGasGauge.getDummy(GuiGauge.Type.STANDARD, this, MekanismUtils.getResource(ResourceType.GUI, "GuiPRC.png"), 28, 10));
		guiElements.add(gasOutput = GuiGasGauge.getDummy(GuiGauge.Type.SMALL, this, MekanismUtils.getResource(ResourceType.GUI, "GuiPRC.png"), 140, 40));

		guiElements.add(new GuiPowerBar(this, new IPowerInfoHandler() {
			@Override
			public double getLevel()
			{
				return ticksPassed <= 20 ? ticksPassed / 20.0F : 1.0F;
			}
		}, MekanismUtils.getResource(ResourceType.GUI, stripTexture()), 164, 15));
		guiElements.add(new GuiProgress(new IProgressInfoHandler()
		{
			@Override
			public double getProgress()
			{
				return ticksPassed >= 20 ? (ticksPassed - 20) % 20 / 20.0F : 0.0F;
			}
		}, getProgressType(), this, MekanismUtils.getResource(ResourceType.GUI, stripTexture()), 75, 37));
	}
	
	public ProgressBar getProgressType()
	{
		return ProgressBar.MEDIUM;
	}
	
	public Set<Entry<PressurizedInput, PressurizedRecipe>> getRecipes()
	{
		return Recipe.PRESSURIZED_REACTION_CHAMBER.get().entrySet();
	}
	
	@Override
	public void drawBackground(int i)
	{
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		changeTexture(getGuiTexture());
		drawTexturedModalRect(-2, 0, 3, yOffset, 170, 68);
		
		for(GuiElement e : guiElements)
		{
			e.renderBackground(0, 0, -xOffset, -yOffset);
		}
	}
	
	@Override
	public void loadTransferRects()
	{
		transferRects.add(new TemplateRecipeHandler.RecipeTransferRect(new Rectangle(75-xOffset, 37-yOffset, 36, 10), getRecipeId(), new Object[0]));
	}
	
	@Override
	public void onUpdate()
	{
		super.onUpdate();
		ticksPassed++;
	}
	
	@Override
	public String getRecipeName() 
	{
		return LangUtils.localize("tile.MachineBlock2.PressurizedReactionChamber.short.name");
	}
	
	@Override
	public Class getGuiClass()
	{
		return GuiPRC.class;
	}
	
	@Override
	public String getOverlayIdentifier()
	{
		return "prc";
	}
	
	@Override
	public int recipiesPerPage()
	{
		return 2;
	}
	
	public String getRecipeId()
	{
		return "mekanism.prc";
	}
	
	@Override
	public String getGuiTexture() 
	{
		return "mekanism:gui/nei/GuiPRC.png";
	}
	
	@Override
	public void drawExtras(int i)
	{
		CachedIORecipe recipe = (CachedIORecipe)arecipes.get(i);
		
		if(recipe.pressurizedRecipe.getInput().getFluid() != null)
		{
			fluidInput.setDummyType(recipe.pressurizedRecipe.getInput().getFluid().getFluid());
			fluidInput.renderScale(0, 0, -xOffset, -yOffset);
		}

		if(recipe.pressurizedRecipe.getInput().getGas() != null)
		{
			gasInput.setDummyType(recipe.pressurizedRecipe.getInput().getGas().getGas());
			gasInput.renderScale(0, 0, -xOffset, -yOffset);
		}

		if(recipe.pressurizedRecipe.getOutput().getGasOutput() != null)
		{
			gasOutput.setDummyType(recipe.pressurizedRecipe.getOutput().getGasOutput().getGas());
			gasOutput.renderScale(0, 0, -xOffset, -yOffset);
		}
	}
	
	@Override
	public void loadCraftingRecipes(String outputId, Object... results)
	{
		if(outputId.equals(getRecipeId()))
		{
			for(Map.Entry irecipe : getRecipes())
			{
				arecipes.add(new CachedIORecipe(irecipe));
			}
		}
		else if(outputId.equals("gas") && results.length == 1 && results[0] instanceof GasStack)
		{
			for(Map.Entry<PressurizedInput, PressurizedRecipe> irecipe : getRecipes())
			{
				if(((GasStack)results[0]).isGasEqual(irecipe.getValue().getOutput().getGasOutput()))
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
	public void loadCraftingRecipes(ItemStack result)
	{
		for(Map.Entry<PressurizedInput, PressurizedRecipe> irecipe : getRecipes())
		{
			if(NEIServerUtils.areStacksSameTypeCrafting(irecipe.getValue().getOutput().getItemOutput(), result))
			{
				arecipes.add(new CachedIORecipe(irecipe));
			}
		}
	}

	@Override
	public void loadUsageRecipes(String inputId, Object... ingredients)
	{
		if(inputId.equals("gas") && ingredients.length == 1 && ingredients[0] instanceof GasStack)
		{
			for(Map.Entry<PressurizedInput, PressurizedRecipe> irecipe : getRecipes())
			{
				if(irecipe.getKey().containsType((GasStack)ingredients[0]))
				{
					arecipes.add(new CachedIORecipe(irecipe));
				}
			}
		}
		else if(isFluidLookup(inputId) && ingredients.length == 1 && ingredients[0] instanceof FluidStack)
		{
			FluidStack fluid = (FluidStack)ingredients[0];

			if(fluid.getFluid() == null)
			{
				return;
			}

			for(Map.Entry<PressurizedInput, PressurizedRecipe> irecipe : getRecipes())
			{
				if(irecipe != null && irecipe.getKey() != null && irecipe.getKey().containsType(fluid))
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
	public void loadUsageRecipes(ItemStack ingredient)
	{
		for(Map.Entry<PressurizedInput, PressurizedRecipe> irecipe : getRecipes())
		{
			if(NEIServerUtils.areStacksSameTypeCrafting(irecipe.getKey().getSolid(), ingredient))
			{
				arecipes.add(new CachedIORecipe(irecipe));
			}
		}
	}

	@Override
	protected void findGauge(int recipe, GaugeHit hit)
	{
		CachedIORecipe cached = (CachedIORecipe)arecipes.get(recipe);
		hit.fluid(6 - xOffset, 11 - yOffset, 58, cached.pressurizedRecipe.getInput().getFluid());
		hit.gas(29 - xOffset, 11 - yOffset, 58, cached.pressurizedRecipe.getInput().getGas());
		hit.gas(141 - xOffset, 41 - yOffset, 28, cached.pressurizedRecipe.getOutput().getGasOutput());
	}

	public class CachedIORecipe extends TemplateRecipeHandler.CachedRecipe
	{
		public PressurizedRecipe pressurizedRecipe;
		
		public PositionedStack input;
		public PositionedStack output;

		@Override
		public PositionedStack getIngredient()
		{
			return input;
		}

		@Override
		public PositionedStack getResult()
		{
			return output;
		}

		public CachedIORecipe(PressurizedRecipe recipe)
		{
			super();
			
			pressurizedRecipe = recipe;
			
			input = new PositionedStack(recipe.getInput().getSolid(), 54-xOffset, 35-yOffset);
			output = new PositionedStack(recipe.getOutput().getItemOutput(), 116-xOffset, 35-yOffset);
		}

		public CachedIORecipe(Map.Entry recipe)
		{
			this((PressurizedRecipe)recipe.getValue());
		}
	}
}
