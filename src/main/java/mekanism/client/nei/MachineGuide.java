package mekanism.client.nei;

import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import mekanism.api.MekanismConfig;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.common.MekanismBlocks;
import mekanism.common.MekanismItems;
import mekanism.common.Tier.PipeTier;
import mekanism.common.Tier.TubeTier;
import mekanism.common.block.BlockBasic.BasicType;
import mekanism.common.block.BlockMachine.MachineType;
import mekanism.common.util.LangUtils;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/** A machine use not represented by a normal input/output recipe. */
public final class MachineGuide {
    public final ItemStack machine;
    public final String message;
    public final Object[] arguments;
    public ItemStack part;
    public GasStack gas, secondGas, gasOutput;
    public FluidStack fluid, output;
    BooleanSupplier enabled = () -> true;
    private IntSupplier gasAmount;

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

    public MachineGuide gas(Gas type, IntSupplier amount) {
        gasAmount = amount;
        return gas(type, amount.getAsInt());
    }

    GasStack displayedGas() {
        return gasAmount == null ? gas : new GasStack(gas.getGas(), gasAmount.getAsInt());
    }

    public MachineGuide fluid(String name, int amount) {
        fluid = FluidRegistry.getFluidStack(name, amount);
        return this;
    }

    public MachineGuide produces(Gas type, int amount) {
        gasOutput = new GasStack(type, amount);
        return this;
    }

    public MachineGuide produces(String fluidName, int amount) {
        output = FluidRegistry.getFluidStack(fluidName, amount);
        return this;
    }

    // Resolve the tier on lookup so server-side rate changes are reflected in NEI.
    static MachineGuide storage(ItemStack stack) {
        if (stack.getItem() == MekanismItems.PartTransmitter) {
            for (PipeTier tier : PipeTier.values()) {
                if (stack.getItemDamage() == tier.type.ordinal()) {
                    return new MachineGuide(stack, "pipe", tier.pipeCapacity, tier.pipePullAmount)
                          .part(new ItemStack(MekanismItems.Configurator));
                }
            }
            for (TubeTier tier : TubeTier.values()) {
                if (stack.getItemDamage() == tier.type.ordinal()) {
                    return new MachineGuide(stack, "tube", tier.tubeCapacity, tier.tubePullAmount)
                          .part(new ItemStack(MekanismItems.Configurator));
                }
            }
        } else if (stack.getItem() == Item.getItemFromBlock(MekanismBlocks.GasTank)) {
            return new MachineGuide(stack, "gasTank");
        } else if (MachineType.FLUID_TANK.getStack().isItemEqual(stack)) {
            return new MachineGuide(stack, "fluidTank").part(new ItemStack(MekanismItems.Configurator));
        } else if (BasicType.DYNAMIC_TANK.getStack().isItemEqual(stack) || BasicType.DYNAMIC_VALVE.getStack().isItemEqual(stack)) {
            return new MachineGuide(BasicType.DYNAMIC_TANK.getStack(), "dynamicTank").part(BasicType.DYNAMIC_VALVE.getStack());
        }
        return null;
    }

    static MachineGuide boiler() {
        return new MachineGuide(BasicType.BOILER_CASING.getStack(), "boiler").part(BasicType.BOILER_VALVE.getStack())
              .fluid("water", 1).produces("steam", 1);
    }

    public static MachineGuide heavyWater() {
        boolean separator = MekanismConfig.mekce.accurateHeavyWaterCapture;
        MachineGuide guide = separator ? new MachineGuide(MachineType.ELECTROLYTIC_SEPARATOR.getStack(),
              "heavyWater.separator", Math.max(1, MekanismConfig.mekce.heavyWaterChance))
              : new MachineGuide(MachineType.ELECTRIC_PUMP.getStack(), "heavyWater.pump");
        return guide.part(new ItemStack(MekanismItems.FilterUpgrade)).fluid("water", separator ? 2 : 1000)
              .produces("heavywater", separator ? 1 : 10);
    }
}
