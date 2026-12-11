package mekanism.common.recipe;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;
import mekanism.api.infuse.InfuseRegistry;
import mekanism.api.util.StackUtils;
import mekanism.common.MekanismItems;
import mekanism.common.recipe.RecipeHandler.Recipe;
import mekanism.common.recipe.inputs.InfusionInput;
import mekanism.common.recipe.machines.CrusherRecipe;
import mekanism.common.recipe.machines.InjectionRecipe;
import mekanism.common.recipe.machines.MachineRecipe;
import mekanism.common.recipe.machines.MetallurgicInfuserRecipe;
import mekanism.common.recipe.machines.OxidationRecipe;
import mekanism.common.recipe.machines.PressurizedRecipe;
import mekanism.common.recipe.machines.ThermalEvaporationRecipe;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

/** Only the recipes owned by the biofuel cycle change when a client connects to a differently configured server. */
public final class BiofuelRecipes {
    private static BiofuelRecipes active;
    private static final Set<Item> saplings = new LinkedHashSet<>();
    private final boolean reworked;
    private final Map<Recipe, List<MachineRecipe>> recipes = new EnumMap<>(Recipe.class);

    private BiofuelRecipes(boolean reworked) {
        this.reworked = reworked;
        crop(new ItemStack(Blocks.tallgrass), 1, 4);
        crop(new ItemStack(Items.reeds), 1, 2);
        crop(new ItemStack(Items.wheat_seeds), 1, 2);
        crop(new ItemStack(Items.wheat), 2, 4);
        crop(new ItemStack(Items.pumpkin_seeds), 1, 2);
        crop(new ItemStack(Items.melon_seeds), 1, 2);
        crop(new ItemStack(Items.apple), 2, 4);
        crop(new ItemStack(Items.bread), 2, 4);
        crop(new ItemStack(Items.potato), 2, 4);
        crop(new ItemStack(Items.carrot), 2, 4);
        crop(new ItemStack(Items.rotten_flesh), 1, 2);
        crop(new ItemStack(Items.melon), 3, 4);
        crop(new ItemStack(Blocks.pumpkin), 4, 6);
        crop(new ItemStack(Items.baked_potato), 2, 4);
        crop(new ItemStack(Items.poisonous_potato), 2, 4);
        crop(new ItemStack(Blocks.cactus), 1, 2);
        saplings.forEach(this::sapling);

        if (reworked) {
            add(Recipe.CHEMICAL_OXIDIZER, new OxidationRecipe(new ItemStack(MekanismItems.BioFuel), gas("biomass", 75)));
            add(Recipe.METALLURGIC_INFUSER, new MetallurgicInfuserRecipe(
                  new InfusionInput(InfuseRegistry.get("FUNGI"), 10, new ItemStack(Items.sugar)), new ItemStack(MekanismItems.Yeast)));
            add(Recipe.CHEMICAL_INJECTION_CHAMBER, new InjectionRecipe(new ItemStack(MekanismItems.Yeast), "molasse", new ItemStack(MekanismItems.Yeast, 3)));
            add(Recipe.PRESSURIZED_REACTION_CHAMBER, new PressurizedRecipe(new ItemStack(MekanismItems.Yeast), new FluidStack(FluidRegistry.WATER, 200),
                  gas("biomass", 150), new ItemStack(MekanismItems.Substrate), gas("bioethanol", 50), 100, 50));
            add(Recipe.THERMAL_EVAPORATION_PLANT, new ThermalEvaporationRecipe(FluidRegistry.getFluidStack("bioethanol", 5), FluidRegistry.getFluidStack("ethene", 1)));
        } else {
            add(Recipe.PRESSURIZED_REACTION_CHAMBER, new PressurizedRecipe(new ItemStack(MekanismItems.BioFuel, 2), new FluidStack(FluidRegistry.WATER, 10),
                  gas("hydrogen", 100), new ItemStack(MekanismItems.Substrate), gas("ethene", 100), 0, 100));
        }
    }

    private static GasStack gas(String name, int amount) {
        return new GasStack(GasRegistry.getGas(name), amount);
    }

    private void crop(ItemStack input, int reworkedAmount, int legacyAmount) {
        add(Recipe.CRUSHER, new CrusherRecipe(input, new ItemStack(MekanismItems.BioFuel, reworked ? reworkedAmount : legacyAmount)));
    }

    private void add(Recipe type, MachineRecipe recipe) {
        if (type.get().putIfAbsent(recipe.getInput(), recipe) == null) {
            recipes.computeIfAbsent(type, key -> new ArrayList<>()).add(recipe);
        }
    }

    public static void registerSapling(Item item) {
        if (saplings.add(item) && active != null) {
            active.sapling(item);
        }
    }

    private void sapling(Item item) {
        crop(new ItemStack(item, 1, OreDictionary.WILDCARD_VALUE), 1, 2);
    }

    public static void register(boolean reworked) {
        if (active != null) {
            if (active.reworked == reworked) {
                return;
            }
            active.recipes.forEach((type, entries) -> entries.forEach(recipe -> type.get().remove(recipe.getInput(), recipe)));
        }
        active = new BiofuelRecipes(reworked);
        registerBeetrootInputs();
    }

    public static void registerBeetrootInputs() {
        for (ItemStack beetroot : OreDictionary.getOres("cropBeetroot", false)) {
            active.crop(StackUtils.size(beetroot, 1), 2, 4);
        }
        for (ItemStack seeds : OreDictionary.getOres("seedBeetroot", false)) {
            active.crop(StackUtils.size(seeds, 1), 1, 2);
        }
    }

    public static void sync(boolean reworked) {
        // The initial config is loaded before the gases and infusion types are registered.
        if (active != null) {
            register(reworked);
        }
    }
}
