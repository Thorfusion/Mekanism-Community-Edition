package mekanism.common;

import mekanism.api.gas.GasNetwork;
import mekanism.common.multipart.PartPressurizedTube;
import mekanism.common.multipart.PartUniversalCable;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TransmitterStorageTest {
    @Test
    public void mixedTubesCanSaveEveryUnitAtAnyFillLevel() {
        GasNetwork network = new GasNetwork();
        PartPressurizedTube[] tubes = {
            new PartPressurizedTube(Tier.TubeTier.BASIC),
            new PartPressurizedTube(Tier.TubeTier.ADVANCED),
            new PartPressurizedTube(Tier.TubeTier.BASIC)
        };
        int capacity = 0;
        for (PartPressurizedTube tube : tubes) {
            network.transmitters.add(tube.getTransmitter());
            capacity += tube.getCapacity();
            assertEquals(tube.getCapacity(), tube.buffer.getMaxGas());
        }
        assertEquals(capacity, network.getCapacity());
        for (int stored = 0; stored <= capacity; stored++) {
            int saved = 0;
            for (PartPressurizedTube tube : tubes) {
                int share = network.getSaveShare(tube.getTransmitter(), stored);
                assertTrue(share >= 0 && share <= tube.getCapacity());
                saved += share;
            }
            assertEquals(stored, saved);
        }
    }

    @Test
    public void mixedCableSplitCanRetainEnergyAboveTheNewInputLimit() {
        EnergyNetwork network = new EnergyNetwork();
        PartUniversalCable basic = new PartUniversalCable(Tier.CableTier.BASIC);
        PartUniversalCable advanced = new PartUniversalCable(Tier.CableTier.ADVANCED);
        network.transmitters.add(basic.getTransmitter());
        network.transmitters.add(advanced.getTransmitter());
        network.updateCapacity();
        network.buffer.amount = network.getCapacityAsDouble() + 100;
        double before = network.buffer.amount;
        network.clampBuffer();
        assertEquals(before, network.buffer.amount, 0);
        double basicShare = network.getSaveShare(basic.getCapacity());
        double advancedShare = network.getSaveShare(advanced.getCapacity());
        assertTrue(basicShare <= basic.getCapacity() && advancedShare <= advanced.getCapacity());
        assertEquals(before, basicShare + advancedShare, 1e-9);
    }
}
