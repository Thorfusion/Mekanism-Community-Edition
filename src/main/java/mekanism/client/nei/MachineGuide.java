package mekanism.client.nei;

import java.util.function.BooleanSupplier;
import mekanism.api.MekanismConfig;
import mekanism.common.block.BlockMachine.MachineType;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.common.MekanismItems;
import mekanism.common.util.LangUtils;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/** A machine use not represented by a normal input/output recipe. */
public final class MachineGuide {
    public final ItemStack machine;
    public final String message;
    public final Object[] arguments;
    public ItemStack part;
    public GasStack gas, secondGas;
    public FluidStack fluid, output;
    BooleanSupplier enabled = () -> true;

    public MachineGuide(ItemStack machine, String key, Object... arguments) {
        this.machine = machine;
        message = "guide.mekanism." + key;
        this.arguments = arguments;
    }

    public String text() {
        return String.format(LangUtils.localize(message), arguments);
    }

    public MachineGuide when(BooleanSupplier condition) {
        enabled = condition;
        return this;
    }

    public MachineGuide part(ItemStack stack) {
        part = stack;
        return this;
    }

    public MachineGuide gas(Gas type, int amount) {
        if (gas == null) {
            gas = new GasStack(type, amount);
        } else {
            secondGas = new GasStack(type, amount);
        }
        return this;
    }

    public MachineGuide fluid(String name, int amount) {
        fluid = FluidRegistry.getFluidStack(name, amount);
        return this;
    }

    public static MachineGuide heavyWater() {
        boolean separator = MekanismConfig.mekce.accurateHeavyWaterCapture;
        MachineGuide guide = separator ? new MachineGuide(MachineType.ELECTROLYTIC_SEPARATOR.getStack(),
              "heavyWater.separator", Math.max(1, MekanismConfig.mekce.heavyWaterChance))
              : new MachineGuide(MachineType.ELECTRIC_PUMP.getStack(), "heavyWater.pump");
        guide.output = FluidRegistry.getFluidStack("heavywater", separator ? 1 : 10);
        return guide.part(new ItemStack(MekanismItems.FilterUpgrade)).fluid("water", separator ? 2 : 1000);
    }
}
