package defense.common.explosive.thread;

import java.util.HashSet;

import mekanism.api.Pos3D;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

/** @author Calclavia */
public abstract class ThreadExplosion
{
    public final Pos3D position;
    public World worldObj;
    public int explosionRadius;
    public float explosionEnergy;
    public Entity explosionSource;

    private static final int RAYS_PER_STEP = 256;
    private int nextRay;
    private final int rayCount;
    public boolean isComplete;

    public final HashSet<Pos3D> results = new HashSet<Pos3D>();

    public ThreadExplosion(World world, Pos3D pos, int radius, float energy, Entity source, int rayCount)
    {
    	worldObj = world;
        position = pos;
        explosionRadius = radius;
        explosionEnergy = energy;
        explosionSource = source;
        this.rayCount = rayCount;
    }

    /** Advance on the server tick thread so modded block callbacks can safely read the world. */
    public final void advance()
    {
        int end = Math.min(nextRay + RAYS_PER_STEP, rayCount);
        while (nextRay < end)
        {
            scanRay(nextRay++);
        }
        isComplete = nextRay == rayCount;
    }

    protected abstract void scanRay(int index);

    protected static int angularSteps(int radius)
    {
        return (int)Math.ceil(Math.PI / Math.atan(1D / Math.max(1, radius)));
    }
}
