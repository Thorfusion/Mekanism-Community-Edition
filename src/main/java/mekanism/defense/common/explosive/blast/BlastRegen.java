package defense.common.explosive.blast;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import defense.common.DefenseUtils;
import defense.common.DefenseTech;
import java.util.logging.Level;

public class BlastRegen extends Blast
{
    public BlastRegen(World world, Entity entity, double x, double y, double z, float size)
    {
        super(world, entity, x, y, z, size);
    }

    @Override
    public void doExplode()
    {
        if (!(worldObj instanceof WorldServer))
        {
            return;
        }
        WorldServer world = (WorldServer)worldObj;
        Chunk chunk = world.getChunkFromBlockCoords(MathHelper.floor_double(position.xPos), MathHelper.floor_double(position.zPos));
        try
        {
            restoreTerrain(world, chunk);
        }
        catch (RuntimeException failure)
        {
            DefenseTech.LOGGER.log(Level.WARNING, "Could not regenerate chunk " + chunk.xPosition + ", " + chunk.zPosition, failure);
        }
    }

    private void restoreTerrain(WorldServer world, Chunk chunk)
    {
        IChunkProvider generator = world.theChunkProviderServer.currentChunkProvider;
        // Population writes directly into neighboring live chunks, outside the protected replacement pass.
        Chunk terrain = generator.provideChunk(chunk.xPosition, chunk.zPosition);
        for (int x = 0; x < 16; x++)
        {
            for (int z = 0; z < 16; z++)
            {
                int worldX = chunk.xPosition * 16 + x;
                int worldZ = chunk.zPosition * 16 + z;
                for (int y = 0; y < world.getHeight(); y++)
                {
                    Block existing = chunk.getBlock(x, y, z);
                    Block replacement = terrain.getBlock(x, y, z);
                    int meta = terrain.getBlockMetadata(x, y, z);
                    if (existing == replacement && chunk.getBlockMetadata(x, y, z) == meta)
                    {
                        continue;
                    }
                    if (DefenseUtils.canBreak(world, existing, worldX, y, worldZ) && world.setBlock(worldX, y, worldZ, replacement, meta, 2))
                    {
                        TileEntity generated = terrain.getTileEntityUnsafe(x, y, z);
                        if (generated != null)
                        {
                            world.setTileEntity(worldX, y, worldZ, generated);
                        }
                    }
                }
            }
        }
    }

    @Override
    public long getEnergy()
    {
        return 0;
    }
}
