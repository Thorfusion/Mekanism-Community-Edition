package defense.common.explosive.blast;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidBlock;
import defense.common.DefenseUtils;
import defense.common.Reference;
import defense.common.Settings;
import defense.common.entity.EntityExplosion;

public class BlastAntimatter extends Blast
{
    private boolean destroyBedrock;
    private boolean scanInitialized;
    private boolean scanComplete;
    private int scanShell;
    private int scanX;
    private int scanY;
    private int scanZ;
    private int scanMaxY;
    private int scanMaxZ;
    private int scanMinAbsZ;
    // Liquid position -> faces exposed by this scan. Drop each entry as the scan reaches it.
    // Access order lets us rotate checked positions without copying the queue.
    private final Map<ChunkPosition, Integer> deferredFluids = new LinkedHashMap<>(16, 0.75F, true);
    private ChunkPosition checkingFluid;
    private int remainingFaces;

    public BlastAntimatter(World world, Entity entity, double x, double y, double z, float size)
    {
        super(world, entity, x, y, z, size);
    }

    public BlastAntimatter(World world, Entity entity, double x, double y, double z, float size, boolean destroyBedrock)
    {
        this(world, entity, x, y, z, size);
        this.destroyBedrock = destroyBedrock;
    }

    /** Called before an explosion happens */
    @Override
    public void doPreExplode()
    {
        super.doPreExplode();

        if(!worldObj.isRemote)
        {
            worldObj.playSoundEffect(position.xPos, position.yPos, position.zPos, Reference.PREFIX + "antimatter", 7F, (float)(worldObj.rand.nextFloat() * 0.1 + 0.9F));
            doDamageEntities(getRadius(), Integer.MAX_VALUE);
        }
    }

    @Override
    public void doExplode()
    {
        if(worldObj.isRemote)
        {
            return;
        }

        if(!scanInitialized)
        {
            initializeScan();
        }

        int radius = getScanRadius();
        int checksRemaining = Math.max(1, Settings.ANTIMATTER_BLOCKS_PER_TICK);

        // Round the center once. Truncating each offset separately visits zero twice and skips an edge.
        int centerX = (int)Math.floor(position.xPos);
        int centerY = (int)Math.floor(position.yPos);
        int centerZ = (int)Math.floor(position.zPos);
        if(!scanComplete)
        {
            // Share the budget. At a limit of one, alternate so both jobs make progress.
            int fluidBudget = checksRemaining == 1 ? callCount % 2 : checksRemaining / 2;
            checksRemaining -= clearEarlyFlow(fluidBudget);
        }
        while(!scanComplete && checksRemaining > 0)
        {
            checksRemaining--;
            removeCurrentBlock(radius, centerX + scanX, centerY + scanY, centerZ + scanZ);
            advanceScan(radius);
        }

        if(scanComplete)
        {
            resumeFluids(checksRemaining);
            if(deferredFluids.isEmpty() && controller != null)
            {
                controller.endExplosion();
            }
        }
    }

    @Override
    public void doPostExplode()
    {
        if(!worldObj.isRemote)
        {
            doDamageEntities(getRadius(), Integer.MAX_VALUE);
        }
    }

    private int getScanRadius()
    {
        return Math.max(0, (int)getRadius());
    }

    private void initializeScan()
    {
        scanInitialized = true;

        int radius = getScanRadius();
        if(radius <= 0)
        {
            scanComplete = true;
            return;
        }

        scanShell = 1;
        resetXAndYAndZ();
    }

    private void resetXAndYAndZ()
    {
        // The planes at +/- shell radius cannot be inside a strict-radius sphere.
        scanX = -scanShell + 1;
        resetYAndZ();
    }

    private void resetYAndZ()
    {
        scanMaxY = getMaxOffset(scanShell, scanX, 0);
        scanY = -scanMaxY;
        resetZ();
    }

    private void resetZ()
    {
        // Shell N contains points where (N - 1)^2 <= distanceSquared < N^2.
        scanMaxZ = getMaxOffset(scanShell, scanX, scanY);
        scanMinAbsZ = getMinAbsOffset(scanShell - 1, scanX, scanY);
        scanZ = -scanMaxZ;
    }

