package mekanism.api.transmitters;

import java.util.HashMap;
import java.util.Map;

/** A shared integer buffer whose contents must fit in the individual transmitters when saved. */
public abstract class IntegerBufferNetwork<A, N extends IntegerBufferNetwork<A, N>> extends DynamicNetwork<A, N>
{
	private final Map<IGridTransmitter<A, N>, Integer> capacityOffsets = new HashMap<>();

	@Override
	public synchronized void updateCapacity()
	{
		capacityOffsets.clear();
		capacity = 0;
		for(IGridTransmitter<A, N> member : transmitters)
		{
			capacityOffsets.put(member, capacity);
			capacity = (int)Math.min(Integer.MAX_VALUE, (long)capacity + member.getCapacity());
		}
		meanCapacity = transmitters.isEmpty() ? 0 : (double)capacity / transmitters.size();
	}

	@Override
	public int getCapacity()
	{
		if(capacityOffsets.size() != transmitters.size())
		{
			updateCapacity();
		}
		return capacity;
	}

	public int getSaveShare(IGridTransmitter<A, N> member, int stored)
	{
		int total = getCapacity();
		Integer start = capacityOffsets.get(member);
		if(start == null || total == 0 || stored <= 0)
		{
			return 0;
		}
		// Adjacent intervals use the same rounded boundary, so every unit is counted exactly once.
		long end = Math.min(total, (long)start + member.getCapacity());
		long amount = Math.min(stored, total);
		return (int)(end * amount / total - start * amount / total);
	}
}
