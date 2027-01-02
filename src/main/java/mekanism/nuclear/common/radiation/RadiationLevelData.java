package mekanism.nuclear.common.radiation;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.WorldSavedData;

/** Per-dimension persisted and chunk-indexed environmental radiation data. */
public class RadiationLevelData extends WorldSavedData
{
    public static final String DATA_NAME = "mekanismnuclear_radiation";
    private static final String NBT_SOURCES = "Sources";
    private static final int NBT_COMPOUND = 10;

    // Indexed by chunk and then block. Releases at one block can start fading at different times.
    private final Table<Long, Long, List<RadiationSource>> sources = HashBasedTable.create();

    public RadiationLevelData()
    {
        this(DATA_NAME);
    }

    public RadiationLevelData(String name)
    {
        super(name);
    }

    public void radiate(RadiationPosition position, double magnitude, long gameTime,
          double decayRate, double minimumMagnitude)
    {
        radiate(position, magnitude, gameTime, decayRate, minimumMagnitude, 0);
    }

    public void radiate(RadiationPosition position, double magnitude, long gameTime,
          double decayRate, double minimumMagnitude, long decayDelayTicks)
    {
        if (position == null || magnitude <= 0 || !RadiationSource.isFinite(magnitude))
        {
            return;
        }
        long start = gameTime + Math.max(0, decayDelayTicks);
        List<RadiationSource> here = sources.get(chunkKey(position), position.toLong());
        if (here != null)
        {
            decay(here, gameTime, decayRate, minimumMagnitude);
            for (RadiationSource source : here)
            {
                // Combine ordinary releases, but never reset an earlier release's timer.
                if (Math.max(gameTime, source.getLastDecayTick()) == start)
                {
                    source.add(magnitude);
                    markDirty();
                    return;
                }
            }
        }
        add(new RadiationSource(position, magnitude, start));
        markDirty();
    }

    public static final class Reading
    {
        private double level;
        private long remainingHoldTicks;

        Reading(double baseline)
        {
            level = baseline;
        }

        public double getLevel()
        {
            return level;
        }

        public long getRemainingHoldTicks()
        {
            return remainingHoldTicks;
        }
    }

    public double getRadiationLevel(RadiationPosition position, long gameTime,
          int chunkRadius, double decayRate, double minimumMagnitude, double baseline)
    {
        return getReading(position, gameTime, chunkRadius, decayRate, minimumMagnitude,
              baseline).getLevel();
    }

    public Reading getReading(RadiationPosition position, long gameTime,
          int chunkRadius, double decayRate, double minimumMagnitude, double baseline)
    {
        Reading reading = new Reading(baseline);
        int centerChunkX = position.getX() >> 4;
        int centerChunkZ = position.getZ() >> 4;
        for (int chunkX = centerChunkX - chunkRadius;
              chunkX <= centerChunkX + chunkRadius; chunkX++)
        {
            for (int chunkZ = centerChunkZ - chunkRadius;
                  chunkZ <= centerChunkZ + chunkRadius; chunkZ++)
            {
                long key = chunkKey(chunkX, chunkZ);
                if (!sources.containsRow(key))
                {
                    continue;
                }
                Iterator<List<RadiationSource>> positions = sources.row(key).values().iterator();
                while (positions.hasNext())
                {
                    List<RadiationSource> here = positions.next();
                    decay(here, gameTime, decayRate, minimumMagnitude);
                    if (here.isEmpty())
                    {
                        positions.remove();
                    }
                    for (RadiationSource source : here)
                    {
                        reading.level += source.getMagnitude()
                              / Math.max(1, position.distanceSq(source.getPosition()));
                        reading.remainingHoldTicks = Math.max(reading.remainingHoldTicks,
                              source.getLastDecayTick() - gameTime);
                    }
                }
            }
        }
        return reading;
    }

    public double getSourceMagnitude(RadiationPosition position, long gameTime,
          double decayRate, double minimumMagnitude)
    {
        List<RadiationSource> here = sources.get(chunkKey(position), position.toLong());
        if (here == null)
        {
            return 0;
        }
        decay(here, gameTime, decayRate, minimumMagnitude);
        if (here.isEmpty())
        {
            sources.remove(chunkKey(position), position.toLong());
            return 0;
        }
        double total = 0;
        for (RadiationSource source : here)
        {
            total += source.getMagnitude();
        }
        return total;
    }

    private void decay(List<RadiationSource> here, long gameTime,
          double decayRate, double minimumMagnitude)
    {
        Iterator<RadiationSource> entries = here.iterator();
        while (entries.hasNext())
        {
            RadiationSource source = entries.next();
            long previousDecayTick = source.getLastDecayTick();
            if (source.decayTo(gameTime, decayRate, minimumMagnitude))
            {
                entries.remove();
                markDirty();
            }
            else if (source.getLastDecayTick() != previousDecayTick)
            {
                markDirty();
            }
        }
    }

    public int size()
    {
        return sources.size();
    }

    private void add(RadiationSource source)
    {
        long positionKey = source.getPosition().toLong();
        long chunkKey = chunkKey(source.getPosition());
        List<RadiationSource> here = sources.get(chunkKey, positionKey);
        if (here == null)
        {
            here = new ArrayList<>(1);
            sources.put(chunkKey, positionKey, here);
        }
        here.add(source);
    }

    private static long chunkKey(RadiationPosition position)
    {
        return chunkKey(position.getX() >> 4, position.getZ() >> 4);
    }

    private static long chunkKey(int chunkX, int chunkZ)
    {
        return (long)chunkX << 32 | (long)chunkZ & 0xFFFFFFFFL;
    }

    @Override
    public void readFromNBT(NBTTagCompound data)
    {
        sources.clear();
        NBTTagList list = data.getTagList(NBT_SOURCES, NBT_COMPOUND);
        for (int index = 0; index < list.tagCount(); index++)
        {
            RadiationSource source = RadiationSource.deserializeNBT(
                  list.getCompoundTagAt(index));
            if (source != null && source.getMagnitude() > 0
                  && RadiationSource.isFinite(source.getMagnitude()))
            {
                add(source);
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound data)
    {
        NBTTagList list = new NBTTagList();
        for (List<RadiationSource> here : sources.values())
        {
            for (RadiationSource source : here)
            {
                list.appendTag(source.serializeNBT());
            }
        }
        data.setTag(NBT_SOURCES, list);
    }
}
