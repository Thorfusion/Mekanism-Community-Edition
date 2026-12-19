package mekanism.generators.client.jei;

import java.util.ArrayList;
import java.util.List;
import mekanism.common.config.MekanismConfig;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.client.jei.MachineGuide;
import mekanism.common.FuelHandler;
import mekanism.common.MekanismItems;
import mekanism.common.MekanismFluids;
import mekanism.generators.common.GeneratorsItems;
import mekanism.generators.common.block.states.BlockStateGenerator.GeneratorType;
import mekanism.generators.common.block.states.BlockStateReactor.ReactorBlockType;
import mekanism.generators.common.item.ItemHohlraum;
import net.minecraft.item.ItemStack;

final class GeneratorGuides {
    private GeneratorGuides() {}

    static List<MachineGuide> create() {
        List<MachineGuide> guides = new ArrayList<>();
        ItemStack controller = ReactorBlockType.REACTOR_CONTROLLER.getStack(1);
        Gas deuterium = MekanismFluids.Deuterium;
        Gas tritium = MekanismFluids.Tritium;
        Gas fuel = MekanismFluids.FusionFuel;
        guides.add(new MachineGuide(controller, "fusion.start").part(new ItemStack(GeneratorsItems.Hohlraum))
              .gas(fuel, ItemHohlraum.MAX_GAS));
        ItemStack port = ReactorBlockType.REACTOR_PORT.getStack(1);
        guides.add(new MachineGuide(controller, "fusion.separate").part(port).gas(deuterium, 1).gas(tritium, 1));
        guides.add(new MachineGuide(controller, "fusion.mixed").part(port).gas(fuel, 1));
        guides.add(new MachineGuide(controller, "fusion.steam").part(port).fluid("water", 1).produces("steam", 1));
        guides.add(new MachineGuide(GeneratorType.HEAT_GENERATOR.getStack(), "heat").fluid("lava", 1));
        guides.add(new MachineGuide(GeneratorType.TURBINE_VALVE.getStack(), "steam")
              .part(GeneratorType.TURBINE_CASING.getStack()).fluid("steam", 1));
        guides.add(new MachineGuide(GeneratorType.SOLAR_GENERATOR.getStack(), "solar"));
        guides.add(new MachineGuide(GeneratorType.ADVANCED_SOLAR_GENERATOR.getStack(), "solar"));
        guides.add(new MachineGuide(GeneratorType.WIND_GENERATOR.getStack(), "wind"));
        ItemStack bio = GeneratorType.BIO_GENERATOR.getStack();
        if (MekanismConfig.current().mekce.reworkedBiofuel.val()) {
            guides.add(new MachineGuide(bio, "bio").gas(MekanismFluids.Biomass, 1));
            guides.add(new MachineGuide(bio, "bio").gas(MekanismFluids.Bioethanol, 1));
        } else {
            guides.add(new MachineGuide(bio, "bio.legacy").part(new ItemStack(MekanismItems.BioFuel)));
            guides.add(new MachineGuide(bio, "bio.legacy").fluid(MekanismFluids.Bioethanol.getFluid().getName(), 1));
        }
        for (Gas gas : GasRegistry.getRegisteredGasses()) {
            if (FuelHandler.getFuel(gas) != null) {
                guides.add(new MachineGuide(GeneratorType.GAS_GENERATOR.getStack(), "gas").gas(gas, 1));
            }
        }
        return guides;
    }
}
