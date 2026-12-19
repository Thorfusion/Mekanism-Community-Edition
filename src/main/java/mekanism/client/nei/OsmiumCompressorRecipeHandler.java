package mekanism.client.nei;

import mekanism.api.gas.Gas;
import mekanism.client.gui.GuiOsmiumCompressor;
import mekanism.client.gui.element.GuiProgress.ProgressBar;
import mekanism.common.Resource;
import mekanism.common.recipe.RecipeHandler.Recipe;
import mekanism.common.recipe.machines.OsmiumCompressorRecipe;
import mekanism.common.util.LangUtils;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class OsmiumCompressorRecipeHandler extends AdvancedMachineRecipeHandler
{
	@Override
	public String getRecipeName()
	{
		return LangUtils.localize("tile.MachineBlock.OsmiumCompressor.name");
	}

	@Override
	public String getRecipeId()
	{
		return "mekanism.compressor";
	}

	@Override
	public String getOverlayIdentifier()
	{
		return "compressor";
	}

	@Override
	public Collection<OsmiumCompressorRecipe> getRecipes()
	{
		return Recipe.OSMIUM_COMPRESSOR.get().values();
	}
	
	@Override
	public ProgressBar getProgressType()
	{
		return ProgressBar.RED;
	}

	@Override
	public List<ItemStack> getFuelStacks(Gas gasType)
	{
		String material = Resource.OSMIUM.getOredictName();
		List<ItemStack> fuels = new ArrayList<>(OreDictionary.getOres("ingot" + material));
		fuels.addAll(OreDictionary.getOres("block" + material));
		return fuels;
	}

	@Override
	public Class getGuiClass()
	{
		return GuiOsmiumCompressor.class;
	}
}