    private int getMaxOffset(int radius, int x, int y)
    {
        long remaining = (long)radius * radius - 1L - (long)x * x - (long)y * y;
        return remaining <= 0 ? 0 : (int)Math.sqrt(remaining);
    }

    private int getMinAbsOffset(int radius, int x, int y)
    {
        long remaining = (long)radius * radius - (long)x * x - (long)y * y;
        if(remaining <= 0)
        {
            return 0;
        }

        int result = (int)Math.sqrt(remaining);
        return (long)result * result == remaining ? result : result + 1;
    }

    private void advanceScan(int maxRadius)
    {
        scanZ++;
        if(scanMinAbsZ > 0 && scanZ > -scanMinAbsZ && scanZ < scanMinAbsZ)
        {
            scanZ = scanMinAbsZ;
        }

        if(scanZ <= scanMaxZ)
        {
            return;
        }

        if(++scanY <= scanMaxY)
        {
            resetZ();
            return;
        }

        if(++scanX < scanShell)
        {
            resetYAndZ();
            return;
        }

        if(++scanShell <= maxRadius)
        {
            resetXAndYAndZ();
        }
        else
        {
            scanComplete = true;
        }
    }

    private void removeCurrentBlock(int radius, int x, int y, int z)
    {
        if(y < 0 || y >= worldObj.getHeight())
        {
            return;
        }

        Block block = worldObj.getBlock(x, y, z);
        if(block.isAir(worldObj, x, y, z))
        {
            return;
        }

        if(!destroyBedrock && block.getBlockHardness(worldObj, x, y, z) < 0)
        {
            return;
        }

        // The ragged outer shell applies to terrain only. A single surviving source can refill the crater.
        boolean liquid = isLiquid(block);
        if(!liquid && scanShell == radius && worldObj.rand.nextFloat() <= 0.7F)
        {
            return;
        }

        if(DefenseUtils.canBreak(worldObj, block, x, y, z) && worldObj.setBlock(x, y, z, Blocks.air, 0, 2))
        {
            if(liquid)
            {
                deferredFluids.remove(new ChunkPosition(x, y, z));
            }
            // Update ordinary neighbors immediately, but don't wake liquids ahead of the scan.
            for(ForgeDirection side : ForgeDirection.VALID_DIRECTIONS)
            {
                int nx = x + side.offsetX, ny = y + side.offsetY, nz = z + side.offsetZ;
                Block neighbor = worldObj.getBlock(nx, ny, nz);
                if(isLiquid(neighbor))
                {
                    ChunkPosition pos = new ChunkPosition(nx, ny, nz);
                    deferredFluids.put(pos, deferredFluids.getOrDefault(pos, 0) | side.getOpposite().flag);
                }
                else if(neighbor != Blocks.air)
                {
                    worldObj.notifyBlockOfNeighborChange(nx, ny, nz, block);
                }
            }
        }
    }

    private static boolean isLiquid(Block block)
    {
        return block instanceof BlockLiquid || block instanceof IFluidBlock || block.getMaterial().isLiquid();
    }

    private int clearEarlyFlow(int budget)
    {
        // Recheck each exposed face at most once this tick. A position can have several faces.
        int checked = 0;
        for(int left = deferredFluids.size(); left > 0 && checked < budget; left--)
        {
            // Accessing a partial entry moves it behind neighbors updated since the last tick.
            if(remainingFaces == 0 || deferredFluids.get(checkingFluid) == null)
            {
                checkingFluid = deferredFluids.keySet().iterator().next();
                remainingFaces = deferredFluids.get(checkingFluid);
            }
            for(ForgeDirection side : ForgeDirection.VALID_DIRECTIONS)
            {
                if((remainingFaces & side.flag) == 0)
                {
                    continue;
                }
                if(checked == budget)
                {
                    return checked;
                }
                remainingFaces &= ~side.flag;
                checked++;
                int x = checkingFluid.chunkPosX + side.offsetX;
                int y = checkingFluid.chunkPosY + side.offsetY;
                int z = checkingFluid.chunkPosZ + side.offsetZ;
                if(!worldObj.blockExists(x, y, z))
                {
                    continue;
                }
                Block block = worldObj.getBlock(x, y, z);
                if(isLiquid(block) && (destroyBedrock || block.getBlockHardness(worldObj, x, y, z) >= 0)
                        && DefenseUtils.canBreak(worldObj, block, x, y, z))
                {
                    worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
                }
            }
        }
        return checked;
    }

