package mekanism.common.integration.computer;

import mekanism.api.computer.IComputerPeripheral;
import net.minecraft.inventory.IInventory;

/** Preserve the inventory-based component names of existing peripherals. */
public interface IComputerIntegration extends IInventory, IComputerPeripheral {
    @Override
    default String getComputerName() {
        return getName();
    }

    String[] getMethods();

    Object[] invoke(int method, Object[] args) throws NoSuchMethodException;
}
