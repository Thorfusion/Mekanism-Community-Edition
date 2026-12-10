package mekanism.common.config;

import java.io.File;
import javax.annotation.Nullable;
import mekanism.generators.common.MekanismGenerators;
import mekanism.tools.common.MekanismTools;
import net.minecraftforge.fml.common.Loader;

public class MekanismConfig {

    private static MekanismConfig LOCAL = new MekanismConfig();
    private static MekanismConfig SERVER = null;

    /**
     * Current config, for use when querying the config
     *
     * @return when connected to a server, SERVER, otherwise LOCAL.
     */
    public static MekanismConfig current() {
        return SERVER != null ? SERVER : LOCAL;
    }

    /**
     * Local config, mainly for the config GUI
     *
     * @return LOCAL
     */
    public static MekanismConfig local() {
        return LOCAL;
    }

    public static File moduleConfigFile(File suggested, String fileName) {
        File moduleFile = new File(new File(suggested.getParentFile(), "mekanism"), fileName);
        return !moduleFile.exists() && suggested.isFile() ? suggested : moduleFile;
    }

    public static void setSyncedConfig(@Nullable MekanismConfig newConfig) {
        if (newConfig != null) {
            newConfig.client = LOCAL.client;
        }
        SERVER = newConfig;
        if (current().generators != null) {
            current().generators.applySteamTransferEfficiency();
        }
    }

    public GeneralConfig general = new GeneralConfig();
    public MEKCEConfig mekce = new MEKCEConfig();
    public ClientConfig client = new ClientConfig();
    public UsageConfig usage = new UsageConfig();
    public StorageConfig storage = new StorageConfig();

    public GeneratorsConfig generators = Loader.isModLoaded(MekanismGenerators.MODID) ? new GeneratorsConfig() : null;

    public ToolsConfig tools = Loader.isModLoaded(MekanismTools.MODID) ? new ToolsConfig() : null;

    public UltimateConfig ultimate = Loader.isModLoaded("mekanismultimate") ? new UltimateConfig() : null;
}
