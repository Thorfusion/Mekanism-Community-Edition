package mekanism.api.transmitters;

import mekanism.common.transmitters.TransmitterImpl;
import mekanism.common.transmitters.grid.FluidNetwork;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class IntegerBufferNetworkTest {

    @Test
    public void mixedCapacitiesSaveProportionallyWithoutLosingRemainders() {
        FluidNetwork network = new FluidNetwork();
        Pipe basic = new Pipe(1_000);
        Pipe advanced = new Pipe(4_000);
        network.addTransmitter(basic);
        network.addTransmitter(advanced);
        network.updateCapacity();

        assertEquals(5_000, network.getCapacity());
        assertEquals(250, network.getSaveShare(basic, 1_250));
        assertEquals(1_000, network.getSaveShare(advanced, 1_250));
        for (int stored = 0; stored <= network.getCapacity(); stored++) {
            int basicShare = network.getSaveShare(basic, stored);
            int advancedShare = network.getSaveShare(advanced, stored);
            assertTrue(basicShare >= stored / 5 && basicShare <= (stored + 4) / 5);
            assertTrue(advancedShare >= 0 && advancedShare <= advanced.getCapacity());
            assertEquals(stored, basicShare + advancedShare);
        }
    }

    @Test
    public void nearFullLargeBuffersPreserveTheLastUnit() {
        FluidNetwork network = new FluidNetwork();
        Pipe first = new Pipe(1_000_000_000);
        Pipe second = new Pipe(1_000_000_000);
        network.addTransmitter(first);
        network.addTransmitter(second);
        network.updateCapacity();

        int stored = 1_999_999_999;
        int firstShare = network.getSaveShare(first, stored);
        int secondShare = network.getSaveShare(second, stored);
        assertEquals(999_999_999, Math.min(firstShare, secondShare));
        assertEquals(1_000_000_000, Math.max(firstShare, secondShare));
        assertEquals(stored, firstShare + secondShare);
    }

    @Test
    public void recalculatingMembershipDiscardsRemovedMembersAndReweightsSurvivors() {
        FluidNetwork network = new FluidNetwork();
        Pipe small = new Pipe(100);
        Pipe removed = new Pipe(300);
        Pipe replacement = new Pipe(700);
        network.updateCapacity();
        assertEquals(0, network.getCapacity());
        assertEquals(0, network.getSaveShare(small, 80));

        network.addTransmitter(small);
        network.addTransmitter(removed);
        network.updateCapacity();
        assertEquals(20, network.getSaveShare(small, 80));
        assertEquals(60, network.getSaveShare(removed, 80));

        network.removeTransmitter(removed);
        network.addTransmitter(replacement);
        network.updateCapacity();
        assertEquals(800, network.getCapacity());
        assertEquals(0, network.getSaveShare(removed, 80));
        assertEquals(10, network.getSaveShare(small, 80));
        assertEquals(70, network.getSaveShare(replacement, 80));
    }

    private static final class Pipe extends TransmitterImpl<IFluidHandler, FluidNetwork, FluidStack> {

        private final int capacity;

        Pipe(int capacity) {
            super(null);
            this.capacity = capacity;
        }

        @Override
        public int getCapacity() {
            return capacity;
        }
    }
}
