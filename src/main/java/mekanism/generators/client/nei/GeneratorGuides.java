package mekanism.generators.client.nei;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import mekanism.api.MekanismConfig;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.client.nei.MachineGuide;
import mekanism.common.FuelHandler;
import mekanism.common.MekanismItems;
import mekanism.generators.common.GeneratorsItems;
import mekanism.generators.common.block.BlockGenerator.GeneratorType;
import mekanism.generators.common.block.BlockReactor.ReactorBlockType;
import mekanism.generators.common.item.ItemHohlraum;
import net.minecraft.item.ItemStack;

final class GeneratorGuides {
    private GeneratorGuides() {}

    static List<MachineGuide> create() {
        List<MachineGuide> guides = new ArrayList<>();
        ItemStack controller = ReactorBlockType.CONTROLLER.getStack();
        Gas deuterium = GasRegistry.getGas("deuterium");
        Gas tritium = GasRegistry.getGas("tritium");
        Gas fuel = GasRegistry.getGas("fusionFuelDT");
        guides.add(new MachineGuide(controller, "fusion.start").part(new ItemStack(GeneratorsItems.Hohlraum))
              .gas(fuel, ItemHohlraum.MAX_GAS));
        guides.add(new MachineGuide(controller, "fusion.separate").gas(deuterium, 1).gas(tritium, 1));
        guides.add(new MachineGuide(controller, "fusion.mixed").gas(fuel, 1));
        guides.add(new MachineGuide(GeneratorType.HEAT_GENERATOR.getStack(), "heat").fluid("lava", 1));
        guides.add(new MachineGuide(GeneratorType.TURBINE_VALVE.getStack(), "steam").fluid("steam", 1));
        ItemStack bio = GeneratorType.BIO_GENERATOR.getStack();
        // Server config arrives after NEI registers its handlers.
        BooleanSupplier reworked = () -> MekanismConfig.mekce.reworkedBiofuel;
        BooleanSupplier legacy = () -> !MekanismConfig.mekce.reworkedBiofuel;
        guides.add(new MachineGuide(bio, "bio").gas(GasRegistry.getGas("biomass"), 1).when(reworked));
        guides.add(new MachineGuide(bio, "bio").gas(GasRegistry.getGas("bioethanol"), 1).when(reworked));
        guides.add(new MachineGuide(bio, "bio.legacy").part(new ItemStack(MekanismItems.BioFuel)).when(legacy));
        guides.add(new MachineGuide(bio, "bio.legacy").fluid("bioethanol", 1).when(legacy));
        for (Gas gas : GasRegistry.getRegisteredGasses()) {
            if (FuelHandler.getFuel(gas) != null) {
                guides.add(new MachineGuide(GeneratorType.GAS_GENERATOR.getStack(), "gas").gas(gas, 1));
            }
        }
        return guides;
    }
}
