package mekanism.generators.client.nei;

import codechicken.nei.api.IConfigureNEI;
import mekanism.client.nei.MachineGuideRecipeHandler;
import mekanism.generators.common.MekanismGenerators;

public class NEIMekanismGeneratorsConfig implements IConfigureNEI {
    @Override
    public void loadConfig() {
        MachineGuideRecipeHandler.setGeneratorGuides(GeneratorGuides.create());
    }

    @Override
    public String getName() {
        return "Mekanism Generators NEI Plugin";
    }

    @Override
    public String getVersion() {
        return MekanismGenerators.versionNumber.toString();
    }
}
