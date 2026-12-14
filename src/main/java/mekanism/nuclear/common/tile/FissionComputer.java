package mekanism.nuclear.common.tile;

import java.util.function.Function;
import mekanism.api.computer.ComputerMethods;
import mekanism.api.radiation.RadiationAPI;
import mekanism.nuclear.common.content.fission.FissionReactorStatus;
import net.minecraft.tileentity.TileEntity;

/** Both kinds of connection read the current controller, including its unformed fallback. */
final class FissionComputer {
    private FissionComputer() {}

    static <T extends TileEntity> ComputerMethods.Builder<T> methods(Class<T> type, String name,
          Function<T, FissionReactorStatus> status) {
        return ComputerMethods.builder(type, name)
                .add("isFormed", tile -> status.apply(tile).isFormed())
                .add("isActive", tile -> status.apply(tile).isActive())
                .add("isForceDisabled", tile -> status.apply(tile).isForceDisabled())
                .add("getTemperature", tile -> status.apply(tile).getTemperature())
                .add("getDamage", tile -> status.apply(tile).getDamage())
                .add("getBurnRate", tile -> status.apply(tile).getBurnRate())
                .add("getLastBurnRate", tile -> status.apply(tile).getLastBurnRate())
                .add("getMaxBurnRate", tile -> status.apply(tile).getMaxBurnRate())
                .add("getLastBoilRate", tile -> status.apply(tile).getLastBoilRate())
                .add("getBoilEfficiency", tile -> status.apply(tile).getBoilEfficiency())
                .add("getEnvironmentLoss", tile -> status.apply(tile).getEnvironmentLoss())
                .add("getFuel", tile -> status.apply(tile).getFuel())
                .add("getFuelCapacity", tile -> status.apply(tile).getFuelCapacity())
                .add("getWaste", tile -> status.apply(tile).getWaste())
                .add("getWasteCapacity", tile -> status.apply(tile).getWasteCapacity())
                .add("getCoolant", tile -> status.apply(tile).getCoolant())
                .add("getCoolantCapacity", tile -> status.apply(tile).getCoolantCapacity())
                .add("getCoolantType", tile -> status.apply(tile).getCoolantType().name())
                .add("getHeatedCoolant", tile -> status.apply(tile).getHeatedCoolant())
                .add("getHeatedCoolantCapacity", tile -> status.apply(tile).getHeatedCoolantCapacity())
                .add("getHeatedCoolantType", tile -> status.apply(tile).getHeatedCoolantType().name())
                .add("getWidth", tile -> status.apply(tile).getWidth())
                .add("getHeight", tile -> status.apply(tile).getHeight())
                .add("getLength", tile -> status.apply(tile).getLength())
                .add("getFuelAssemblies", tile -> status.apply(tile).getFuelAssemblies())
                .add("getControlRods", tile -> status.apply(tile).getControlRods())
                .add("getRadiationLevel", RadiationAPI::getLevel)
                .add("getRadiationBackend", tile -> RadiationAPI.getBackend().name());
    }
}
