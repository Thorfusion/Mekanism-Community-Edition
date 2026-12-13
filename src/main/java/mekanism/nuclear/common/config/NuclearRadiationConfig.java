package mekanism.nuclear.common.config;

import io.netty.buffer.ByteBuf;
import java.io.File;
import net.minecraftforge.common.config.Configuration;

/** Server-authoritative radiation and Radioactive Waste Barrel settings. */
public final class NuclearRadiationConfig {

    private static final String CATEGORY = "radiation";
    private static final double DEFAULT_NC_SCALE = 0.001D;

    private static boolean radiationEnabled;
    private static boolean useNuclearCraftRadiation;
    private static double nuclearCraftSourceScale;
    private static boolean radioactiveFluidConversion;
    private static int radiationChunkCheckRadius;
    private static double sourceDecayRate;
    private static double targetDecayRate;
    private static double negativeEffectsMinSeverity;
    private static long wasteBarrelCapacity;
    private static int wasteBarrelProcessTicks;
    private static long wasteBarrelDecayAmount;

    static {
        resetDefaults();
    }

    private NuclearRadiationConfig() {
    }

    public static synchronized void load(File file) {
        Configuration config = new Configuration(file);
        config.load();
        load(config);
        if (config.hasChanged()) {
            config.save();
        }
    }

    public static synchronized void load(Configuration config) {
        useNuclearCraftRadiation = config.getBoolean("UseNuclearCraftRadiation", CATEGORY, true,
              "Route releases and readings through NuclearCraft when its radiation system is active. Otherwise use Mekanism.");
        double scale = config.get(CATEGORY, "NuclearCraftSourceScale", DEFAULT_NC_SCALE,
              "NuclearCraft Rad/t added to the source chunk per unit of Mekanism release strength.", 0.000000001D, 1000D).getDouble();
        nuclearCraftSourceScale = Double.isFinite(scale) && scale > 0 ? clamp(scale, 0.000000001D, 1000D) : DEFAULT_NC_SCALE;
        radioactiveFluidConversion = config.get(CATEGORY, "AllowRadioactiveFluidConversion", false,
              "Allow the Rotary Condensentrator to convert nuclear waste, spent nuclear waste, plutonium and polonium. "
                    + "Use the same setting on clients and servers.").setRequiresMcRestart(true).getBoolean();
        radiationEnabled = config.getBoolean("Enabled", CATEGORY, true,
              "Enable environmental radiation and radioactive exposure.");
        radiationChunkCheckRadius = config.getInt("ChunkCheckRadius", CATEGORY, 5, 1, 100,
              "Chunk radius considered when calculating nearby environmental radiation.");
        sourceDecayRate = config.get(CATEGORY, "SourceDecayRate", 0.9995D,
              "Multiplier applied to environmental radiation sources every 20 ticks.", 0, 1).getDouble();
        targetDecayRate = config.get(CATEGORY, "TargetDecayRate", 0.9995D,
              "Multiplier applied to accumulated player radiation every 20 ticks.", 0, 1).getDouble();
        negativeEffectsMinSeverity = config.get(CATEGORY, "NegativeEffectsMinSeverity", 0.1D,
              "Minimum normalized radiation severity that can cause damage and exhaustion.", 0, 1).getDouble();

        wasteBarrelCapacity = NuclearConfigValues.getLong(config, CATEGORY, "WasteBarrelCapacity", 512_000L, 1,
              "Radioactive Waste Barrel capacity in mB.");
        wasteBarrelProcessTicks = config.getInt("WasteBarrelProcessTicks", CATEGORY, 20, 1,
              Integer.MAX_VALUE, "Ticks required for a Radioactive Waste Barrel decay operation.");
        wasteBarrelDecayAmount = NuclearConfigValues.getLong(config, CATEGORY, "WasteBarrelDecayAmount", 1L, 0,
              "Amount in mB removed by each Radioactive Waste Barrel decay operation. Set to zero to disable decay.");
    }

    public static boolean useNuclearCraftRadiation() {
        return radiationEnabled && useNuclearCraftRadiation;
    }

    public static double getNuclearCraftSourceScale() {
        return nuclearCraftSourceScale;
    }

    public static boolean allowsRadioactiveFluidConversion() {
        return radioactiveFluidConversion;
    }

    public static boolean isRadiationEnabled() {
        return radiationEnabled;
    }

    public static int getRadiationChunkCheckRadius() {
        return radiationChunkCheckRadius;
    }

    public static double getSourceDecayRate() {
        return sourceDecayRate;
    }

    public static double getTargetDecayRate() {
        return targetDecayRate;
    }

    public static double getNegativeEffectsMinSeverity() {
        return negativeEffectsMinSeverity;
    }

    public static long getWasteBarrelCapacity() {
        return wasteBarrelCapacity;
    }

    public static int getWasteBarrelProcessTicks() {
        return wasteBarrelProcessTicks;
    }

    public static long getWasteBarrelDecayAmount() {
        return wasteBarrelDecayAmount;
    }

    static void resetDefaults() {
        radiationEnabled = true;
        useNuclearCraftRadiation = true;
        nuclearCraftSourceScale = DEFAULT_NC_SCALE;
        radioactiveFluidConversion = false;
        radiationChunkCheckRadius = 5;
        sourceDecayRate = 0.9995D;
        targetDecayRate = 0.9995D;
        negativeEffectsMinSeverity = 0.1D;
        wasteBarrelCapacity = 512_000L;
        wasteBarrelProcessTicks = 20;
        wasteBarrelDecayAmount = 1;
    }

    public static void write(ByteBuf data) {
        data.writeBoolean(radiationEnabled);
        data.writeInt(radiationChunkCheckRadius);
        data.writeDouble(sourceDecayRate);
        data.writeDouble(targetDecayRate);
        data.writeDouble(negativeEffectsMinSeverity);
        data.writeLong(wasteBarrelCapacity);
        data.writeInt(wasteBarrelProcessTicks);
        data.writeLong(wasteBarrelDecayAmount);
    }

    public static void read(ByteBuf data) {
        radiationEnabled = data.readBoolean();
        radiationChunkCheckRadius = clamp(data.readInt(), 1, 100);
        sourceDecayRate = clamp(data.readDouble(), 0D, 1D);
        targetDecayRate = clamp(data.readDouble(), 0D, 1D);
        negativeEffectsMinSeverity = clamp(data.readDouble(), 0D, 1D);
        wasteBarrelCapacity = Math.max(1L, data.readLong());
        wasteBarrelProcessTicks = Math.max(1, data.readInt());
        wasteBarrelDecayAmount = Math.max(0L, data.readLong());
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Double.isNaN(value) ? minimum
              : Math.max(minimum, Math.min(maximum, value));
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
