package mekanism.client.jei;

import java.util.Arrays;
import mekanism.common.config.MekanismConfig;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import mekanism.common.block.states.BlockStateMachine.MachineType;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.common.MekanismItems;
import mekanism.common.util.LangUtils;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/** A machine use not represented by a normal input/output recipe. */
public final class MachineGuide implements IRecipeWrapper {
    public final ItemStack machine;
    public final String message;
    public final Object[] arguments;
    public ItemStack part;
    public GasStack gas, secondGas;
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

    public static MachineGuide heavyWater() {
        boolean separator = MekanismConfig.current().mekce.accurateHeavyWater.val();
        MachineGuide guide = separator ? new MachineGuide(MachineType.ELECTROLYTIC_SEPARATOR.getStack(),
              "heavyWater.separator", Math.max(1, MekanismConfig.current().mekce.heavyWaterChance.val()))
              : new MachineGuide(MachineType.ELECTRIC_PUMP.getStack(), "heavyWater.pump");
        guide.output = FluidRegistry.getFluidStack("heavywater", separator ? 1 : 10);
        return guide.part(new ItemStack(MekanismItems.FilterUpgrade)).fluid("water", separator ? 2 : 1000);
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
        if (fluid != null) {
            ingredients.setInput(VanillaTypes.FLUID, fluid);
        }
        if (output != null) {
            ingredients.setOutput(VanillaTypes.FLUID, output);
        }
    }

    @Override
    public void drawInfo(Minecraft minecraft, int width, int height, int mouseX, int mouseY) {
        if (output != null) {
            minecraft.fontRenderer.drawString("->", 91, 7, 0x404040);
        }
        minecraft.fontRenderer.drawSplitString(text(), 4, 24, width - 8, 0x404040);
    }
}
