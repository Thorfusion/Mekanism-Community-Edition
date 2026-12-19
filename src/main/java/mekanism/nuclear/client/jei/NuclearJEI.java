package mekanism.nuclear.client.jei;

import java.util.Arrays;
import java.util.stream.Collectors;
import mekanism.client.jei.MachineGuide;
import mekanism.client.jei.MachineGuideCategory;
import mekanism.common.block.states.BlockStateBasic.BasicBlockType;
import mekanism.nuclear.client.gui.GuiIsotopicCentrifuge;
import mekanism.nuclear.client.gui.GuiAntiprotonicNucleosynthesizer;
import mekanism.nuclear.common.MekanismNuclear;
import mekanism.nuclear.common.NuclearBlocks;
import mekanism.nuclear.common.NuclearChemicals;
import mekanism.nuclear.common.config.NuclearSPSConfig;
import mekanism.nuclear.common.recipe.NuclearRecipeRegistry;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import net.minecraft.item.ItemStack;

@JEIPlugin
public class NuclearJEI implements IModPlugin {

    public static final String UID = MekanismNuclear.MODID + ".centrifuging";
    public static final String NUCLEOSYNTHESIZING_UID = MekanismNuclear.MODID + ".nucleosynthesizing";

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        IGuiHelper helper = registry.getJeiHelpers().getGuiHelper();
        registry.addRecipeCategories(new CentrifugingRecipeCategory(helper),
              new NucleosynthesizingRecipeCategory(helper));
    }

    @Override
    public void register(IModRegistry registry) {
        ItemStack reactor = new ItemStack(NuclearBlocks.FissionReactorCasing);
        ItemStack port = new ItemStack(NuclearBlocks.FissionReactorPort);
        registry.addRecipes(Arrays.asList(
              new MachineGuide(reactor, "fission.fuel").part(port)
                    .gas(NuclearChemicals.FissileFuel, 1).produces(NuclearChemicals.NuclearWaste, 1),
              new MachineGuide(reactor, "fission.water").part(port).fluid("water", 1).produces("steam", 1),
              new MachineGuide(reactor, "fission.sodium").part(port)
                    .gas(NuclearChemicals.Sodium, 1).produces(NuclearChemicals.SuperheatedSodium, 1),
              new MachineGuide(BasicBlockType.BOILER_CASING.getStack(1), "boiler.sodium").part(BasicBlockType.BOILER_VALVE.getStack(1))
                    .gas(NuclearChemicals.SuperheatedSodium, 1).produces(NuclearChemicals.Sodium, 1),
              new MachineGuide(new ItemStack(NuclearBlocks.SPSCasing), "sps").part(new ItemStack(NuclearBlocks.SPSPort))
                    .gas(NuclearChemicals.Polonium, NuclearSPSConfig.getInputPerAntimatter()).produces(NuclearChemicals.Antimatter, 1),
              new MachineGuide(new ItemStack(NuclearBlocks.RadioactiveWasteBarrel), "wasteBarrel")
                    .gas(NuclearChemicals.NuclearWaste, 1),
              new MachineGuide(new ItemStack(NuclearBlocks.RadioactiveWasteBarrel), "wasteBarrel")
                    .gas(NuclearChemicals.SpentNuclearWaste, 1)), MachineGuideCategory.UID);
        registry.addRecipes(NuclearRecipeRegistry.CENTRIFUGING.getRecipes().stream()
              .map(CentrifugingRecipeWrapper::new).collect(Collectors.toList()), UID);
        registry.addRecipeCatalyst(new ItemStack(NuclearBlocks.IsotopicCentrifuge), UID);
        registry.addRecipeClickArea(GuiIsotopicCentrifuge.class, 64, 39, 48, 8, UID);
        registry.addRecipes(NuclearRecipeRegistry.NUCLEOSYNTHESIZING.getRecipes().stream()
              .map(NucleosynthesizingRecipeWrapper::new).collect(Collectors.toList()), NUCLEOSYNTHESIZING_UID);
        registry.addRecipeCatalyst(new ItemStack(NuclearBlocks.AntiprotonicNucleosynthesizer),
              NUCLEOSYNTHESIZING_UID);
        registry.addRecipeClickArea(GuiAntiprotonicNucleosynthesizer.class, 74, 39, 48, 8,
              NUCLEOSYNTHESIZING_UID);
    }
}
