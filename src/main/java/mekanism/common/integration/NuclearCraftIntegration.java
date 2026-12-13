package mekanism.common.integration;

import cpw.mods.fml.common.registry.GameRegistry;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;

/** NuclearCraft 1.9g stores the same amount in one fusion cell as in 1,000 mB of gas. */
public final class NuclearCraftIntegration {
    private NuclearCraftIntegration() {}

    public static void register() {
        registerCells(GameRegistry.findItem("NuclearCraft", "fuel"));
    }

    static void registerCells(Item fuel) {
        if (fuel == null) {
            return;
        }
        ItemStack empty = new ItemStack(fuel, 1, 33);
        if (!"emptyCell".equals(empty.getUnlocalizedName())) {
            return;
        }
        registerCell(empty, 36, "HCell", "hydrogen");
        registerCell(empty, 37, "DCell", "deuterium");
        registerCell(empty, 38, "TCell", "tritium");
    }

    private static void registerCell(ItemStack empty, int meta, String name, String gasName) {
        Gas gas = GasRegistry.getGas(gasName);
        ItemStack full = new ItemStack(empty.getItem(), 1, meta);
        if (gas == null || !gas.hasFluid() || !name.equals(full.getUnlocalizedName())
              || FluidContainerRegistry.isFilledContainer(full)) {
            return;
        }
        FluidStack fluid = new FluidStack(gas.getFluid(), FluidContainerRegistry.BUCKET_VOLUME);
        if (FluidContainerRegistry.fillFluidContainer(fluid, empty) == null) {
            FluidContainerRegistry.registerFluidContainer(fluid, full, empty.copy());
        }
    }
}
