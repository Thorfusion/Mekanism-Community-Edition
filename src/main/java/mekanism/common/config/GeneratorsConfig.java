package mekanism.common.config;

import io.netty.buffer.ByteBuf;
import mekanism.common.config.options.BooleanOption;
import mekanism.common.config.options.DoubleOption;
import mekanism.common.config.options.IntOption;
import mekanism.common.config.options.IntSetOption;
import mekanism.generators.common.FusionReactor;
import mekanism.generators.common.block.states.BlockStateGenerator.GeneratorType;
import net.minecraftforge.common.config.Configuration;

/**
 * Created by Thiakil on 15/03/2019.
 */
public class GeneratorsConfig extends BaseConfig {

    public static final double DEFAULT_FUSION_ENERGY_EFFICIENCY = 0.005D;
    public static final double DEFAULT_FUSION_STEAM_EFFICIENCY = 0.005D;

    // The released config packet is positional. Send newer generator options after all modules.
    private final BaseConfig additionalOptions = new BaseConfig() {};

    private final BaseConfig upgradeOptions = new BaseConfig() {};
    public final BooleanOption enableGeneratorUpgrades = new BooleanOption(upgradeOptions, "mekce_generation", "EnableGeneratorUpgrades", true,
          "Allow upgrades in generators. When disabled, installed upgrades have no effect and can still be removed.");
    public final IntOption generatorUpgradeModifier = new IntOption(upgradeOptions, "mekce_generation", "GeneratorUpgradeModifier", 10,
          "Maximum generator output and storage multiplier at eight upgrades. Speed upgrades also increase fuel use. Set to 1 for no bonus.", 1, Integer.MAX_VALUE);

    public final DoubleOption advancedSolarGeneration = new DoubleOption(this, "generation", "AdvancedSolarGeneration", 300D,
          "Peak output for the Advanced Solar Generator. Note: It can go higher than this value in some extreme environments.");

    public final DoubleOption bioGeneration = new DoubleOption(this, "generation", "BioGeneration", 100D,
          "Amount of energy in Joules the Bio Generator produces per tick.");

    public final IntOption biogasDuration = new IntOption(additionalOptions, "generation", "BiogasDuration", 1,
          "Extra generation ticks per mB of BioGas after the initial tick.", 0, Integer.MAX_VALUE - 1);

    public final IntOption ethanolDuration = new IntOption(additionalOptions, "generation", "EthanolDuration", 2,
          "Extra generation ticks per mB of ethanol after the initial tick.", 0, Integer.MAX_VALUE - 1);

    public final DoubleOption ethanolMultiplier = new DoubleOption(additionalOptions, "generation", "EthanolMultiplier", 3D,
          "Multiplier for Bio-Generator energy production while burning ethanol.", 0D, Double.MAX_VALUE);

    public final DoubleOption heatGeneration = new DoubleOption(this, "generation", "HeatGeneration", 150D,
          "Amount of energy in Joules the Heat Generator produces per tick. (heatGenerationLava * heatGenerationLava) + heatGenerationNether");

    public final DoubleOption heatGenerationLava = new DoubleOption(this, "generation", "HeatGenerationLava", 5D,
          "Multiplier of effectiveness of Lava in the Heat Generator.");

    public final DoubleOption heatGenerationNether = new DoubleOption(this, "generation", "HeatGenerationNether", 100D,
          "Add this amount of Joules to the energy produced by a heat generator if it is in the Nether.");

    public final DoubleOption solarGeneration = new DoubleOption(this, "generation", "SolarGeneration", 50D,
          "Peak output for the Solar Generator. Note: It can go higher than this value in some extreme environments.");

    public final IntOption turbineBladesPerCoil = new IntOption(this, "generation", "TurbineBladesPerCoil", 4,
          "The number of blades on each turbine coil per blade applied.");

    public final DoubleOption turbineVentGasFlow = new DoubleOption(this, "generation", "TurbineVentGasFlow", 16000D,
          "The rate at which steam is vented into the turbine.");

    public final DoubleOption turbineDisperserGasFlow = new DoubleOption(this, "generation", "TurbineDisperserGasFlow", 640D,
          "The rate at which steam is dispersed into the turbine.");

    public final IntOption condenserRate = new IntOption(this, "generation", "TurbineCondenserFlowRate", 32000,
          "The rate at which steam is condensed in the turbine.");

    public final DoubleOption laserHeatCoefficient = new DoubleOption(additionalOptions, "generation", "laserHeatCoefficient", 1D,
          "Multiplier applied to fusion reactor heating from lasers.", 0, Double.MAX_VALUE);

    public final DoubleOption fusionThermocoupleEfficiency = new DoubleOption(additionalOptions, "generation", "FusionReactorEnergyEfficiency",
          DEFAULT_FUSION_ENERGY_EFFICIENCY, "Fraction of fusion reactor heat dissipated to air converted into energy. Set to 0.05 for legacy Mekanism output.", 0, 1);

