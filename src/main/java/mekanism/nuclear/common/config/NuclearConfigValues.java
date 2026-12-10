package mekanism.nuclear.common.config;

import mekanism.common.util.LongConfigValue;
import net.minecraftforge.common.config.Configuration;

/** Compatibility readers for values Forge's legacy config API does not model directly. */
final class NuclearConfigValues
{
    private NuclearConfigValues()
    {
    }

    static long getLong(Configuration config, String category, String key,
          long fallback, long minimum, String comment)
    {
        return LongConfigValue.getLong(config, category, key, fallback, minimum, comment);
    }
}
