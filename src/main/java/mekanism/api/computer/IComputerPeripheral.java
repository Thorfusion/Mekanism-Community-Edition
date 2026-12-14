package mekanism.api.computer;

import java.util.Arrays;

/**
 * A tile that can be queried without loading a computer mod or implementing an inventory.
 * Call on the logical server thread. Names are case sensitive. An index is local to the
 * current method list. Prefer the named overload from Java.
 */
public interface IComputerPeripheral {
    String getComputerName();

    String[] getMethods();

    Object[] invoke(int method, Object[] arguments) throws NoSuchMethodException;

    /**
     * ComputerCraft calls from a worker thread. Queue them on the server unless a
     * peripheral explicitly permits direct access to the requested method.
     */
    default boolean requiresServerThread(int method) {
        return true;
    }

    default Object[] invoke(String method, Object... arguments) throws NoSuchMethodException {
        int index = Arrays.asList(getMethods()).indexOf(method);
        if (index < 0) {
            throw new NoSuchMethodException(String.valueOf(method));
        }
        return invoke(index, arguments);
    }
}
