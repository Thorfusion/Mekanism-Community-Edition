package defense.common;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

import net.minecraftforge.common.config.Configuration;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.FMLLog;

/** Settings class for various configuration settings.
 * 
 * @author Calclavia */
public class Settings
{
    /** Configuration file */
    public static final Configuration CONFIGURATION = new Configuration(configFile(Loader.instance().getConfigDir()));

    static File configFile(File directory)
    {
        File previous = new File(directory, "DefenseTech.cfg");
        File current = new File(directory, "mekanism/DefenseTech.cfg");
        if (previous.isFile() && !current.exists())
        {
            try
            {
                Files.createDirectories(current.getParentFile().toPath());
                Files.move(previous.toPath(), current.toPath());
            }
            catch (IOException failure)
            {
                if (!current.isFile())
                {
                    FMLLog.warning("DefenseTech could not move %s to %s. Using the existing configuration: %s",
                            previous, current, failure);
                    return previous;
                }
            }
        }
        return current;
    }

    public static boolean USE_FUEL = true;
    public static boolean LOAD_CHUNKS = true;
    public static int MAX_MISSILE_DISTANCE = 10000;
    public static int ANTIMATTER_SIZE = 55;
    public static int ANTIMATTER_BLOCKS_PER_TICK = 6144;
    public static boolean DESTROY_BEDROCK = true;
    public static int MAX_ROCKET_LAUNCHER_TIER = 1;
    public static int MAX_REDMATTER_LIFESPAN = 3600;
    public static boolean DO_REDMATTER_DESPAWN = true;
    public static boolean GENERATE_SULFUR = true;
    public static boolean CREEPER_DROP_SULFUR = true;
    public static boolean CREEPER_BLOW_UP_IN_FIRE = true;
    public static boolean POLLUTIVE_NUCLEAR = true;
    public static int NUCLEAR_FALLOUT_DAYS = 5;
    public static boolean CREATE_NETHERRACK = true;
    public static double REDUCE_OBSIDIAN_RESISTANCE = 45F;
    public static boolean ENABLE_FLANS_MOD_INTEGRATION = true;

    public static void initiate()
    {
        USE_FUEL = CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Use Fuel", true).getBoolean(true);
        LOAD_CHUNKS = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Allow Chunk Loading", true).getBoolean(true);
        MAX_MISSILE_DISTANCE = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Max Missile Distance", 10000).getInt(10000);
        ANTIMATTER_SIZE = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Antimatter Explosion Size", 55).getInt(55);
        ANTIMATTER_BLOCKS_PER_TICK = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Antimatter Block Checks Per Tick", 6144,
            "Maximum number of positions an antimatter explosion checks per server tick. Lower values reduce tick spikes but make the explosion take longer to finish.", 1, 1000000).getInt();
        DESTROY_BEDROCK = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Antimatter Destroy Bedrock", true).getBoolean(true);
        MAX_ROCKET_LAUNCHER_TIER = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Rocket Launcher Max Missile Tier", 1).getInt(1);
        GENERATE_SULFUR = CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Generate Sulfur Ore", true,
            "Generate DefenseTech sulfur ore in newly generated Overworld chunks.").getBoolean(true);
        MAX_REDMATTER_LIFESPAN = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "RedMatter Life Span in ticks", 3600).getInt(3600);
        DO_REDMATTER_DESPAWN = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "RedMatter despawn", true).getBoolean(true);
        CREEPER_DROP_SULFUR = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Creepers Drop Sulfur", true).getBoolean(true);
        CREEPER_BLOW_UP_IN_FIRE = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Creepers Blow up in Fire", true).getBoolean(true);
        POLLUTIVE_NUCLEAR = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Pollutive Nuclear", true,
            "Allow nuclear explosions to contaminate terrain, affect mobs and weather, and leave environmental radiation when Mekanism Nuclear radiation is enabled.").getBoolean(true);
        NUCLEAR_FALLOUT_DAYS = CONFIGURATION.getInt("Nuclear Fallout Days", Configuration.CATEGORY_GENERAL, 5, 0, Integer.MAX_VALUE,
            "Minecraft days that new fallout stays at full strength before normal radiation decay begins. One day is 24,000 server ticks. Set to 0 for immediate decay. Requires Mekanism Nuclear radiation and Pollutive Nuclear.");
        CREATE_NETHERRACK = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Exothermic Create Netherrack", true).getBoolean(true);
        REDUCE_OBSIDIAN_RESISTANCE = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL, "Reduce Obsidian Resistance", 45F).getDouble(45F);
        ENABLE_FLANS_MOD_INTEGRATION = Settings.CONFIGURATION.get(Configuration.CATEGORY_GENERAL,
            "Enable Flan's Mod Integration", true,
            "Registers DefenseTech aircraft bombs with Flan's Mod and allows radar and anti-ballistic missiles to detect Flan aircraft. This setting must match on the client and server.")
            .setRequiresMcRestart(true).getBoolean(true);
    }
}
