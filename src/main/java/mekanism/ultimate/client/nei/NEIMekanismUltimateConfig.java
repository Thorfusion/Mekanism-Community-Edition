package mekanism.ultimate.client.nei;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import java.util.ArrayList;
import java.util.List;
import mekanism.api.gas.GasStack;
import mekanism.client.nei.BaseRecipeHandler;
import mekanism.client.nei.MachineGuide;
import mekanism.client.nei.MachineGuideRecipeHandler;
import mekanism.client.nei.NEIGaugeHandler;
import mekanism.common.content.tank.DynamicTankChemicalStack;
import mekanism.ultimate.api.chemical.IChemicalStackCE;
import mekanism.ultimate.api.chemical.IChemicalTypeCE;
import mekanism.ultimate.client.gui.GuiNutritionalLiquifier;
import mekanism.ultimate.common.MekanismUltimate;
import mekanism.ultimate.common.UltimateBlocks;
import mekanism.ultimate.common.block.BlockChemicalTank;
import mekanism.ultimate.common.content.chemical.ChemicalStackCE;
import mekanism.ultimate.common.integration.mekanism.DynamicTankChemicalIntegration;
import mekanism.ultimate.common.integration.mekanism.MekGasChemicalType;
import net.minecraft.item.ItemStack;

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
        NEIGaugeHandler.setChemicalLookup(NEIMekanismUltimateConfig::openChemical);

        List<MachineGuide> tanks = new ArrayList<>();
        for (BlockChemicalTank tank : UltimateBlocks.getChemicalTanks())
        {
            tanks.add(new MachineGuide(new ItemStack(tank), "chemicalTank"));
        }
        MachineGuideRecipeHandler.setGuides(MekanismUltimate.MODID, tanks);
    }

    private static boolean openChemical(Object ingredient, boolean usage)
    {
        if (ingredient instanceof DynamicTankChemicalStack)
        {
            DynamicTankChemicalStack stored = (DynamicTankChemicalStack)ingredient;
            IChemicalTypeCE type = DynamicTankChemicalIntegration.resolve(stored);
            if (type == null || stored.amount <= 0)
            {
                return false;
            }
            ingredient = new ChemicalStackCE(type, stored.amount);
        }
        if (!(ingredient instanceof IChemicalStackCE))
        {
            return false;
        }
        IChemicalStackCE stack = (IChemicalStackCE)ingredient;
        if (stack.getAmount() <= 0)
        {
            return false;
        }
        if (stack.getType() instanceof MekGasChemicalType)
        {
            return BaseRecipeHandler.doGasLookup(new GasStack(((MekGasChemicalType)stack.getType()).getGas(),
                  (int)Math.min(Integer.MAX_VALUE, stack.getAmount())), usage);
        }
        return PigmentRecipeHandler.doChemicalLookup(stack, usage);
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
