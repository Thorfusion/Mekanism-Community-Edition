package mekanism.common.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import javax.annotation.Nullable;
import mekanism.api.gas.GasStack;
import mekanism.api.infuse.InfuseRegistry;
import mekanism.common.MekanismFluids;
import mekanism.common.MekanismItems;
import mekanism.common.block.states.BlockStateMachine.MachineType;
import mekanism.common.config.MekanismConfig;
import mekanism.common.recipe.RecipeHandler.Recipe;
import mekanism.common.recipe.inputs.InfusionInput;
import mekanism.common.recipe.inputs.MachineInput;
import mekanism.common.recipe.machines.CrusherRecipe;
import mekanism.common.recipe.machines.InjectionRecipe;
import mekanism.common.recipe.machines.MachineRecipe;
import mekanism.common.recipe.machines.MetallurgicInfuserRecipe;
import mekanism.common.recipe.machines.OxidationRecipe;
import mekanism.common.recipe.machines.PressurizedRecipe;
import mekanism.common.recipe.machines.ThermalEvaporationRecipe;
import mekanism.common.recipe.outputs.MachineOutput;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

public final class BiofuelRecipes {

    private static final List<BiConsumer<Boolean, Boolean>> switches = new ArrayList<>();
    private static final Map<Recipe<?, ?, ?>, List<MachineRecipe<?, ?, ?>>> variants = new HashMap<>();
    private static boolean initialized;
    private static boolean localMode;
    private static boolean activeMode;

    private BiofuelRecipes() {
    }

    public static boolean isReworked() {
        return initialized ? activeMode : MekanismConfig.current().mekce.reworkedBiofuel.val();
    }

    public static void register() {
        localMode = activeMode = MekanismConfig.local().mekce.reworkedBiofuel.val();
        initialized = true;
        if (MachineType.CRUSHER.isEnabled()) {
            addCrusher(new ItemStack(Blocks.TALLGRASS), 1, 4);
            addCrusher(new ItemStack(Items.REEDS), 1, 2);
            addCrusher(new ItemStack(Items.WHEAT_SEEDS), 1, 2);
            addCrusher(new ItemStack(Items.WHEAT), 2, 4);
            addCrusher(new ItemStack(Items.PUMPKIN_SEEDS), 1, 2);
            addCrusher(new ItemStack(Items.MELON_SEEDS), 1, 2);
            addCrusher(new ItemStack(Items.APPLE), 2, 4);
            addCrusher(new ItemStack(Items.BREAD), 2, 4);
            addCrusher(new ItemStack(Items.POTATO), 2, 4);
            addCrusher(new ItemStack(Items.CARROT), 2, 4);
            addCrusher(new ItemStack(Items.ROTTEN_FLESH), 1, 2);
            addCrusher(new ItemStack(Items.MELON), 3, 4);
            addCrusher(new ItemStack(Blocks.PUMPKIN), 4, 6);
            addCrusher(new ItemStack(Items.BAKED_POTATO), 2, 4);
            addCrusher(new ItemStack(Items.POISONOUS_POTATO), 2, 4);
            addCrusher(new ItemStack(Items.BEETROOT), 2, 4);
            addCrusher(new ItemStack(Items.BEETROOT_SEEDS), 1, 2);
            addCrusher(new ItemStack(Blocks.CACTUS), 1, 2);
        }
        if (MachineType.CHEMICAL_INJECTION_CHAMBER.isEnabled()) {
            add(Recipe.CHEMICAL_INJECTION_CHAMBER, new InjectionRecipe(new ItemStack(MekanismItems.Yeast), MekanismFluids.Molasse,
                  new ItemStack(MekanismItems.Yeast, 3)), null);
        }
        if (MachineType.METALLURGIC_INFUSER.isEnabled()) {
            add(Recipe.METALLURGIC_INFUSER, new MetallurgicInfuserRecipe(new InfusionInput(InfuseRegistry.get("FUNGI"), 10, new ItemStack(Items.SUGAR)),
                  new ItemStack(MekanismItems.Yeast)), null);
        }
        if (MachineType.CHEMICAL_OXIDIZER.isEnabled()) {
            add(Recipe.CHEMICAL_OXIDIZER, new OxidationRecipe(new ItemStack(MekanismItems.BioFuel), new GasStack(MekanismFluids.Biomass, 75)), null);
        }
        add(Recipe.THERMAL_EVAPORATION_PLANT, new ThermalEvaporationRecipe(new FluidStack(MekanismFluids.Bioethanol.getFluid(), 5),
              new FluidStack(MekanismFluids.Ethene.getFluid(), 1)), null);
        if (MachineType.PRESSURIZED_REACTION_CHAMBER.isEnabled()) {
            add(Recipe.PRESSURIZED_REACTION_CHAMBER, new PressurizedRecipe(new ItemStack(MekanismItems.Yeast), new FluidStack(FluidRegistry.WATER, 200),
                  new GasStack(MekanismFluids.Biomass, 150), new ItemStack(MekanismItems.Substrate), new GasStack(MekanismFluids.Bioethanol, 50), 100, 50), null);
            add(Recipe.PRESSURIZED_REACTION_CHAMBER, null, new PressurizedRecipe(new ItemStack(MekanismItems.BioFuel, 2), new FluidStack(FluidRegistry.WATER, 10),
                  new GasStack(MekanismFluids.Hydrogen, 100), new ItemStack(MekanismItems.Substrate), new GasStack(MekanismFluids.Ethene, 100), 0, 100));
        }
    }

