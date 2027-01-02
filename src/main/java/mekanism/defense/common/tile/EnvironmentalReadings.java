package defense.common.tile;

import java.util.Arrays;
import mekanism.api.computer.ComputerMethods;
import mekanism.api.radiation.RadiationAPI;
import mekanism.common.tile.TileEntityElectricBlock;

/** Additional, read-only data for existing DefenseTech peripherals. */
final class EnvironmentalReadings {
    static final ComputerMethods<TileEntityElectricBlock> METHODS =
          ComputerMethods.powered(TileEntityElectricBlock.class, "environment")
                .add("getRadiationLevel", RadiationAPI::getLevel)
                .add("getRadiationBackend", tile -> RadiationAPI.getBackend().name())
                .build();

    private EnvironmentalReadings() {}

    static String[] appendTo(String[] existing) {
        String[] extra = METHODS.getNames();
        String[] combined = Arrays.copyOf(existing, existing.length + extra.length);
        System.arraycopy(extra, 0, combined, existing.length, extra.length);
        return combined;
    }
}
