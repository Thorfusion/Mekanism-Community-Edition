package defense.client.render.tile;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import defense.client.ClientProxy;
import defense.client.model.tile.ModelLauncherScreenT1;
import defense.client.model.tile.ModelLauncherScreenT2;
import defense.client.model.tile.ModelLauncherScreenT3;
import defense.common.Reference;
import defense.common.tile.TileLauncherScreen;
import mekanism.client.model.ModelSecurityDesk;

@SideOnly(Side.CLIENT)
public class RenderLauncherScreen extends TileEntitySpecialRenderer
{
    public static final ResourceLocation TEXTURE_FILE_0 = new ResourceLocation(Reference.DOMAIN, Reference.MODEL_TEXTURE_PATH + "launcher_screen_0.png");
    public static final ResourceLocation TEXTURE_FILE_1 = new ResourceLocation(Reference.DOMAIN, Reference.MODEL_TEXTURE_PATH + "launcher_screen_1.png");
    public static final ResourceLocation TEXTURE_FILE_2 = new ResourceLocation(Reference.DOMAIN, Reference.MODEL_TEXTURE_PATH + "launcher_screen_2.png");
    public static final ResourceLocation TEXTURE_FILE_3 = new ResourceLocation(Reference.DOMAIN, Reference.MODEL_TEXTURE_PATH + "launcher_screen_3.png");
    public static final ResourceLocation TEXTURE_FILE_2_OVERLAY = new ResourceLocation(Reference.DOMAIN, Reference.MODEL_TEXTURE_PATH + "launcher_screen_2_overlay.png");

    public static final ModelLauncherScreenT1 MODEL_T1 = new ModelLauncherScreenT1();
    public static final ModelSecurityDesk MODEL_T3 = new ModelSecurityDesk();

    private static class LegacyModels
    {
        static final ModelLauncherScreenT2 SCREEN_T2 = new ModelLauncherScreenT2();
        static final ModelLauncherScreenT3 SCREEN_T3 = new ModelLauncherScreenT3();
    }

    @Override
    public void renderTileEntityAt(TileEntity var1, double x, double y, double z, float var8)
    {
        TileLauncherScreen tileEntity = (TileLauncherScreen) var1;

        GL11.glPushMatrix();
        GL11.glTranslatef((float) x + 0.5F, (float) y + 1.5F, (float) z + 0.5F);

        if (usesDeskModel(tileEntity.getTier()))
        {
            switch (tileEntity.facing)
            {
                case 3:
                    GL11.glRotatef(180F, 0.0F, 1.0F, 0.0F);
                    break;
                case 4:
                    GL11.glRotatef(90F, 0.0F, 1.0F, 0.0F);
                    break;
                case 5:
                    GL11.glRotatef(270F, 0.0F, 1.0F, 0.0F);
                    break;
            }

            GL11.glRotatef(180F, 0.0F, 0.0F, 1.0F);
            this.bindTexture(getTexture(tileEntity.getTier()));
            renderT3(field_147501_a.field_147553_e);
        }
        else
        {
            GL11.glRotatef(180F, 0.0F, 0.0F, 1.0F);

            switch (tileEntity.facing)
            {
                case 3:
                    GL11.glRotatef(180F, 0.0F, 180F, 1.0F);
                    break;
                case 4:
                    GL11.glRotatef(-90F, 0.0F, 180F, 1.0F);
                    break;
                case 5:
                    GL11.glRotatef(90F, 0.0F, 180F, 1.0F);
                    break;
            }

            this.bindTexture(getTexture(tileEntity.getTier()));
            renderPanel(tileEntity.getTier());
        }

        GL11.glPopMatrix();
    }

    public static ResourceLocation getTexture(int tier)
    {
        if (usesDeskModel(tier))
        {
            return tier == 3 ? TEXTURE_FILE_3 : TEXTURE_FILE_2;
        }
        if (ClientProxy.legacyModels)
        {
            return RenderLauncherBase.getTexture(tier);
        }
        return tier == 1 ? TEXTURE_FILE_1 : TEXTURE_FILE_0;
    }

    public static boolean usesDeskModel(int tier)
    {
        return tier == 3 || (tier == 2 && !ClientProxy.legacyModels);
    }

    public static void renderPanel(int tier)
    {
        if (ClientProxy.legacyModels && tier == 1)
        {
            LegacyModels.SCREEN_T2.render(0.0625F);
        }
        else if (ClientProxy.legacyModels && tier == 2)
        {
            LegacyModels.SCREEN_T3.render(0.0625F);
        }
        else
        {
            MODEL_T1.render(0.0625F);
        }
    }

    public static void renderT3(TextureManager textureManager)
    {
        ResourceLocation sharedOverlay = ModelSecurityDesk.OVERLAY;

        try
        {
            // ModelSecurityDesk is shared Core code. Swap its public overlay only
            // for this synchronous render so DefenseTech can supply its own screen
            // without requiring a new method in the installed Core jar.
            ModelSecurityDesk.OVERLAY = TEXTURE_FILE_2_OVERLAY;
            MODEL_T3.render(0.0625F, textureManager);
        }
        finally
        {
            ModelSecurityDesk.OVERLAY = sharedOverlay;
        }
    }

}
