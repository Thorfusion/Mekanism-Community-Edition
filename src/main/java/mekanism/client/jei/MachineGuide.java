package mekanism.client.jei;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.common.MekanismItems;
import mekanism.common.base.ITierItem;
import mekanism.common.block.states.BlockStateBasic.BasicBlockType;
import mekanism.common.block.states.BlockStateMachine.MachineType;
import mekanism.common.block.states.BlockStateTransmitter.TransmitterType;
import mekanism.common.config.MekanismConfig;
import mekanism.common.tier.FluidTankTier;
import mekanism.common.tier.GasTankTier;
import mekanism.common.tier.PipeTier;
import mekanism.common.tier.TubeTier;
import mekanism.common.util.LangUtils;
import mekanism.common.util.MekanismUtils;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/** A machine use not represented by a normal input/output recipe. */
public final class MachineGuide implements IRecipeWrapper {
    public final ItemStack machine;
    public final String message;
    public final Object[] arguments;
    public ItemStack part;
    public GasStack gas, secondGas, gasOutput;
    public FluidStack fluid, output;

    public MachineGuide(ItemStack machine, String key, Object... arguments) {
        this.machine = machine;
        message = "guide.mekanism." + key;
        this.arguments = arguments;
    }

    public String text() {
        return String.format(LangUtils.localize(message), arguments);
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

    public MachineGuide produces(Gas type, int amount) {
        gasOutput = new GasStack(type, amount);
        return this;
    }

    public MachineGuide produces(String fluidName, int amount) {
        output = FluidRegistry.getFluidStack(fluidName, amount);
        return this;
    }

    static List<MachineGuide> coreGuides() {
        List<MachineGuide> guides = new ArrayList<>();
        guides.add(heavyWater());
        guides.add(new MachineGuide(BasicBlockType.DYNAMIC_TANK.getStack(1), "dynamicTank").part(BasicBlockType.DYNAMIC_VALVE.getStack(1)));
        guides.add(new MachineGuide(BasicBlockType.BOILER_CASING.getStack(1), "boiler").part(BasicBlockType.BOILER_VALVE.getStack(1))
              .fluid("water", 1).produces("steam", 1));
        for (PipeTier tier : PipeTier.values()) {
            ItemStack pipe = MekanismUtils.getTransmitter(TransmitterType.MECHANICAL_PIPE, tier.getBaseTier(), 1);
            guides.add(new MachineGuide(pipe, "pipe", tier.getPipeCapacity(), tier.getPipePullAmount()).part(new ItemStack(MekanismItems.Configurator)));
        }
        for (TubeTier tier : TubeTier.values()) {
            ItemStack tube = MekanismUtils.getTransmitter(TransmitterType.PRESSURIZED_TUBE, tier.getBaseTier(), 1);
            guides.add(new MachineGuide(tube, "tube", tier.getTubeCapacity(), tier.getTubePullAmount()).part(new ItemStack(MekanismItems.Configurator)));
        }
        for (FluidTankTier tier : FluidTankTier.values()) {
            if (tier != FluidTankTier.CREATIVE) {
                ItemStack tank = MachineType.FLUID_TANK.getStack();
                ((ITierItem) tank.getItem()).setBaseTier(tank, tier.getBaseTier());
                guides.add(new MachineGuide(tank, "fluidTank"));
            }
        }
        for (GasTankTier tier : GasTankTier.values()) {
            if (tier != GasTankTier.CREATIVE) {
                guides.add(new MachineGuide(MekanismUtils.getEmptyGasTank(tier), "gasTank"));
            }
        }
        return guides;
    }

    public static MachineGuide heavyWater() {
        boolean separator = MekanismConfig.current().mekce.accurateHeavyWater.val();
        MachineGuide guide = separator ? new MachineGuide(MachineType.ELECTROLYTIC_SEPARATOR.getStack(),
              "heavyWater.separator", Math.max(1, MekanismConfig.current().mekce.heavyWaterChance.val()))
              : new MachineGuide(MachineType.ELECTRIC_PUMP.getStack(), "heavyWater.pump");
        return guide.part(new ItemStack(MekanismItems.FilterUpgrade)).fluid("water", separator ? 2 : 1000)
              .produces("heavywater", separator ? 1 : 10);
    }

    @Override
    public void getIngredients(IIngredients ingredients) {
        if (part == null) {
            ingredients.setInput(VanillaTypes.ITEM, machine);
        } else {
            ingredients.setInputs(VanillaTypes.ITEM, Arrays.asList(machine, part));
        }
        if (gas != null) {
            if (secondGas == null) {
                ingredients.setInput(MekanismJEI.TYPE_GAS, gas);
            } else {
                ingredients.setInputs(MekanismJEI.TYPE_GAS, Arrays.asList(gas, secondGas));
            }
        }
        if (gasOutput != null) {
            ingredients.setOutput(MekanismJEI.TYPE_GAS, gasOutput);
        }
        if (fluid != null) {
            ingredients.setInput(VanillaTypes.FLUID, fluid);
        }
        if (output != null) {
            ingredients.setOutput(VanillaTypes.FLUID, output);
        }
    }

    @Override
    public void drawInfo(Minecraft minecraft, int width, int height, int mouseX, int mouseY) {
        if (output != null || gasOutput != null) {
            minecraft.fontRenderer.drawString("->", 91, 7, 0x404040);
        }
        minecraft.fontRenderer.drawSplitString(text(), 4, 24, width - 8, 0x404040);
    }
}
