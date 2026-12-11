package defense.client.render.tile;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import defense.client.ClientProxy;
import defense.client.model.tile.ModelLauncherBaseT1;
import defense.client.model.tile.ModelLauncherBaseT2;
import defense.client.model.tile.ModelLauncherBaseT3;
import defense.client.model.tile.ModelLauncherRailT1;
import defense.client.model.tile.ModelLauncherRailT2;
import defense.client.model.tile.ModelLauncherRailT3;
import defense.common.Reference;
import defense.common.tile.TileLauncherBase;
import mekanism.common.Tier.BaseTier;

@SideOnly(Side.CLIENT)
public class RenderLauncherBase extends TileEntitySpecialRenderer
{
    public static final ResourceLocation TEXTURE_FILE_0 = new ResourceLocation(Reference.DOMAIN, Reference.MODEL_TEXTURE_PATH + "launcher_0.png");
    public static final ResourceLocation TEXTURE_FILE_1 = new ResourceLocation(Reference.DOMAIN, Reference.MODEL_TEXTURE_PATH + "launcher_1.png");
    public static final ResourceLocation TEXTURE_FILE_2 = new ResourceLocation(Reference.DOMAIN, Reference.MODEL_TEXTURE_PATH + "launcher_2.png");
    public static final ResourceLocation TEXTURE_FILE_3 = new ResourceLocation(Reference.DOMAIN, Reference.MODEL_TEXTURE_PATH + "launcher_3.png");

    public static final ModelLauncherBaseT1 MODEL_BASE = new ModelLauncherBaseT1();
    public static final ModelLauncherRailT1 MODEL_RAIL = new ModelLauncherRailT1();

    private static class LegacyModels
    {
        static final ModelLauncherBaseT2 BASE_T2 = new ModelLauncherBaseT2();
        static final ModelLauncherRailT2 RAIL_T2 = new ModelLauncherRailT2();
        static final ModelLauncherBaseT3 BASE_T3 = new ModelLauncherBaseT3();
        static final ModelLauncherRailT3 RAIL_T3 = new ModelLauncherRailT3();
    }

    @Override
    public void renderTileEntityAt(TileEntity tileentity, double x, double y, double z, float f)
    {
        TileLauncherBase tileEntity = (TileLauncherBase) tileentity;

        GL11.glPushMatrix();
        float scale = tileEntity.getTier() == BaseTier.ULTIMATE.ordinal() ? 2F : 1F;
        GL11.glTranslated(x + 0.5F * scale, y + 1.5F * scale, z + 0.5F * scale);
        GL11.glScalef(scale, scale, scale);
        GL11.glDisable(GL11.GL_CULL_FACE);

        GL11.glRotatef(180F, 0.0F, 0.0F, 1.0F);

        ForgeDirection side = ForgeDirection.getOrientation(tileEntity.facing);
        
        if (side != ForgeDirection.NORTH && side != ForgeDirection.SOUTH)
        {
            GL11.glRotatef(90F, 0F, 1F, 0F);
        }

        this.bindTexture(getTexture(tileEntity.getTier()));
        renderBase(tileEntity.getTier());

        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }

    public static void renderBase(int tier)
    {
        if (ClientProxy.legacyModels && tier == 1)
        {
            LegacyModels.BASE_T2.render(0.0625F);
            LegacyModels.RAIL_T2.render(0.0625F);
            GL11.glRotatef(180F, 0F, 180F, 1F);
            LegacyModels.RAIL_T2.render(0.0625F);
        }
        else if (ClientProxy.legacyModels && tier == 2)
        {
            LegacyModels.BASE_T3.render(0.0625F);
            LegacyModels.RAIL_T3.render(0.0625F);
            GL11.glRotatef(180F, 0F, 180F, 1F);
            LegacyModels.RAIL_T3.render(0.0625F);
        }
        else
        {
            MODEL_BASE.render(0.0625F);
            MODEL_RAIL.render(0.0625F);
        }
    }

    public static ResourceLocation getTexture(int tier)
    {
        switch (tier)
        {
            case 1:
                return TEXTURE_FILE_1;
            case 2:
                return TEXTURE_FILE_2;
            case 3:
                return TEXTURE_FILE_3;
            default:
                return TEXTURE_FILE_0;
        }
    }
}
