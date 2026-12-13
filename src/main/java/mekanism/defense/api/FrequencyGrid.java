package defense.api;

import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.WeakHashMap;

import mekanism.api.Pos3D;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import cpw.mods.fml.common.FMLCommonHandler;

/**
 * A grid MFFS uses to search for machines with frequencies that can be linked and spread Fortron
 * energy.
 * 
 * @author Calclavia
 * 
 */
public class FrequencyGrid
{
	private static FrequencyGrid CLIENT_INSTANCE = new FrequencyGrid();
	private static FrequencyGrid SERVER_INSTANCE = new FrequencyGrid();

	private final Set<IBlockFrequency> frequencyGrid = Collections.newSetFromMap(new WeakHashMap<IBlockFrequency, Boolean>());

	public void register(IBlockFrequency tileEntity)
	{
		synchronized(frequencyGrid)
		{
			try {
				Iterator<IBlockFrequency> it = frequencyGrid.iterator();

				while(it.hasNext())
				{
					IBlockFrequency frequency = it.next();

					if(frequency == null)
					{
						it.remove();
						continue;
					}

					if(((TileEntity)frequency).isInvalid())
					{
						it.remove();
						continue;
					}

					if(((TileEntity)frequency).getWorldObj() == ((TileEntity)tileEntity).getWorldObj()
							&& new Pos3D((TileEntity)frequency).equals(new Pos3D((TileEntity)tileEntity)))
					{
						it.remove();
						continue;
					}
				}
			} catch(Exception e) {
				e.printStackTrace();
			}

			frequencyGrid.add(tileEntity);
		}
	}

	public void unregister(IBlockFrequency tileEntity)
	{
		synchronized(frequencyGrid)
		{
			frequencyGrid.remove(tileEntity);
		}
	}

	public Set<IBlockFrequency> get()
	{
		return frequencyGrid;
	}

	/**
	 * Gets a list of TileEntities that has a specific frequency.
	 * 
	 * @param frequency - The Frequency
	 * */
	public Set<IBlockFrequency> get(int frequency)
	{
		Set<IBlockFrequency> set = new HashSet<IBlockFrequency>();

		for(IBlockFrequency tile : this.get())
		{
			if(tile != null && tile.getFrequency() == frequency && isLoaded((TileEntity)tile))
			{
				set.add(tile);
			}
		}

		return set;
	}

	private static boolean isLoaded(TileEntity tile)
	{
		World world = tile.getWorldObj();
		return !tile.isInvalid() && world != null && world.blockExists(tile.xCoord, tile.yCoord, tile.zCoord)
				&& world.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord) == tile;
	}

	public void cleanUp()
	{
		synchronized(frequencyGrid)
		{
			Iterator<IBlockFrequency> it = frequencyGrid.iterator();
			while(it.hasNext())
			{
				IBlockFrequency entry = it.next();
				if(entry == null || !isLoaded((TileEntity)entry))
				{
					it.remove();
				}
			}
		}
	}

	public Set<IBlockFrequency> get(World world, Pos3D position, int radius, int frequency)
	{
		Set<IBlockFrequency> set = new HashSet<IBlockFrequency>();

		for(IBlockFrequency tileEntity : get(frequency))
		{
			if(((TileEntity)tileEntity).getWorldObj() == world)
			{
				if(new Pos3D((TileEntity)tileEntity).distance(position) <= radius)
				{
					set.add(tileEntity);
				}
			}
		}
		
		return set;
	}

	/**
	 * Called to re-initiate the grid. Used when server restarts or when player rejoins a world to
	 * clean up previously registered objects.
	 */
	public static void reinitiate()
	{
		CLIENT_INSTANCE = new FrequencyGrid();
		SERVER_INSTANCE = new FrequencyGrid();
	}

	public static FrequencyGrid instance()
	{
		return FMLCommonHandler.instance().getEffectiveSide().isClient() ? CLIENT_INSTANCE : SERVER_INSTANCE;
	}
}