    // Sent after the positional module configs so older clients can still read all modules.
    public final DoubleOption fusionSteamTransferEfficiency = new DoubleOption(NULL_OWNER, "generation", "FusionReactorSteamTransferEfficiency",
          DEFAULT_FUSION_STEAM_EFFICIENCY, "Fusion reactor steam production multiplier. Set to 0 to disable steam or 0.1 for legacy Mekanism output.", 0, Double.MAX_VALUE);

    public final DoubleOption energyPerFusionFuel = new DoubleOption(this, "generation", "EnergyPerFusionFuel", 5E6D,
          "Affects the Injection Rate, Max Temp, and Ignition Temp.");

    public final DoubleOption windGenerationMin = new DoubleOption(this, "generation", "WindGenerationMin", 60D,
          "Minimum base generation value of the Wind Generator.");

    public final DoubleOption windGenerationMax = new DoubleOption(this, "generation", "WindGenerationMax", 480D,
          "Maximum base generation value of the Wind Generator.");

    public final IntOption windGenerationMinY = new IntOption(this, "generation", "WindGenerationMinY", 24,
          "The minimum Y value that affects the Wind Generators Power generation.");

    public final IntOption windGenerationMaxY = new IntOption(this, "generation", "WindGenerationMaxY", 255,
          "The maximum Y value that affects the Wind Generators Power generation.");

    public final BooleanOption enableWindmillWhitelist = new BooleanOption(additionalOptions, "generation", "EnableWindmillWhitelist", true,
          "Restrict Wind Generators to the listed dimensions.");

    public final IntSetOption windGenerationDimWhitelist = new IntSetOption(additionalOptions, "generation", "Winddimensionids", new int[]{0},
          "Dimension IDs where Wind Generators may operate when the whitelist is enabled.");

    public final IntSetOption windGenerationDimBlacklist = new IntSetOption(this, "generation", "WindGenerationDimBlacklist", new int[0],
          "The list of dimension ids that the Wind Generator will not generate power in.");

    public TypeConfigManager<GeneratorType> generatorsManager = new TypeConfigManager<>(this, "generators", GeneratorType.class,
          GeneratorType::getGeneratorsForConfig, GeneratorType::getBlockName);

    public boolean canGenerateWind(int dimension) {
        return !windGenerationDimBlacklist.val().contains(dimension)
              && (!enableWindmillWhitelist.val() || windGenerationDimWhitelist.val().contains(dimension));
    }

    @Override
    public void load(Configuration config) {
        super.load(config);
        additionalOptions.load(config);
        fusionSteamTransferEfficiency.load(config);
        validateSteamTransferEfficiency();
        if (MekanismConfig.current().generators == this) {
            applyFusionEfficiencies();
        }
        validate();
    }

    @Override
    public void read(ByteBuf config) {
        super.read(config);
        validate();
    }

    public void loadUpgradeOptions(Configuration config) {
        upgradeOptions.load(config);
        generatorUpgradeModifier.set(Math.max(1, generatorUpgradeModifier.val()));
    }

    public void writeAdditionalOptions(ByteBuf data) {
        additionalOptions.write(data);
        fusionSteamTransferEfficiency.write(data);
        upgradeOptions.write(data);
    }

    public void readAdditionalOptions(ByteBuf data) {
        if (data.isReadable()) {
            additionalOptions.read(data);
        } else {
            enableWindmillWhitelist.set(false);
        }
        readSteamTransferEfficiency(data);
        if (data.isReadable(1 + Integer.BYTES)) {
            upgradeOptions.read(data);
        }
    }

    public void readSteamTransferEfficiency(ByteBuf data) {
        if (data.isReadable(Double.BYTES)) {
            fusionSteamTransferEfficiency.read(data);
            validateSteamTransferEfficiency();
        } else {
            // Servers without this option produce steam at the original 1.12.2 rate.
            fusionSteamTransferEfficiency.set(0.1D);
        }
    }

    private void validateSteamTransferEfficiency() {
        double value = fusionSteamTransferEfficiency.val();
        fusionSteamTransferEfficiency.set(Double.isFinite(value) ? Math.max(0, value) : DEFAULT_FUSION_STEAM_EFFICIENCY);
    }

    void applyFusionEfficiencies() {
        FusionReactor.thermocoupleEfficiency = fusionThermocoupleEfficiency.val();
        FusionReactor.steamTransferEfficiency = fusionSteamTransferEfficiency.val();
    }

    private void validate() {
        //ensure windGenerationMaxY is > windGenerationMinY
        windGenerationMaxY.set(Math.max(windGenerationMinY.val() + 1, windGenerationMaxY.val()));
    }
}
