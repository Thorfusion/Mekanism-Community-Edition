package mekanism.nuclear.common.tile;

import mekanism.api.computer.ComputerMethods;
import mekanism.api.radiation.RadiationAPI;
import mekanism.nuclear.api.IFissionReactor;
import net.minecraft.tileentity.TileEntity;

/** Both kinds of connection read the current controller, including its unformed fallback. */
final class FissionComputer {
    private FissionComputer() {}

    static <T extends TileEntity & IFissionReactor> ComputerMethods.Builder<T> methods(Class<T> type, String name) {
        return ComputerMethods.builder(type, name)
                .add("isFormed", tile -> tile.getStatus().isFormed())
                .add("isActive", tile -> tile.getStatus().isActive())
                .add("isForceDisabled", tile -> tile.getStatus().isForceDisabled())
                .add("getTemperature", tile -> tile.getStatus().getTemperature())
                .add("getDamage", tile -> tile.getStatus().getDamage())
                .add("getBurnRate", tile -> tile.getStatus().getBurnRate())
                .add("getLastBurnRate", tile -> tile.getStatus().getLastBurnRate())
                .add("getMaxBurnRate", tile -> tile.getStatus().getMaxBurnRate())
                .add("getLastBoilRate", tile -> tile.getStatus().getLastBoilRate())
                .add("getBoilEfficiency", tile -> tile.getStatus().getBoilEfficiency())
                .add("getEnvironmentLoss", tile -> tile.getStatus().getEnvironmentLoss())
                .add("getFuel", tile -> tile.getStatus().getFuel())
                .add("getFuelCapacity", tile -> tile.getStatus().getFuelCapacity())
                .add("getWaste", tile -> tile.getStatus().getWaste())
                .add("getWasteCapacity", tile -> tile.getStatus().getWasteCapacity())
                .add("getCoolant", tile -> tile.getStatus().getCoolant())
                .add("getCoolantCapacity", tile -> tile.getStatus().getCoolantCapacity())
                .add("getCoolantType", tile -> tile.getStatus().getCoolantName())
                .add("getHeatedCoolant", tile -> tile.getStatus().getHeatedCoolant())
                .add("getHeatedCoolantCapacity", tile -> tile.getStatus().getHeatedCoolantCapacity())
                .add("getHeatedCoolantType", tile -> tile.getStatus().getHeatedCoolantName())
                .add("getWidth", tile -> tile.getStatus().getWidth())
                .add("getHeight", tile -> tile.getStatus().getHeight())
                .add("getLength", tile -> tile.getStatus().getLength())
                .add("getFuelAssemblies", tile -> tile.getStatus().getFuelAssemblies())
                .add("getControlRods", tile -> tile.getStatus().getControlRods())
                .add("getRadiationLevel", RadiationAPI::getLevel)
                .add("getRadiationBackend", tile -> RadiationAPI.getBackend().name());
    }
}
