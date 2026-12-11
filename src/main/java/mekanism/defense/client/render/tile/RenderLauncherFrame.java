package defense.client.render.tile;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import defense.client.model.tile.ModelLauncherFrame;
import defense.common.Reference;
import defense.common.tile.TileLauncherFrame;
import mekanism.common.Tier.BaseTier;

@SideOnly(Side.CLIENT)
public class RenderLauncherFrame extends TileEntitySpecialRenderer
{
    public static final ModelLauncherFrame MODEL = new ModelLauncherFrame();
    public static final ResourceLocation TEXTURE_FILE = new ResourceLocation(Reference.DOMAIN, Reference.MODEL_TEXTURE_PATH + "launcher_0.png");

    public static ResourceLocation getTexture(int tier)
    {
        return tier == BaseTier.ULTIMATE.ordinal() ? RenderLauncherBase.TEXTURE_FILE_3 : TEXTURE_FILE;
    }

    @Override
    public void renderTileEntityAt(TileEntity var1, double x, double y, double z, float var8)
    {
        TileLauncherFrame tileEntity = (TileLauncherFrame) var1;

        if (tileEntity != null && tileEntity.getWorldObj() != null)
        {
            GL11.glPushMatrix();
            float scale = tileEntity.getTier() == BaseTier.ULTIMATE.ordinal() ? 2F : 1F;
            GL11.glTranslated(x + 0.5F * scale, y + 1.25F * scale, z + 0.5F * scale);
            GL11.glScalef(scale, 0.85F * scale, scale);
            GL11.glDisable(GL11.GL_CULL_FACE);

            this.bindTexture(getTexture(tileEntity.getTier()));
            GL11.glRotatef(180F, 0.0F, 0.0F, 1.0F);
            
            ForgeDirection side = ForgeDirection.getOrientation(tileEntity.facing);
            
            if (side != ForgeDirection.NORTH && side != ForgeDirection.SOUTH)
            {
                GL11.glRotatef(90F, 0.0F, 1.0F, 0.0F);
            }

            MODEL.render(0.0625F);

            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glPopMatrix();
        }
    }

}
