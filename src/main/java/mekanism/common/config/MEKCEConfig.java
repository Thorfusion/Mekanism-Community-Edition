package mekanism.common.config;

import mekanism.common.block.states.BlockStateMachine.MachineType;
import mekanism.common.config.options.BooleanOption;
import mekanism.common.config.options.DoubleOption;
import mekanism.common.config.options.EnumOption;
import mekanism.common.config.options.IntOption;
import mekanism.common.config.options.IntSetOption;
import net.minecraftforge.common.config.Configuration;
import mekanism.common.recipe.RotaryRecipes;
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
          "Use silicon instead of osmium for Basic Control Circuits when ProjectRed, Ender IO, Galacticraft or AE2 supplies silicon.")
          .setRequiresGameRestart(true);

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

    // Local HUD preferences and server-only routing rules stay out of the positional config packet.
    private final BaseConfig localOptions = new BaseConfig() {};

    public final BooleanOption showWailaTanks = new BooleanOption(localOptions, "mekce_client", "ShowWailaTanks", true,
          "Show tank contents and fluid or gas flow rates in Waila.");

    public final BooleanOption showWailaEnergy = new BooleanOption(localOptions, "mekce_client", "ShowWailaEnergy", true,
          "Show stored energy, generator output, cable transfer rates and conductor heat in Waila.");

    public final BooleanOption recipeGaugeLookups = new BooleanOption(localOptions, "mekce_client", "RecipeGaugeLookups", true,
          "Look up recipes and uses in JEI from filled machine gauges.");

    public final BooleanOption allowInterdimensionalTeleportation = new BooleanOption(localOptions, "mekce", "AllowInterdimensionalTeleportation", true,
          "Allow Teleporters and Portable Teleporters to travel between dimensions.");

    public final BooleanOption enableTeleporterDimensionWhitelist = new BooleanOption(localOptions, "mekce", "EnableTeleporterDimensionWhitelist", false,
          "Restrict interdimensional Teleporter travel to the listed dimensions. Travel within a dimension is always allowed.");

    public final IntSetOption teleporterDimensionWhitelist = new IntSetOption(localOptions, "mekce", "TeleporterDimensionWhitelist", new int[]{0, -1},
          "Dimension IDs, one per line. When enabled, both ends of an interdimensional trip must be listed.");

    public boolean canTeleportBetween(int from, int to) {
        return from == to || allowInterdimensionalTeleportation.val() && (!enableTeleporterDimensionWhitelist.val()
              || teleporterDimensionWhitelist.val().contains(from) && teleporterDimensionWhitelist.val().contains(to));
    }

    @Override
    public void load(Configuration config) {
        super.load(config);
        localOptions.load(config);
        RotaryRecipes.load(config);
    }
}
