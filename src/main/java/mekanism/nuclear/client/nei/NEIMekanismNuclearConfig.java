package mekanism.nuclear.client.nei;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import java.util.Arrays;
import mekanism.client.nei.MachineGuide;
import mekanism.client.nei.MachineGuideRecipeHandler;
import mekanism.common.block.BlockBasic.BasicType;
import mekanism.nuclear.client.gui.GuiIsotopicCentrifuge;
import mekanism.nuclear.client.gui.GuiAntiprotonicNucleosynthesizer;
import mekanism.nuclear.common.MekanismNuclear;
import mekanism.nuclear.common.NuclearBlocks;
import mekanism.nuclear.common.NuclearChemicals;
import mekanism.nuclear.common.config.NuclearSPSConfig;
import net.minecraft.item.ItemStack;

public class NEIMekanismNuclearConfig implements IConfigureNEI
{
    @Override
    public void loadConfig()
    {
        API.registerRecipeHandler(new IsotopicCentrifugeRecipeHandler());
        API.registerUsageHandler(new IsotopicCentrifugeRecipeHandler());
        API.registerRecipeHandler(new NucleosynthesizingRecipeHandler());
        API.registerUsageHandler(new NucleosynthesizingRecipeHandler());
        API.setGuiOffset(GuiIsotopicCentrifuge.class,
              IsotopicCentrifugeRecipeHandler.X_OFFSET,
              IsotopicCentrifugeRecipeHandler.Y_OFFSET);
        API.setGuiOffset(GuiAntiprotonicNucleosynthesizer.class,
              NucleosynthesizingRecipeHandler.X_OFFSET,
              NucleosynthesizingRecipeHandler.Y_OFFSET);

        ItemStack reactor = new ItemStack(NuclearBlocks.FissionReactorCasing);
        ItemStack port = new ItemStack(NuclearBlocks.FissionReactorPort);
        MachineGuideRecipeHandler.setGuides(MekanismNuclear.MODID, Arrays.asList(
              new MachineGuide(reactor, "fission.fuel").part(port)
                    .gas(NuclearChemicals.FissileFuel, 1).produces(NuclearChemicals.NuclearWaste, 1),
              new MachineGuide(reactor, "fission.water").part(port).fluid("water", 1).produces("steam", 1),
              new MachineGuide(reactor, "fission.sodium").part(port)
                    .gas(NuclearChemicals.Sodium, 1).produces(NuclearChemicals.SuperheatedSodium, 1),
              new MachineGuide(BasicType.BOILER_CASING.getStack(), "boiler.sodium").part(BasicType.BOILER_VALVE.getStack())
                    .gas(NuclearChemicals.SuperheatedSodium, 1).produces(NuclearChemicals.Sodium, 1),
              new MachineGuide(new ItemStack(NuclearBlocks.SPSCasing), "sps").part(new ItemStack(NuclearBlocks.SPSPort))
                    .gas(NuclearChemicals.Polonium, NuclearSPSConfig::getInputPerAntimatter).produces(NuclearChemicals.Antimatter, 1),
              new MachineGuide(new ItemStack(NuclearBlocks.RadioactiveWasteBarrel), "wasteBarrel")
                    .gas(NuclearChemicals.NuclearWaste, 1),
              new MachineGuide(new ItemStack(NuclearBlocks.RadioactiveWasteBarrel), "wasteBarrel")
                    .gas(NuclearChemicals.SpentNuclearWaste, 1)));
    }

    @Override
    public String getName()
    {
        return "Mekanism Nuclear NEI Plugin";
    }

    @Override
    public String getVersion()
    {
        return MekanismNuclear.versionNumber.toString();
    }
}
