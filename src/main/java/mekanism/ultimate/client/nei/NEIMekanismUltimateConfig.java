package mekanism.ultimate.client.nei;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import mekanism.ultimate.client.gui.GuiNutritionalLiquifier;
import mekanism.ultimate.common.MekanismUltimate;

/** NEI entry point for Ultimate-owned recipes. */
public final class NEIMekanismUltimateConfig implements IConfigureNEI
{
    @Override
    public void loadConfig()
    {
        API.registerRecipeHandler(new NutritionalLiquifierRecipeHandler());
        API.registerUsageHandler(new NutritionalLiquifierRecipeHandler());
        API.setGuiOffset(GuiNutritionalLiquifier.class,
              NutritionalLiquifierRecipeHandler.X_OFFSET,
              NutritionalLiquifierRecipeHandler.Y_OFFSET);
        register(new PigmentRecipeHandler.Extracting());
        register(new PigmentRecipeHandler.Mixing());
        register(new PigmentRecipeHandler.Painting());
    }

    private static void register(PigmentRecipeHandler handler)
    {
        API.registerRecipeHandler(handler);
        API.registerUsageHandler(handler);
        API.setGuiOffset(handler.getGuiClass(), PigmentRecipeHandler.X_OFFSET, PigmentRecipeHandler.Y_OFFSET);
    }

    @Override
    public String getName()
    {
        return "Mekanism Ultimate NEI Plugin";
    }

    @Override
    public String getVersion()
    {
        return MekanismUltimate.versionNumber.toString();
    }
}
