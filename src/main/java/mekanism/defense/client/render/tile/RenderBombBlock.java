package defense.client.render.tile;

import com.gtnewhorizons.angelica.api.ThreadSafeISBRH;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import defense.client.render.RenderUtils;
import defense.common.DefenseTech;
import defense.common.block.BlockExplosive;
import defense.common.explosive.Explosive;
import defense.common.explosive.ExplosiveRegistry;
import defense.common.tile.TileExplosive;

@SideOnly(Side.CLIENT)
@ThreadSafeISBRH(perThread = false)
public class RenderBombBlock extends TileEntitySpecialRenderer implements ISimpleBlockRenderingHandler
{
    public static final int ID = RenderingRegistry.getNextAvailableRenderId();

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelID, RenderBlocks renderer)
    {
        if(modelID == ID)
        {
            Explosive explosive = ExplosiveRegistry.get(metadata);

            if(explosive != null && explosive.getBlockModel() != null && explosive.getBlockResource() != null)
            {
                GL11.glPushMatrix();
                FMLClientHandler.instance().getClient().renderEngine.bindTexture(explosive.getBlockResource());

                if(explosive.usesTntBundleModel())
                {
                    // Match Mekanism's Obsidian TNT inventory transform. The
                    // tile transform places this model far outside an item slot.
                    GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
                    GL11.glRotatef(180.0F, 0.0F, -1.0F, 0.0F);
                    GL11.glTranslatef(0.0F, -1.0F, 0.0F);
                }
                else
                {
                    GL11.glTranslatef(0.0F, 1.5F, 0.0F);
                    GL11.glRotatef(180.0F, 0.0F, 0.0F, 1.0F);
                }

                explosive.getBlockModel().render(0.0625F);
                RenderUtils.setTerrainTexture();
                GL11.glPopMatrix();
            }
            else {
                try {
                    RenderUtils.renderNormalBlockAsItem(block, metadata, renderer);
                } catch(Exception e) {
                    DefenseTech.LOGGER.severe("Explosive Rendering Crash with: " + block + " and metadata: " + metadata);
                    e.printStackTrace();
                }
            }
        }
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess iBlockAccess, int x, int y, int z, Block block, int modelID, RenderBlocks renderer)
    {
        if(modelID == ID && block instanceof BlockExplosive)
        {
            TileEntity tileEntity = iBlockAccess.getTileEntity(x, y, z);

            if(tileEntity instanceof TileExplosive
                    && !((BlockExplosive)block).hasBlockModel(((TileExplosive)tileEntity).explosiveID))
            {
                return renderer.renderStandardBlock(block, x, y, z);
            }
        }

        return false;
    }

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float f)
    {
        if(tileEntity instanceof TileExplosive)
        {
            Explosive explosive = ExplosiveRegistry.get(((TileExplosive)tileEntity).explosiveID);

            if(explosive != null && explosive.getBlockModel() != null && explosive.getBlockResource() != null)
            {
                GL11.glPushMatrix();
                GL11.glTranslated(x + 0.5f, y + 1.5f, z + 0.5f);
                GL11.glRotatef(180f, 0f, 0f, 1f);
                FMLClientHandler.instance().getClient().renderEngine.bindTexture(explosive.getBlockResource());
                explosive.getBlockModel().render(0.0625f);
                RenderUtils.setTerrainTexture();
                GL11.glPopMatrix();
            }
        }
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId)
    {
        return true;
    }

    @Override
    public int getRenderId()
    {
        return ID;
    }
}
