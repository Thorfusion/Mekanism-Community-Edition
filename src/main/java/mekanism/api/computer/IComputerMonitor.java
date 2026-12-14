package mekanism.api.computer;

/**
 * Read-only, zero-argument computer methods. Each call reads the current server value.
 * Share one immutable method table between all tiles of the same type.
 */
public interface IComputerMonitor extends IComputerPeripheral {
    ComputerMethods<?> getComputerMethods();

    @Override
    default String getComputerName() {
        return getComputerMethods().getName();
    }

    @Override
    default String[] getMethods() {
        return getComputerMethods().getNames();
    }

    @Override
    default Object[] invoke(int method, Object[] arguments) throws NoSuchMethodException {
        return new Object[]{getComputerMethods().read(this, method)};
    }

    @Override
    default Object[] invoke(String method, Object... arguments) throws NoSuchMethodException {
        return new Object[]{getComputerMethods().read(this, method)};
    }
}