    private void resumeFluids(int budget)
    {
        Iterator<ChunkPosition> positions = deferredFluids.keySet().iterator();
        while(budget-- > 0 && positions.hasNext())
        {
            ChunkPosition pos = positions.next();
            positions.remove();
            int x = pos.chunkPosX, y = pos.chunkPosY, z = pos.chunkPosZ;
            if(worldObj.blockExists(x, y, z) && isLiquid(worldObj.getBlock(x, y, z)))
            {
                worldObj.notifyBlockOfNeighborChange(x, y, z, Blocks.air);
            }
        }
    }

    @Override
    protected boolean onDamageEntity(Entity entity)
    {
        if(entity == controller)
        {
            return true;
        }

        if(entity instanceof EntityExplosion)
        {
            if(((EntityExplosion)entity).blast instanceof BlastRedmatter)
            {
                entity.setDead();
                return true;
            }
        }

        return false;
    }

    @Override
    public long getEnergy()
    {
        return 30000000;
    }

    @Override
    public int proceduralInterval()
    {
        return 1;
    }

    @Override
    public void resumeController(EntityExplosion entity, int savedAge)
    {
        // Older saves lack the controller's age but record whether block processing began.
        entity.ticksExisted = Math.max(savedAge, scanInitialized || callCount > 0 ? 1 : 0);
        if(scanComplete && deferredFluids.isEmpty())
        {
            entity.endExplosion();
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt)
    {
        super.readFromNBT(nbt);

        if(nbt.hasKey("destroyBedrock"))
        {
            destroyBedrock = nbt.getBoolean("destroyBedrock");
        }

        scanInitialized = nbt.getBoolean("antimatterScanInitialized");
        scanComplete = nbt.getBoolean("antimatterScanComplete");
        scanShell = nbt.getInteger("antimatterScanShell");
        scanX = nbt.getInteger("antimatterScanX");
        scanY = nbt.getInteger("antimatterScanY");
        scanZ = nbt.getInteger("antimatterScanZ");
        deferredFluids.clear();
        remainingFaces = 0;
        int[] fluids = nbt.getIntArray("antimatterFluids");
        for(int i = 0; i + 3 < fluids.length; i += 4)
        {
            deferredFluids.put(new ChunkPosition(fluids[i], fluids[i + 1], fluids[i + 2]), fluids[i + 3]);
        }

        if(scanInitialized && !scanComplete)
        {
            if(!nbt.hasKey("antimatterScanShell") || scanShell < 1 || scanShell > getScanRadius())
            {
                // Safely restart procedural explosions saved by the older plane-scan format.
                scanInitialized = false;
            }
            else
            {
                scanMaxY = getMaxOffset(scanShell, scanX, 0);
                scanMaxZ = getMaxOffset(scanShell, scanX, scanY);
                scanMinAbsZ = getMinAbsOffset(scanShell - 1, scanX, scanY);
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt)
    {
        super.writeToNBT(nbt);
        nbt.setBoolean("destroyBedrock", destroyBedrock);
        nbt.setBoolean("antimatterScanInitialized", scanInitialized);
        nbt.setBoolean("antimatterScanComplete", scanComplete);
        nbt.setInteger("antimatterScanShell", scanShell);
        nbt.setInteger("antimatterScanX", scanX);
        nbt.setInteger("antimatterScanY", scanY);
        nbt.setInteger("antimatterScanZ", scanZ);
        int[] fluids = new int[deferredFluids.size() * 4];
        int i = 0;
        for(Map.Entry<ChunkPosition, Integer> entry : deferredFluids.entrySet())
        {
            ChunkPosition pos = entry.getKey();
            fluids[i++] = pos.chunkPosX;
            fluids[i++] = pos.chunkPosY;
            fluids[i++] = pos.chunkPosZ;
            fluids[i++] = entry.getValue();
        }
        nbt.setIntArray("antimatterFluids", fluids);
    }
}
