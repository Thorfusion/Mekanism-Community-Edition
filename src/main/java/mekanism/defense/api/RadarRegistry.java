package defense.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import defense.common.Vector2;
import mekanism.api.Pos3D;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Register a tile or entity to make it visible to radar. Unregister it when it leaves the world. */
public class RadarRegistry
{
    private static final Set<TileEntity> detectableTileEntities = Collections.newSetFromMap(new ConcurrentHashMap<TileEntity, Boolean>());
    private static final Set<Entity> detectableEntities = Collections.newSetFromMap(new ConcurrentHashMap<Entity, Boolean>());

    public static void register(TileEntity tileEntity)
    {
        if (tileEntity != null && tileEntity.getWorldObj() != null)
        {
            detectableTileEntities.add(tileEntity);
        }
    }

    public static void unregister(TileEntity tileEntity)
    {
        if (tileEntity != null)
        {
            detectableTileEntities.remove(tileEntity);
        }
    }

    public static void register(Entity entity)
    {
        if (entity != null)
        {
            detectableEntities.add(entity);
        }
    }

    public static void unregister(Entity entity)
    {
        if (entity != null)
        {
            detectableEntities.remove(entity);
        }
    }

    public static List<TileEntity> getTileEntitiesInArea(Vector2 minVector, Vector2 maxVector)
    {
        return getTileEntitiesInArea(null, minVector, maxVector);
    }

    public static List<TileEntity> getTileEntitiesInArea(World world, Vector2 minVector, Vector2 maxVector)
    {
        List<TileEntity> result = new ArrayList<TileEntity>();
        for (TileEntity tile : getTileEntities())
        {
            if ((world == null || tile.getWorldObj() == world)
                  && tile.xCoord > minVector.x && tile.xCoord < maxVector.x
                  && tile.zCoord > minVector.y && tile.zCoord < maxVector.y)
            {
                result.add(tile);
            }
        }
        return result;
    }

    public static List<Entity> getEntitiesWithinRadius(Vector2 vector, int radius)
    {
        return getEntitiesWithinRadius(null, vector, radius);
    }

    public static List<Entity> getEntitiesWithinRadius(World world, Vector2 vector, int radius)
    {
        List<Entity> result = new ArrayList<Entity>();
        for (Entity entity : getEntities())
        {
            if ((world == null || entity.worldObj == world)
                  && Vector2.distance(vector, new Vector2(new Pos3D(entity))) <= radius)
            {
                result.add(entity);
            }
        }
        return result;
    }

    public static Set<TileEntity> getTileEntities()
    {
        detectableTileEntities.removeIf(tile -> tile.isInvalid() || tile.getWorldObj() == null);
        return detectableTileEntities;
    }

    public static Set<Entity> getEntities()
    {
        detectableEntities.removeIf(entity -> entity.isDead);
        return detectableEntities;
    }

    public static void cleanUpArray()
    {
        getTileEntities();
        getEntities();
    }

    public static void onWorldUnload(World world)
    {
        detectableTileEntities.removeIf(tile -> tile.getWorldObj() == world);
        detectableEntities.removeIf(entity -> entity.worldObj == world);
    }
}
