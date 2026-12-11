package defense.common.integration.flans;

import com.flansmod.common.eventhandlers.BulletHitEvent;
import com.flansmod.common.guns.BulletType;
import com.flansmod.common.guns.EntityBullet;
import com.flansmod.common.guns.raytracing.BlockHit;
import com.flansmod.common.types.InfoType;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import defense.api.ExplosionEvent.ExplosivePreDetonationEvent;
import defense.api.ExplosiveType;
import defense.common.explosive.Explosive;
import defense.common.explosive.ExplosiveRegistry;
import defense.common.integration.FlansModIntegration;

/** Flan projectile physics with DefenseTech detonation behavior. */
public class EntityDefenseTechBomb extends EntityBullet
{
    private static final String NBT_EXPLOSIVE_ID = "DefenseTechExplosiveId";

    private int explosiveId = -1;
    private boolean payloadDispatched;

    public EntityDefenseTechBomb(World world)
    {
        super(world);
    }

    public EntityDefenseTechBomb(World world, Vec3 origin, float yaw, float pitch, double motionX, double motionY, double motionZ,
          EntityLivingBase shooter, float gunDamage, BulletType type, InfoType shotFrom, int explosiveId)
    {
        super(world, origin, yaw, pitch, motionX, motionY, motionZ, shooter, gunDamage, type, shotFrom);
        this.explosiveId = explosiveId;
    }

    public int getExplosiveId()
    {
        return explosiveId;
    }

    @Override
    public void onUpdate()
    {
        double plannedX = posX + motionX;
        double plannedY = posY + motionY;
        double plannedZ = posZ + motionZ;
        super.onUpdate();

        if(isDead || worldObj.isRemote || (posX == plannedX && posY == plannedY && posZ == plannedZ))
        {
            return;
        }

        // Flan checks the old velocity, then applies gravity and moves. The extra movement can enter a block
        // that FMUSE 1.60 skips on the next tick because its ray trace starts inside that same block.
        Vec3 end = Vec3.createVectorHelper(posX, posY, posZ);
        MovingObjectPosition hit = worldObj.func_147447_a(Vec3.createVectorHelper(prevPosX, prevPosY, prevPosZ), end, false, true, false);
        if(hit == null)
        {
            return;
        }

        Vec3 start = Vec3.createVectorHelper(prevPosX, prevPosY, prevPosZ);
        Vec3 plannedEnd = Vec3.createVectorHelper(plannedX, plannedY, plannedZ);
        if(worldObj.getBlock(hit.blockX, hit.blockY, hit.blockZ).collisionRayTrace(worldObj, hit.blockX, hit.blockY, hit.blockZ, start, plannedEnd) != null)
        {
            // Flan already had the opportunity to handle this hit, including letting another mod cancel it.
            return;
        }

        float fraction = (float)(start.distanceTo(hit.hitVec) / start.distanceTo(end));
        if(!MinecraftForge.EVENT_BUS.post(new BulletHitEvent(this, new BlockHit(hit, fraction))))
        {
            setPosition(hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
            setDead();
        }
    }

    @Override
    public void setDead()
    {
        if(isDead)
        {
            return;
        }

        World world = worldObj;
        double x = posX;
        double y = posY;
        double z = posZ;
        boolean dispatch = FlansModIntegration.isEnabled() && !payloadDispatched
              && world != null && !world.isRemote && explosiveId >= 0;
        Explosive explosive = dispatch ? ExplosiveRegistry.get(explosiveId) : null;

        if(explosive == null || !explosive.hasBlockForm())
        {
            dispatch = false;
        }
        else
        {
            dispatch = !MinecraftForge.EVENT_BUS.post(new ExplosivePreDetonationEvent(world, this, ExplosiveType.AIR, explosive));
        }

        payloadDispatched = true;

        super.setDead();

        if(dispatch)
        {
            explosive.createExplosion(world, x, y, z, this);
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag)
    {
        super.writeEntityToNBT(tag);
        tag.setInteger(NBT_EXPLOSIVE_ID, explosiveId);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag)
    {
        super.readEntityFromNBT(tag);
        explosiveId = tag.getInteger(NBT_EXPLOSIVE_ID);
    }

    @Override
    public void writeSpawnData(ByteBuf data)
    {
        super.writeSpawnData(data);
        data.writeInt(explosiveId);
    }

    @Override
    public void readSpawnData(ByteBuf data)
    {
        super.readSpawnData(data);
        explosiveId = data.readInt();
    }
}