    public static void addCrusher(ItemStack input, int reworkedYield, int legacyYield) {
        add(Recipe.CRUSHER, new CrusherRecipe(input, new ItemStack(MekanismItems.BioFuel, reworkedYield)),
              new CrusherRecipe(input, new ItemStack(MekanismItems.BioFuel, legacyYield)));
    }

    // Only one variant is installed in the normal recipe map. Scripted replacements keep ownership of their input.
    private static <I extends MachineInput<I>, O extends MachineOutput<O>, R extends MachineRecipe<I, O, R>>
    void add(Recipe<I, O, R> type, @Nullable R reworked, @Nullable R legacy) {
        List<MachineRecipe<?, ?, ?>> recipes = variants.computeIfAbsent(type, ignored -> new ArrayList<>());
        if (reworked != null) {
            recipes.add(reworked);
        }
        if (legacy != null) {
            recipes.add(legacy);
        }
        R selected = isReworked() ? reworked : legacy;
        if (selected != null) {
            type.put(selected);
        }
        I input = (reworked != null ? reworked : legacy).getInput();
        switches.add((previousMode, nextMode) -> {
            R previous = previousMode ? reworked : legacy;
            if (type.get().get(input) == previous) {
                R next = nextMode ? reworked : legacy;
                if (next == null) {
                    type.get().remove(input);
                } else {
                    type.put(next);
                }
            }
        });
    }

    public static <I extends MachineInput<I>, O extends MachineOutput<O>, R extends MachineRecipe<I, O, R>>
    List<R> getVariants(Recipe<I, O, R> type) {
        List<R> result = new ArrayList<>();
        for (MachineRecipe<?, ?, ?> recipe : variants.getOrDefault(type, Collections.emptyList())) {
            result.add(type.getRecipeClass().cast(recipe));
        }
        return result;
    }

    /** Restore the startup recipes on disconnect and adopt the connected server's recipes on login. */
    public static boolean syncClientMode() {
        boolean next = MekanismConfig.current() == MekanismConfig.local() ? localMode : MekanismConfig.current().mekce.reworkedBiofuel.val();
        if (!initialized || next == activeMode) {
            return false;
        }
        switches.forEach(change -> change.accept(activeMode, next));
        activeMode = next;
        return true;
    }
}
