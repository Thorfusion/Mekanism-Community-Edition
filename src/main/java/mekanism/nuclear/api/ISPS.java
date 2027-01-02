package mekanism.nuclear.api;

/** Read-only access to a Supercritical Phase Shifter through a port on the server thread. */
public interface ISPS {
    /** Take one immutable snapshot per poll. No controller chunks are loaded. */
    Status getStatus();

    /** Whether this particular port is configured for output. */
    boolean isOutput();

    /** Chemical stores are in mB, port energy in J and energy usage in J/t. */
    interface Status {
        /** False also covers missing or unloaded controllers. */
        boolean isFormed();
        boolean isController();
        long getPolonium();
        long getPoloniumCapacity();
        long getAntimatter();
        long getAntimatterCapacity();
        int getCoils();
        long getEnergyUsage();
        /** Polonium consumed in the last tick, in mB. */
        double getProcessedThisTick();
        /** Antimatter production rate in mB/t. */
        double getProcessRate();
        /** Fraction of the next unit completed. */
        double getProgress();
        long getPortEnergy();
        long getPortEnergyCapacity();
    }
}
