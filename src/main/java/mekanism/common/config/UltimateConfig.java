package mekanism.common.config;

import mekanism.common.config.options.BooleanOption;
import mekanism.common.config.options.DoubleOption;
import mekanism.common.config.options.IntOption;

public class UltimateConfig extends BaseConfig {

    public final BooleanOption factoryEnabled = new BooleanOption(this, "ultimate", "FactoryEnabled", true,
          "Whether Ultimate Factories are enabled.").setRequiresGameRestart(true);

    public final BooleanOption allowTierInstallerUpgrade = new BooleanOption(this, "ultimate", "AllowTierInstallerUpgrade", true,
          "Whether an Ultimate Tier Installer can upgrade an Elite Factory.");

    public final DoubleOption factoryUsageMultiplier = new DoubleOption(this, "ultimate", "FactoryUsageMultiplier", 1D,
          "Multiplier applied to the base machine energy usage for Ultimate Factories.", 0D, Double.MAX_VALUE);

    public final IntOption factoryEnergyStorageTicks = new IntOption(this, "ultimate", "FactoryEnergyStorageTicks", 400,
          "Number of operation ticks worth of energy stored per Ultimate Factory process.", 1, Integer.MAX_VALUE);

    public final BooleanOption enableFactoryRecipes = new BooleanOption(this, "ultimate", "EnableFactoryRecipes", true,
          "Whether crafting recipes for Ultimate Factories are enabled.").setRequiresGameRestart(true);
    public final BooleanOption enableSawingFactoryRecipes = new BooleanOption(this, "recipes", "EnableSawingFactoryRecipes", true,
          "Enable crafting recipes for all Sawing Factory tiers.").setRequiresGameRestart(true);

    public final BooleanOption allowDimensionalStabilizerChunkloading = new BooleanOption(this, "machines",
          "AllowDimensionalStabilizerChunkloading", true, "Allow Dimensional Stabilizers to keep selected chunks loaded.");

    public final BooleanOption enableDimensionalStabilizerRecipe = new BooleanOption(this, "recipes", "EnableDimensionalStabilizerRecipe",
          true, "Enable the Dimensional Stabilizer crafting recipe.").setRequiresGameRestart(true);

    public final DoubleOption dimensionalStabilizerEnergyPerChunk = new DoubleOption(this, "usage", "DimensionalStabilizerEnergyPerChunk",
          5_000D, "Energy used per tick for each loaded chunk.", 0D, Double.MAX_VALUE);

    public final IntOption dimensionalStabilizerEnergyStorageTicks = new IntOption(this, "usage", "DimensionalStabilizerEnergyStorageTicks",
          400, "Energy buffer duration in ticks when all 25 chunks are selected.", 1, Integer.MAX_VALUE);

    public double getDimensionalStabilizerMaxEnergy() {
        return Math.max(1D, dimensionalStabilizerEnergyPerChunk.val()) * 25 * dimensionalStabilizerEnergyStorageTicks.val();
    }
}
