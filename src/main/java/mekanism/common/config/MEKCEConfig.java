package mekanism.common.config;

import mekanism.common.block.states.BlockStateMachine.MachineType;
import mekanism.common.config.options.BooleanOption;
import mekanism.common.config.options.DoubleOption;
import mekanism.common.config.options.EnumOption;
import mekanism.common.config.options.IntOption;
import mekanism.common.tier.BaseTier;
import mekanism.common.tier.GasTankTier;
import mekanism.common.util.UnitDisplayUtils.EnergyType;
import mekanism.common.util.UnitDisplayUtils.TempType;

import java.util.EnumMap;


public class MEKCEConfig extends BaseConfig {

    public final BooleanOption reworkedBiofuel = new BooleanOption(this, "mekce", "ReworkedBiofuel", true,
          "Use yeast fermentation, BioGas and ethanol for biofuel. Disable for the direct Bio Fuel and ethylene recipes.")
          .setRequiresGameRestart(true);

    public final BooleanOption EnableDiamondCompat = new BooleanOption(this, "mekce", "EnableDiamondCompat", true,
            "Allows oredict'ed diamonds to be used in the enrichment chamber, like synthetic diamonds.");

    public final BooleanOption EnablePoorOresCompat = new BooleanOption(this, "mekce", "EnablePoorOresCompat", true,
            "Allows poor ores from railcraft to be used in the purification chamber and gives one clump ie one ingot.");

    public final BooleanOption EnableQuartzCompat = new BooleanOption(this, "mekce", "EnableQuartzCompat", true,
            "Allows quartz dust to be enriched into quartz Also allows quartz ore to be enriched into quartz dust");

    public final BooleanOption EnableSiliconCompat = new BooleanOption(this, "mekce", "EnableSiliconCompat", true,
            "When a mod that adds silicon (galacticraft, enderio, projectred and ae2) is detected, recipe for control circuit is changed from using iron to silicon in the metalurgic infuser");

    public final BooleanOption EnableNewSortAlgorithm = new BooleanOption(this, "mekce", "EnableNewSortAlgorithm", true,
            "Enables the new sorting algorithm on factories, you might need to replace the placed machine for the new code to work correctly, option is here to resolve any compat issues a modpack might have");

    //public final BooleanOption enableBoPProgression = new BooleanOption(this, "mekce", "enableBoPProgression", true,
    //        "when true and biome's o plenty is installed atomic alloy is made by using ender instead of obsidian");

    public final BooleanOption singleUseCardboardBoxes = new BooleanOption(this, "mekce", "EnableSingleUseCardboxes", true,
          "Consume the Cardboard Box when unpacking a block.");

    public final IntOption ic2SinkTier = new IntOption(this, "mekce", "IC2SinkTier", 4,
          "IC2 energy tier accepted by machines.", 1, 4);

    public final IntOption ic2SourceTier = new IntOption(this, "mekce", "IC2SourceTier", 4,
          "IC2 energy tier supplied by generators.", 1, 4);

    public final BooleanOption accurateHeavyWater = new BooleanOption(this, "mekce", "AccurateHeavyWater", true,
          "Collect heavy water with a filtered Electrolytic Separator. Disable to collect it with a filtered Electric Pump.").setRequiresWorldRestart(true);

    public final IntOption heavyWaterChance = new IntOption(this, "mekce", "AccurateHeavyWaterGen", 5,
          "One in this many water electrolysis operations captures 1 mB of heavy water with a Filter Upgrade.", 1, Integer.MAX_VALUE);
}