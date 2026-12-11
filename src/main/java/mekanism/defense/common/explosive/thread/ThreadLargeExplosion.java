package defense.common.explosive.thread;

import mekanism.api.Pos3D;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fluids.IFluidBlock;

/** Used for large raycasting explosions.
 * 
 * @author Calclavia */
public class ThreadLargeExplosion extends ThreadExplosion
{
    public static interface IThreadCallBack
    {
        public float getResistance(World world, Pos3D position, Pos3D targetPosition, Entity source, Block block);
    }

    private final int steps;
    public IThreadCallBack callBack;

    public ThreadLargeExplosion(World world, Pos3D position, int range, float energy, Entity source, IThreadCallBack cb)
    {
        super(world, position, range, energy, source, 2 * angularSteps(range) * angularSteps(range));
        steps = angularSteps(range);
        callBack = cb;
    }

    public ThreadLargeExplosion(World world, Pos3D position, int range, float energy, Entity source)
    {
        this(world, position, range, energy, source, new IThreadCallBack() {
            @Override
            public float getResistance(World world, Pos3D pos, Pos3D targetPosition, Entity source, Block block)
            {
                float resistance = 0;

                if(block instanceof BlockLiquid || block instanceof IFluidBlock)
                {
                    resistance = 0.25f;
                }
                else {
                    resistance = block.getExplosionResistance(source, world, (int)targetPosition.xPos, (int)targetPosition.yPos, (int)targetPosition.zPos, pos.xPos, pos.yPos, pos.zPos);
                }

                return resistance;
            }
        });
    }

    @Override
    protected void scanRay(int index)
    {
        int phi_n = index / steps;
        int theta_n = index % steps;
        double phi = Math.PI * 2 / steps * phi_n;
        double theta = Math.PI / steps * theta_n;

        Pos3D delta = new Pos3D(Math.sin(theta) * Math.cos(phi), Math.cos(theta), Math.sin(theta) * Math.sin(phi));
        float power = explosionEnergy - (explosionEnergy * worldObj.rand.nextFloat() / 2);

        Pos3D t = position.clone();

        for(float d = 0.3F; power > 0f; power -= d * 0.75F * 10)
        {
            if(t.distance(position) > explosionRadius)
            {
                break;
            }

            int x = MathHelper.floor_double(t.xPos);
            int y = MathHelper.floor_double(t.yPos);
            int z = MathHelper.floor_double(t.zPos);
            Block block = worldObj.getBlock(x, y, z);
            if (!block.isAir(worldObj, x, y, z) && block.getBlockHardness(worldObj, x, y, z) >= 0)
            {
                Pos3D blockPosition = new Pos3D(x, y, z);
                power -= callBack.getResistance(worldObj, position, blockPosition, explosionSource, block);
                if (power > 0F)
                {
                    results.add(blockPosition);
                }
            }

            t.translate(delta);
        }
    }
}
