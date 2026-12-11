package mekanism.common.frequency;

import com.google.common.collect.ImmutableSet;
import java.util.Collections;
import java.util.Set;
import mekanism.api.Coord4D;
import mekanism.api.MekanismConfig.mekce;
import mekanism.api.MekanismConfig.usage;
import mekanism.common.util.TeleporterUtils;
import org.junit.After;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class TeleporterRoutingTest {
    private final boolean oldTravel = mekce.allowInterdimensionalTeleportation;
    private final boolean oldWhitelistEnabled = mekce.enableTeleporterDimensionWhitelist;
    private final Set<Integer> oldWhitelist = mekce.teleporterDimensionWhitelist;
    private final int oldBaseCost = mekce.teleporterBasePowerCost;
    private final int oldPenalty = usage.teleporterDimensionPenalty;

    private final Frequency frequency = new Frequency("ships", "captain");
    private final Coord4D overworld = new Coord4D(0, 64, 0, 0);
    private final Coord4D nether = new Coord4D(20, 64, 0, -1);
    private final Coord4D modded = new Coord4D(1, 64, 0, 42);

    @After
    public void restoreConfig() {
        mekce.allowInterdimensionalTeleportation = oldTravel;
        mekce.enableTeleporterDimensionWhitelist = oldWhitelistEnabled;
        mekce.teleporterDimensionWhitelist = oldWhitelist;
        mekce.teleporterBasePowerCost = oldBaseCost;
        usage.teleporterDimensionPenalty = oldPenalty;
    }

    @Test
    public void prefilledListIsInactiveByDefaultAndAppliesInBothDirectionsWhenEnabled() {
        assertTrue(mekce.allowInterdimensionalTeleportation);
        assertFalse(mekce.enableTeleporterDimensionWhitelist);
        assertEquals(ImmutableSet.of(0, -1), mekce.teleporterDimensionWhitelist);
        Collections.addAll(frequency.activeCoords, overworld, nether, modded);
        assertEquals(modded, frequency.getClosestCoords(overworld));

        mekce.enableTeleporterDimensionWhitelist = true;
        assertEquals(nether, frequency.getClosestCoords(overworld));
        assertEquals(overworld, frequency.getClosestCoords(nether));
        assertNull(frequency.getClosestCoords(modded));

        mekce.teleporterDimensionWhitelist = ImmutableSet.of(0, 42);
        assertEquals(modded, frequency.getClosestCoords(overworld));
        assertNull(frequency.getClosestCoords(nether));
    }

    @Test
    public void distantCoordinatesDoNotOutrankANearbyPad() {
        Coord4D nearby = new Coord4D(64, 64, 0, 0);
        Coord4D distant = new Coord4D(50_000, 64, 0, 0);
        Collections.addAll(frequency.activeCoords, overworld, distant, nearby);
        assertEquals(nearby, frequency.getClosestCoords(overworld));
    }

    @Test
    public void localPadRemainsPreferredAndUsableUnderEveryRestriction() {
        Coord4D local = new Coord4D(160, 64, 0, 42);
        Collections.addAll(frequency.activeCoords, modded, local, overworld, nether);
        assertEquals(local, frequency.getClosestCoords(modded));

        mekce.enableTeleporterDimensionWhitelist = true;
        mekce.teleporterDimensionWhitelist = ImmutableSet.of();
        assertEquals(local, frequency.getClosestCoords(modded));
        assertNull(frequency.getClosestCoords(overworld));

        mekce.teleporterDimensionWhitelist = ImmutableSet.of(0, -1);
        mekce.allowInterdimensionalTeleportation = false;
        assertNull(frequency.getClosestCoords(overworld));
        assertEquals(local, frequency.getClosestCoords(modded));
        mekce.enableTeleporterDimensionWhitelist = false;
        assertNull(frequency.getClosestCoords(overworld));
    }

    @Test
    public void penaltyOnlyChangesThePriceOfCrossingDimensions() {
        mekce.teleporterBasePowerCost = 2500;
        usage.teleporterDimensionPenalty = 1200;
        assertEquals(250, TeleporterUtils.calculateEnergyCost(10.8, 42, 42));
        assertEquals(1450, TeleporterUtils.calculateEnergyCost(10.8, 42, -1));
        assertEquals(1200, TeleporterUtils.calculateEnergyCost(0, -1, 42));
        usage.teleporterDimensionPenalty = 0;
        assertEquals(250, TeleporterUtils.calculateEnergyCost(10.8, 42, -1));
        assertEquals(Integer.MAX_VALUE, TeleporterUtils.calculateEnergyCost(Integer.MAX_VALUE, 42, -1));
    }
}
