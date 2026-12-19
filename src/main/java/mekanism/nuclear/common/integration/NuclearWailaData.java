package mekanism.nuclear.common.integration;

import mekanism.common.integration.WailaData;
import mekanism.nuclear.api.ISPS;
import mekanism.nuclear.common.NuclearChemicals;
import mekanism.nuclear.common.content.fission.FissionReactorState;
import mekanism.nuclear.common.content.fission.FissionReactorStatus;
import mekanism.nuclear.common.tile.TileEntityFissionReactorPort;
import mekanism.nuclear.common.tile.TileEntityRadioactiveWasteBarrel;
import net.minecraftforge.fluids.FluidRegistry;

public final class NuclearWailaData
{
    private NuclearWailaData() {}

    public static void register()
    {
        WailaData.register(TileEntityRadioactiveWasteBarrel.class, (data, tile) -> {
            if (tile.getStored() == 0)
            {
                data.empty(tile.getCapacity());
            }
            else
            {
                data.gas(tile.getStoredGas(), tile.getStored(), tile.getCapacity());
            }
        });
        WailaData.register(ISPS.class, (data, port) -> {
            ISPS.Status status = port.getStatus();
            if (port.isOutput())
            {
                data.gas(NuclearChemicals.Antimatter, status.getAntimatter(), status.getAntimatterCapacity());
            }
            else
            {
                data.gas(NuclearChemicals.Polonium, status.getPolonium(), status.getPoloniumCapacity());
            }
        });
        WailaData.register(TileEntityFissionReactorPort.class, NuclearWailaData::fission);
    }

    private static void fission(WailaData data, TileEntityFissionReactorPort port)
    {
        FissionReactorStatus status = port.getStatus();
        if (!status.isFormed())
        {
            return;
        }
        switch (port.getMode())
        {
            case INPUT:
                data.gas(NuclearChemicals.FissileFuel, status.getFuel(), status.getFuelCapacity());
                if (status.getCoolantType() == FissionReactorState.CoolantType.SODIUM)
                {
                    data.gas(NuclearChemicals.Sodium, status.getCoolant(), status.getCoolantCapacity());
                }
                else if (status.getCoolantType() == FissionReactorState.CoolantType.WATER)
                {
                    data.fluid(FluidRegistry.WATER, status.getCoolant(), status.getCoolantCapacity());
                }
                break;
            case OUTPUT_COOLANT:
                if (status.getHeatedCoolantType() == FissionReactorState.HeatedCoolantType.SUPERHEATED_SODIUM)
                {
                    data.gas(NuclearChemicals.SuperheatedSodium, status.getHeatedCoolant(), status.getHeatedCoolantCapacity());
                }
                else if (status.getHeatedCoolantType() == FissionReactorState.HeatedCoolantType.STEAM)
                {
                    data.fluid(FluidRegistry.getFluid("steam"), status.getHeatedCoolant(), status.getHeatedCoolantCapacity());
                }
                break;
            case OUTPUT_WASTE:
                data.gas(NuclearChemicals.NuclearWaste, status.getWaste(), status.getWasteCapacity());
                break;
        }
    }
}
