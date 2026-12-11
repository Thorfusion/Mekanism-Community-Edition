package mekanism.api.transmitters;

import java.util.HashMap;
import java.util.Map;

/** Divides a fluid or gas network's integer buffer among its members when they are saved. */
public abstract class IntegerBufferNetwork<A, N extends IntegerBufferNetwork<A, N, B>, B> extends DynamicNetwork<A, N, B> {

    private final Map<IGridTransmitter<A, N, B>, Integer> capacityOffsets = new HashMap<>();

    @Override
    public synchronized void updateCapacity() {
        capacityOffsets.clear();
        doubleCapacity = 0;
        capacity = 0;
        for (IGridTransmitter<A, N, B> member : transmitters) {
            capacityOffsets.put(member, capacity);
            doubleCapacity += member.getCapacity();
            capacity = (int) Math.min(Integer.MAX_VALUE, doubleCapacity);
        }
        updateMeanCapacity();
    }

    public int getSaveShare(IGridTransmitter<A, N, B> member, int stored) {
        int total = getCapacity();
        Integer start = capacityOffsets.get(member);
        if (start == null || total == 0 || stored <= 0) {
            return 0;
        }
        // Adjacent intervals use the same rounded boundary. Every unit belongs to exactly one member.
        long end = Math.min(total, (long) start + member.getCapacity());
        long amount = Math.min(stored, total);
        return (int) (end * amount / total - start * amount / total);
    }
}