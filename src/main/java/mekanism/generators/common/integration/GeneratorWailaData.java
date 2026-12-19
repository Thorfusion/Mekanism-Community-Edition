package mekanism.generators.common.integration;

import mekanism.api.gas.Gas;
import mekanism.common.MekanismFluids;
import mekanism.common.integration.WailaData;
import mekanism.generators.common.content.turbine.SynchronizedTurbineData;
import mekanism.generators.common.tile.TileEntityBioGenerator;
import mekanism.generators.common.tile.TileEntityGasGenerator;
import mekanism.generators.common.tile.TileEntityHeatGenerator;
import mekanism.generators.common.tile.TileEntitySolarGenerator;
import mekanism.generators.common.tile.TileEntityWindGenerator;
import mekanism.generators.common.tile.reactor.TileEntityReactorController;
import mekanism.generators.common.tile.turbine.TileEntityTurbineCasing;

public final class GeneratorWailaData {
    private GeneratorWailaData() {}

    public static void register() {
        WailaData.register(TileEntitySolarGenerator.class, (data, tile) -> {
            data.energy(tile);
            data.production(tile.getActive() ? tile.getProduction() : 0);
        });
        WailaData.register(TileEntityWindGenerator.class, (data, tile) -> {
            data.energy(tile);
            data.production(tile.getProduction());
        });
        WailaData.register(TileEntityHeatGenerator.class, (data, tile) -> {
            data.energy(tile);
            data.production(tile.producingEnergy);
            data.fluid(tile.lavaTank);
        });
        WailaData.register(TileEntityGasGenerator.class, (data, tile) -> {
            data.energy(tile);
            data.production(tile.generationRate * tile.clientUsed);
            data.gas(tile.fuelTank);
        });
        WailaData.register(TileEntityBioGenerator.class, (data, tile) -> {
            data.energy(tile);
            data.production(tile.producingEnergy);
            Gas gas = tile.getFuelGas();
            if (gas == null) {
                data.fluid(MekanismFluids.Bioethanol.getFluid(), tile.getFuelStored(), tile.getFuelCapacity());
            } else {
                data.gas(gas, tile.getFuelStored(), tile.getFuelCapacity());
            }
        });
        WailaData.register(TileEntityTurbineCasing.class, (data, tile) -> {
            SynchronizedTurbineData turbine = tile.structure;
            if (turbine != null) {
                data.energy(tile);
                data.fluid(turbine.fluidStored, turbine.getFluidCapacity());
                data.flow(turbine.clientFlow);
                data.production(turbine.clientFlow * turbine.getEnergyPerSteam());
            }
        });
        WailaData.register(TileEntityReactorController.class, (data, tile) -> {
            if (tile.isFormed()) {
                data.gas(tile.deuteriumTank, tile.tritiumTank, tile.fuelTank);
                if (tile.waterTank.getFluidAmount() > 0 || tile.steamTank.getFluidAmount() > 0) {
                    data.fluid(tile.waterTank);
                    data.fluid(tile.steamTank);
                }
            }
        });
    }
}
