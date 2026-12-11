package mekanism.common.frequency;

import it.unimi.dsi.fastutil.ints.IntArraySet;
import java.util.Collections;
import mekanism.api.Coord4D;
import mekanism.common.config.MEKCEConfig;
import mekanism.common.config.MekanismConfig;
import net.minecraft.init.Bootstrap;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.DummyModContainer;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModMetadata;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class TeleporterRoutingTest {
    private MEKCEConfig previous;
    private MEKCEConfig config;
    private final Frequency frequency = new Frequency("ships", null);
    private final Coord4D overworld = new Coord4D(0, 64, 0, 0);
    private final Coord4D nether = new Coord4D(20, 64, 0, -1);
    private final Coord4D modded = new Coord4D(1, 64, 0, 42);

    @BeforeClass
    public static void bootstrap() {
        Bootstrap.register();
        ModMetadata metadata = new ModMetadata();
        metadata.modId = "mekanism";
        Loader.instance().setupTestHarness(new DummyModContainer(metadata));
    }

    @Before
    public void useDefaultConfig() {
        previous = MekanismConfig.local().mekce;
        config = new MEKCEConfig();
        MekanismConfig.local().mekce = config;
    }

    @After
    public void restoreConfig() {
        MekanismConfig.local().mekce = previous;
    }

    @Test
    public void prefilledListIsInactiveByDefaultAndAppliesInBothDirectionsWhenEnabled() {
        Configuration file = new Configuration();
        config.load(file);
        assertArrayEquals(new int[]{0, -1}, file.getCategory("mekce").get("TeleporterDimensionWhitelist").getIntList());
        assertTrue(config.allowInterdimensionalTeleportation.val());
        assertFalse(config.enableTeleporterDimensionWhitelist.val());
        Collections.addAll(frequency.activeCoords, overworld, nether, modded);
        assertEquals(modded, frequency.getClosestCoords(overworld));

        file.getCategory("mekce").get("EnableTeleporterDimensionWhitelist").set(true);
        config.load(file);
        assertEquals(nether, frequency.getClosestCoords(overworld));
        assertEquals(overworld, frequency.getClosestCoords(nether));
        assertNull(frequency.getClosestCoords(modded));

        config.teleporterDimensionWhitelist.set(new IntArraySet(new int[]{0, 42}));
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

        config.enableTeleporterDimensionWhitelist.set(true);
        config.teleporterDimensionWhitelist.val().clear();
        assertEquals(local, frequency.getClosestCoords(modded));
        assertNull(frequency.getClosestCoords(overworld));

        config.teleporterDimensionWhitelist.set(new IntArraySet(new int[]{0, -1}));
        config.allowInterdimensionalTeleportation.set(false);
        assertNull(frequency.getClosestCoords(overworld));
        assertEquals(local, frequency.getClosestCoords(modded));
        config.enableTeleporterDimensionWhitelist.set(false);
        assertNull(frequency.getClosestCoords(overworld));
    }
}
