package mekanism.ultimate.common.integration;

import mekanism.common.content.tank.DynamicTankChemicalStack;
import mekanism.common.integration.WailaData;
import mekanism.ultimate.api.chemical.IChemicalStackCE;
import mekanism.ultimate.api.chemical.IChemicalTankCE;
import mekanism.ultimate.api.chemical.IChemicalTypeCE;
import mekanism.ultimate.common.tile.TileEntityChemicalTank;

public final class UltimateWailaData
{
    private UltimateWailaData() {}

    public static void register()
    {
        WailaData.register(TileEntityChemicalTank.class, (data, tile) -> {
            IChemicalTankCE tank = tile.getChemicalTank(0, null);
            IChemicalStackCE stack = tank.getStack();
            if (stack == null || stack.getAmount() == 0)
            {
                data.empty(tank.getCapacity());
                return;
            }
            IChemicalTypeCE type = stack.getType();
            String kind = type.getKind().name();
            String name = type.getRegistryName();
            if (DynamicTankChemicalStack.isValidId(kind) && DynamicTankChemicalStack.isValidId(name))
            {
                data.chemical(new DynamicTankChemicalStack(kind, name, stack.getAmount()), tank.getCapacity());
            }
        });
    }
}
