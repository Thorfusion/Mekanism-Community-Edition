package defense.common.explosive.blast;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

public class BlastMutation extends Blast
{
    public BlastMutation(World world, Entity entity, double x, double y, double z, float size)
    {
        super(world, entity, x, y, z, size);
    }

    @Override
    public void doExplode()
    {
        if (!this.worldObj.isRemote)
        {
            AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(position.xPos - this.getRadius(), position.yPos - this.getRadius(), position.zPos - this.getRadius(), position.xPos + this.getRadius(), position.yPos + this.getRadius(), position.zPos + this.getRadius());
            List<EntityLiving> entitiesNearby = worldObj.getEntitiesWithinAABB(EntityLiving.class, bounds);

            for (EntityLiving entity : entitiesNearby)
            {
                EntityLiving replacement;
                if (entity instanceof EntityPig)
                {
                    replacement = new EntityPigZombie(worldObj);
                }
                else if (entity instanceof EntityVillager)
                {
                    EntityZombie zombie = new EntityZombie(worldObj);
                    zombie.setVillager(true);
                    zombie.setChild(entity.isChild());
                    replacement = zombie;
                }
                else
                {
                    continue;
                }
                replacement.setLocationAndAngles(entity.posX, entity.posY, entity.posZ, entity.rotationYaw, entity.rotationPitch);
                if (worldObj.spawnEntityInWorld(replacement))
                {
                    entity.setDead();
                }
            }
        }
    }

    @Override
    public long getEnergy()
    {
        return 50;
    }
}
