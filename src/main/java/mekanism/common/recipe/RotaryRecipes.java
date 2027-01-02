package mekanism.common.recipe;

import java.util.Set;
import java.util.TreeSet;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.GasTank;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Extra Forge fluids are opt-in. A gaseous flag alone does not make a fluid a Mekanism gas. */
public final class RotaryRecipes {
    private static final Logger LOGGER = LogManager.getLogger("Mekanism");
    private static final Set<String> additionalFluids = new TreeSet<>();
    private static int baseRate = 1;

    private RotaryRecipes() {
    }

    public static void load(Configuration config) {
        baseRate = config.getInt("RotaryCondensentratorBaseRate", "mekce", 1, 1, 10000,
              "mB converted per tick before speed upgrades. Each mB still costs energy.");
        String[] names = config.get("mekce", "AdditionalRotaryFluids", new String[0],
              "Forge fluid registry names to expose as gases, one per line. Use the same list on server and clients.")
              .setRequiresMcRestart(true).getStringList();
        for (String name : names) {
            addFluid(name);
        }
    }

    public static int getRate(int speedUpgrades) {
        return baseRate << speedUpgrades;
    }

    public static void addFluid(String name) {
        if (name != null && !name.trim().isEmpty()) {
            additionalFluids.add(name.trim());
        }
    }

    /** Append in stable order after the modules have assigned their gas IDs. */
    public static void registerAdditionalGases() {
        for (String name : additionalFluids) {
            Fluid fluid = FluidRegistry.getFluid(name);
            if (fluid == null || fluid.getStill() == null) {
                LOGGER.warn("Skipping unavailable Rotary Condensentrator fluid '{}'", name);
            } else if (GasRegistry.getGas(fluid) == null) {
                if (GasRegistry.containsGas(name) || GasRegistry.getRegisteredGasses().stream().anyMatch(g -> g.isFluid(fluid))) {
                    LOGGER.warn("Skipping conflicting Rotary Condensentrator fluid '{}'", name);
                } else {
                    GasRegistry.register(new Gas(fluid));
                }
            }
        }
    }

    /** Move only what the destination accepted. The return value is the number of mB to charge for. */
    public static int convert(GasTank gases, FluidTank fluids, boolean toFluid, int limit) {
        if (limit <= 0) {
            return 0;
        }
        if (toFluid) {
            Gas gas = gases.getGasType();
            if (gas == null || !gas.hasFluid()) {
                return 0;
            }
            int moved = fluids.fill(new FluidStack(gas.getFluid(), Math.min(limit, gases.getStored())), true);
            if (moved > 0) {
                gases.draw(moved, true);
            }
            return moved;
        }
        Gas gas = gasFor(fluids.getFluid());
        if (gas == null) {
            return 0;
        }
        int moved = gases.receive(new GasStack(gas, Math.min(limit, fluids.getFluidAmount())), true);
        if (moved > 0) {
            fluids.drain(moved, true);
        }
        return moved;
    }

    public static Gas gasFor(FluidStack fluid) {
        // A GasStack cannot round-trip fluid-specific NBT.
        return fluid == null || fluid.tag != null && !fluid.tag.isEmpty() ? null : GasRegistry.getGas(fluid.getFluid());
    }
}
