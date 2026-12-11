package mekanism.common.util;

import com.google.common.primitives.Ints;
import mekanism.api.MekanismConfig.mekce;
import mekanism.api.MekanismConfig.usage;

public final class TeleporterUtils {
    private TeleporterUtils() {
    }

    public static boolean canTeleportBetween(int origin, int destination) {
        if (origin == destination) {
            return true;
        }
        if (!mekce.allowInterdimensionalTeleportation) {
            return false;
        }
        return !mekce.enableTeleporterDimensionWhitelist
                || (mekce.teleporterDimensionWhitelist.contains(origin) && mekce.teleporterDimensionWhitelist.contains(destination));
    }

    public static int calculateEnergyCost(double distance, int origin, int destination) {
        int blocks = (int) distance;
        long cost = (long) blocks * mekce.teleporterBasePowerCost / 100;
        if (origin != destination) {
            cost += usage.teleporterDimensionPenalty;
        }
        return Ints.saturatedCast(cost);
    }
}
