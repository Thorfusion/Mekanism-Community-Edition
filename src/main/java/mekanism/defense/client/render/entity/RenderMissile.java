package defense.client.render.entity;

import java.util.HashMap;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import defense.api.IExplosive;
import defense.client.ClientProxy;
import defense.client.model.missile.LegacyMissileModels;
import defense.client.model.missile.ModelMissileBase;
import defense.common.entity.EntityMissile;
import defense.common.entity.EntityMissile.MissileType;
import defense.common.explosion.Explosion;

@SideOnly(Side.CLIENT)
/** @author Calclavia */
public class RenderMissile extends Render
{
    public static final HashMap<Explosion, ModelMissileBase> cache = new HashMap<Explosion, ModelMissileBase>();

    public RenderMissile(float f)
    {
        this.shadowSize = f;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float f, float partial)
    {
        EntityMissile entityMissile = (EntityMissile) entity;
        IExplosive e = entityMissile.getExplosiveType();
        
        if (e instanceof Explosion)
        {
            Explosion missile = (Explosion) e;

            GL11.glPushMatrix();
            GL11.glTranslated(x + (entityMissile.motionX * partial), y + (entityMissile.motionY * partial), z + (entityMissile.motionZ * partial));
            GL11.glRotatef(entityMissile.prevRotationYaw + (entityMissile.rotationYaw - entityMissile.prevRotationYaw) * partial - 90.0F, 0.0F, 1.0F, 0.0F);
            GL11.glRotatef(entityMissile.prevRotationPitch + (entityMissile.rotationPitch - entityMissile.prevRotationPitch) * partial + 90.0F, 0.0F, 0.0F, 1.0F);

            if (entityMissile.missileType == MissileType.CruiseMissile)
            {
                GL11.glScalef(0.5f, 0.5f, 0.5f);
            }

            float tierScale = getTierScale(missile.getTier());
            if (missile.getTier() < 4)
            {
                // Scale the body about its nozzle so each model meets the same deck.
                GL11.glTranslated(0, EntityMissile.NOZZLE_OFFSET * (1 - tierScale), 0);
            }
            GL11.glScalef(tierScale, tierScale, tierScale);

            FMLClientHandler.instance().getClient().renderEngine.bindTexture(missile.getMissileResource());
            
            renderModel(missile);

            GL11.glPopMatrix();
        }
    }

    public static float getTierScale(int tier)
    {
        if (tier == 4)
        {
            return 2.0F;
        }
        if (ClientProxy.legacyModels)
        {
            return 1.0F;
        }
        int clampedTier = Math.max(1, Math.min(3, tier));
        return 1.0F + (clampedTier - 1) * 0.06F;
    }

    public static void renderModel(Explosion missile)
    {
        synchronized (cache)
        {
            ModelMissileBase model = cache.get(missile);
            if (model == null)
            {
                model = ClientProxy.legacyModels ? LegacyMissileModels.create(missile) : missile.getMissileModel();
                cache.put(missile, model);
            }
            model.render(0.0625F);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity)
    {
        return null;
    }
}
