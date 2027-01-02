package mekanism.generators.common.tile;

import io.netty.buffer.ByteBuf;

import java.util.ArrayList;

import mekanism.api.Coord4D;
import mekanism.api.MekanismConfig.generators;
import mekanism.api.MekanismConfig.mekce_generators;
import mekanism.common.Upgrade;
import mekanism.common.base.IBoundingBlock;
import mekanism.common.util.ChargeUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.generators.common.GeneratorsCommonProxy;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class TileEntityWindGenerator extends TileEntityGenerator implements IBoundingBlock
{
	// Same height scaling as the 1.12.2 Wind Generator.
	private static final double DEGREES_PER_TICK_AT_BUILD_HEIGHT = 32D;

	/** The angle the blades of this Wind Turbine are currently at. */
	public double angle;
	
	public float currentMultiplier;

	public TileEntityWindGenerator()
	{
		super("wind", "WindGenerator", 200000, (generators.windGenerationMax)*2, Upgrade.ENERGY);
	}

	@Override
	public boolean isItemValidForSlot(int slot, ItemStack stack)
	{
		return slot == 0 ? ChargeUtils.canBeCharged(stack) : super.isItemValidForSlot(slot, stack);
	}

	public double getProduction()
	{
		return getActive() ? generators.windGenerationMin * currentMultiplier * upgradeMultiplier : 0;
	}

	@Override
	public void onUpdate()
	{
		super.onUpdate();

		if(!worldObj.isRemote)
		{
			ChargeUtils.charge(0, this);
			
			if(ticker % 20 == 0)
			{
				currentMultiplier = getMultiplier();
			}
			
			setActive(currentMultiplier > 0 && MekanismUtils.canFunction(this));
			if(getActive() && getEnergy() < getMaxEnergy())
			{
				setEnergy(electricityStored + getProduction());
			}
		}
		else
		{
			angle = getAngle(1F);
		}
	}

	public double getAngle(float partialTick)
	{
		double speed = (yCoord + 4D) / 256D * DEGREES_PER_TICK_AT_BUILD_HEIGHT;
		return getActive() ? (angle + speed * partialTick) % 360D : angle;
	}
	
	@Override
	public void handlePacketData(ByteBuf dataStream)
	{
		super.handlePacketData(dataStream);

		if(worldObj.isRemote)
		{
			currentMultiplier = dataStream.readFloat();
		}
	}

	@Override
	public ArrayList getNetworkedData(ArrayList data)
	{
		super.getNetworkedData(data);

		data.add(currentMultiplier);

		return data;
	}

	/** Determines the current output multiplier, taking sky visibility and height into account. **/
	public float getMultiplier()
	{
		if (!isInWhitelistedDimension())
		{
			return 0;
		}
		if(worldObj.canBlockSeeTheSky(xCoord, yCoord+4, zCoord)) 
		{
			final float minY = (float)generators.windGenerationMinY;
			final float maxY = (float)generators.windGenerationMaxY;
			final float minG = (float)generators.windGenerationMin;
			final float maxG = (float)generators.windGenerationMax;

			final float slope = (maxG - minG) / (maxY - minY);
			final float intercept = minG - slope * minY;

			final float clampedY = Math.min(maxY, Math.max(minY, (float)(yCoord+4)));
			final float toGen = slope * clampedY + intercept;

			return toGen / minG;
		} 
		else {
			return 0;
		}
	}
	public boolean isInWhitelistedDimension()
	{
		if (!mekce_generators.enableWindmillWhitelist)
		{
			return true;
		}
		if (GeneratorsCommonProxy.dimid != null && GeneratorsCommonProxy.dimid.contains(worldObj.provider.dimensionId)){
			//System.out.println("Windmill can operate");
			return true;
		}
		//System.out.println("Windmill has no wind");
		return false;
	}
	
	@Override
	@SideOnly(Side.CLIENT)
	public float getVolume()
	{
		return 1.5F*super.getVolume();
	}

    private static final String[] methods = new String[] {"getEnergy", "getOutput", "getMaxEnergy", "getEnergyNeeded", "getMultiplier"};

	@Override
	public String[] getMethods()
	{
		return methods;
	}

	@Override
	public Object[] invoke(int method, Object[] arguments) throws Exception
	{
		switch(method)
		{
			case 0:
				return new Object[] {electricityStored};
			case 1:
				return new Object[] {getMaxOutput()};
			case 2:
				return new Object[] {getMaxEnergy()};
			case 3:
				return new Object[] {getMaxEnergy() - electricityStored};
			case 4:
				return new Object[] {getMultiplier()};
			default:
				throw new NoSuchMethodException();
		}
	}

	@Override
	public boolean canOperate()
	{
		return electricityStored < getMaxEnergy() && getMultiplier() > 0 && MekanismUtils.canFunction(this);
	}

	@Override
	public void onPlace()
	{
		Coord4D pos = Coord4D.get(this);
		MekanismUtils.makeBoundingBlock(worldObj, pos.getFromSide(ForgeDirection.UP, 1), pos);
		MekanismUtils.makeBoundingBlock(worldObj, pos.getFromSide(ForgeDirection.UP, 2), pos);
		MekanismUtils.makeBoundingBlock(worldObj, pos.getFromSide(ForgeDirection.UP, 3), pos);
		MekanismUtils.makeBoundingBlock(worldObj, pos.getFromSide(ForgeDirection.UP, 4), pos);
	}

	@Override
	public void onBreak()
	{
		worldObj.setBlockToAir(xCoord, yCoord+1, zCoord);
		worldObj.setBlockToAir(xCoord, yCoord+2, zCoord);
		worldObj.setBlockToAir(xCoord, yCoord+3, zCoord);
		worldObj.setBlockToAir(xCoord, yCoord+4, zCoord);

		worldObj.setBlockToAir(xCoord, yCoord, zCoord);
	}

	@Override
	public boolean renderUpdate()
	{
		return false;
	}

	@Override
	public boolean lightUpdate()
	{
		return false;
	}
}
