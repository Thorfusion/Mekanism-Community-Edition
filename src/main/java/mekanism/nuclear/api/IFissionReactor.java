package mekanism.nuclear.api;

/**
 * Implemented by fission ports and logic adapters. Query on the server thread.
 * Reading a disconnected port never loads its controller chunk.
 */
public interface IFissionReactor {
    /** Take one immutable snapshot per poll. Check isFormed before using it. */
    Status getStatus();

    /** Current mode of this connection, independent of reactor formation. */
    String getModeName();

    /**
     * Stored amounts and capacities are in mB. Burn and boil rates are in mB/t.
     * Temperature is in K, environmental loss in K/t and damage in percent.
     */
    interface Status {
        /** False also covers missing or unloaded controllers. */
        boolean isFormed();
        boolean isActive();
        boolean isForceDisabled();

        long getFuel();
        long getFuelCapacity();
        long getWaste();
        long getWasteCapacity();
        long getCoolant();
        long getCoolantCapacity();
        String getCoolantName();
        long getHeatedCoolant();
        long getHeatedCoolantCapacity();
        String getHeatedCoolantName();

        double getTemperature();
        double getDamage();
        double getBurnRate();
        double getLastBurnRate();
        double getMaxBurnRate();
        long getLastBoilRate();
        double getBoilEfficiency();
        double getEnvironmentLoss();

        int getWidth();
        int getHeight();
        int getLength();
        int getFuelAssemblies();
        int getControlRods();
    }
}
