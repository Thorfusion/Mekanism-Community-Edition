package mekanism.generators.client.render;

import mekanism.common.util.MekanismUtils;
import mekanism.common.util.MekanismUtils.ResourceType;
import mekanism.generators.client.model.ModelTurbine;
import mekanism.generators.common.content.turbine.SynchronizedTurbineData;
import mekanism.generators.common.tile.turbine.TileEntityTurbineRotor;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class RenderTurbineRotor extends TileEntitySpecialRenderer
{
	static SynchronizedTurbineData renderingTurbine;
	
	private ModelTurbine model = new ModelTurbine();
	
	@Override
	public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTick)
	{
		renderAModelAt((TileEntityTurbineRotor)tileEntity, x, y, z, partialTick);
	}

	private void renderAModelAt(TileEntityTurbineRotor tileEntity, double x, double y, double z, float partialTick)
	{
		if(tileEntity.multiblockUUID != null && renderingTurbine == null)
		{
			return;
		}
		
		GL11.glPushMatrix();
		
		bindTexture(MekanismUtils.getResource(ResourceType.RENDER, "Turbine.png"));
		
		int baseIndex = Math.max(0, tileEntity.clientIndex) * 2;
		double angle = renderingTurbine == null ? 0 : renderingTurbine.getRotorAngle(partialTick);

		if(tileEntity.getHousedBlades() > 0)
		{
			GL11.glPushMatrix();
			GL11.glTranslated(x + 0.5, y - 1, z + 0.5);
			GL11.glRotatef((float)(angle / (baseIndex + 1) % 360), 0.0F, 1.0F, 0.0F);
			model.render(0.0625F, baseIndex);
			GL11.glPopMatrix();
		}
		
		if(tileEntity.getHousedBlades() == 2)
		{
			GL11.glPushMatrix();
			GL11.glTranslated(x + 0.5, y - 0.5, z + 0.5);
			GL11.glRotatef((float)(angle / (baseIndex + 2) % 360), 0.0F, 1.0F, 0.0F);
			model.render(0.0625F, baseIndex+1);
			GL11.glPopMatrix();
		}
		
		GL11.glPopMatrix();
	}
}
