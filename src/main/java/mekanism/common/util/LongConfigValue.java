package mekanism.common.util;

import java.math.BigDecimal;
import java.util.regex.Pattern;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

/** A nonnegative long property editable in Forge's config GUI, including values above Integer.MAX_VALUE. */
public final class LongConfigValue
{
    private static final BigDecimal MAX_LONG = BigDecimal.valueOf(Long.MAX_VALUE);
    private static final Pattern WHOLE_NUMBER = Pattern.compile("[0-9]{1,19}");

    private LongConfigValue()
    {
    }

    public static long getLong(Configuration config, String category, String key,
          long fallback, long minimum, String comment)
    {
        ConfigCategory group = config.getCategory(category);
        Property previous = group.get(key);
        String existing = previous == null ? Long.toString(fallback) : previous.getString();
        if (previous != null && previous.getType() != Property.Type.STRING)
        {
            // Configuration.get keeps the existing type when reading older INTEGER or DOUBLE entries.
            group.remove(key);
        }
        Property property = config.get(category, key, Long.toString(fallback), comment, Property.Type.STRING);
        property.setValidationPattern(WHOLE_NUMBER);
        long value;
        try
        {
            BigDecimal parsed = new BigDecimal(existing.trim());
            value = parsed.min(MAX_LONG).max(BigDecimal.valueOf(minimum)).longValueExact();
        }
        catch (ArithmeticException | NumberFormatException ex)
        {
            value = fallback;
        }
        String normalized = Long.toString(value);
        if (!normalized.equals(property.getString()))
        {
            property.setValue(normalized);
        }
        return value;
    }
}
