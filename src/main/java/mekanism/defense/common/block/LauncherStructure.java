package defense.common.block;

import defense.common.block.BlockMachine.MachineData;
import java.util.ArrayList;
import java.util.List;
import mekanism.api.Coord4D;
import mekanism.common.Tier.BaseTier;
import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.common.util.MekanismUtils;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/** The platform deck and rails, or the separate support frame, relative to their anchor. */
public final class LauncherStructure
{
    private static final LauncherStructure[][] PLATFORMS = {
          {new LauncherStructure(true, 1, false), new LauncherStructure(true, 1, true)},
          {new LauncherStructure(true, 2, false), new LauncherStructure(true, 2, true)}
    };
    private static final LauncherStructure[] FRAMES = {
          new LauncherStructure(false, 1, false), new LauncherStructure(false, 2, false)
    };

    private final List<Coord4D> parts = new ArrayList<>();
    private final int minX, maxX, minZ, maxZ, height;

    private LauncherStructure(boolean platform, int scale, boolean rotated)
    {
        int minWidth = platform ? -scale : 0;
        int maxWidth = platform ? 2 * scale - 1 : scale - 1;
        minX = rotated ? 0 : minWidth;
        maxX = rotated ? scale - 1 : maxWidth;
        minZ = rotated ? minWidth : 0;
        maxZ = rotated ? maxWidth : scale - 1;
        height = 3 * scale;
        for (int x = minX; x <= maxX; x++)
        {
            for (int z = minZ; z <= maxZ; z++)
            {
                int width = rotated ? z : x;
                int columnHeight = platform && width >= 0 && width < scale ? scale : height;
                for (int y = 0; y < columnHeight; y++)
                {
                    if (x != 0 || y != 0 || z != 0)
                    {
                        parts.add(new Coord4D(x, y, z));
                    }
                }
            }
        }
    }

    public static LauncherStructure of(MachineData type, int tier, int facing)
    {
        int size = tier == BaseTier.ULTIMATE.ordinal() ? 1 : 0;
        boolean rotated = facing == ForgeDirection.EAST.ordinal() || facing == ForgeDirection.WEST.ordinal();
        return type == MachineData.LauncherFrame ? FRAMES[size] : PLATFORMS[size][rotated ? 1 : 0];
    }

    public boolean hasSpace(World world, int x, int y, int z, TileEntity existing)
    {
        if (y < 0 || y + height > world.getHeight())
        {
            return false;
        }
        // Keep the upgraded launch bay clear as well as the solid deck and rails.
        if (height == 6)
        {
            for (int dx = minX; dx <= maxX; dx++)
            {
                for (int dz = minZ; dz <= maxZ; dz++)
                {
                    for (int dy = 0; dy < height; dy++)
                    {
                        if (!available(world, x + dx, y + dy, z + dz, existing))
                        {
                            return false;
                        }
                    }
                }
            }
            return true;
        }
        if (!available(world, x, y, z, existing))
        {
            return false;
        }
        for (Coord4D part : parts)
        {
            if (!available(world, x + part.xCoord, y + part.yCoord, z + part.zCoord, existing))
            {
                return false;
            }
        }
        return true;
    }

    private static boolean available(World world, int x, int y, int z, TileEntity existing)
    {
        if (world.getBlock(x, y, z).isReplaceable(world, x, y, z))
        {
            return true;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        return existing != null && (tile == existing || belongsTo(tile, existing));
    }

    public void place(TileEntity anchor)
    {
        if (!anchor.getWorldObj().isRemote)
        {
            Coord4D origin = Coord4D.get(anchor);
            for (Coord4D part : parts)
            {
                MekanismUtils.makeBoundingBlock(anchor.getWorldObj(), origin.clone().translate(part), origin);
            }
        }
    }

    private static boolean belongsTo(TileEntity tile, TileEntity anchor)
    {
        if (!(tile instanceof TileEntityBoundingBlock))
        {
            return false;
        }
        TileEntityBoundingBlock part = (TileEntityBoundingBlock)tile;
        return part.receivedCoords && part.mainX == anchor.xCoord && part.mainY == anchor.yCoord && part.mainZ == anchor.zCoord;
    }

    public boolean hasParts(TileEntity anchor)
    {
        for (Coord4D part : parts)
        {
            if (belongsTo(anchor.getWorldObj().getTileEntity(anchor.xCoord + part.xCoord,
                  anchor.yCoord + part.yCoord, anchor.zCoord + part.zCoord), anchor))
            {
                return true;
            }
        }
        return false;
    }

    public void remove(TileEntity anchor)
    {
        World world = anchor.getWorldObj();
        if (!world.isRemote)
        {
            for (Coord4D part : parts)
            {
                int x = anchor.xCoord + part.xCoord, y = anchor.yCoord + part.yCoord, z = anchor.zCoord + part.zCoord;
                if (belongsTo(world.getTileEntity(x, y, z), anchor))
                {
                    world.setBlockToAir(x, y, z);
                }
            }
        }
    }

    public static TileEntity owner(World world, int x, int y, int z)
    {
        if (!world.blockExists(x, y, z))
        {
            return null;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityBoundingBlock)
        {
            TileEntityBoundingBlock part = (TileEntityBoundingBlock)tile;
            if (part.receivedCoords && part.mainY == y && world.blockExists(part.mainX, part.mainY, part.mainZ))
            {
                return world.getTileEntity(part.mainX, part.mainY, part.mainZ);
            }
        }
        return tile;
    }

    /** Look along the edge at ground level, including a neighboring support frame's bounding blocks. */
    public <T> T findNeighbor(TileEntity anchor, ForgeDirection side, Class<T> type)
    {
        int x1 = side.offsetX == 0 ? minX : side.offsetX < 0 ? minX - 1 : maxX + 1;
        int z1 = side.offsetZ == 0 ? minZ : side.offsetZ < 0 ? minZ - 1 : maxZ + 1;
        int x2 = side.offsetX == 0 ? maxX : x1;
        int z2 = side.offsetZ == 0 ? maxZ : z1;
        for (int x = x1; x <= x2; x++)
        {
            for (int z = z1; z <= z2; z++)
            {
                TileEntity neighbor = owner(anchor.getWorldObj(), anchor.xCoord + x, anchor.yCoord, anchor.zCoord + z);
                if (type.isInstance(neighbor))
                {
                    return type.cast(neighbor);
                }
            }
        }
        return null;
    }

    public Coord4D[] offsets()
    {
        Coord4D[] result = new Coord4D[parts.size()];
        for (int i = 0; i < result.length; i++)
        {
            result[i] = parts.get(i).clone();
        }
        return result;
    }
}
