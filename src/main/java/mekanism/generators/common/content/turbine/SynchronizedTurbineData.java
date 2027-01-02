package mekanism.generators.common.content.turbine;

import mekanism.api.Coord4D;
import mekanism.api.MekanismConfig.general;
import mekanism.api.MekanismConfig.generators;
import mekanism.common.multiblock.SynchronizedData;
import mekanism.common.tile.TileEntityGasTank.GasMode;
import net.minecraftforge.fluids.FluidStack;

public class SynchronizedTurbineData extends SynchronizedData<SynchronizedTurbineData>
{
	public static final float ROTATION_THRESHOLD = 0.001F;
	private static final double DEGREES_PER_TICK = 512D / 20D;
	
	public FluidStack fluidStored;
	
	public FluidStack prevFluid;
	
	public double electricityStored;
	
	public GasMode dumpMode = GasMode.IDLE;
	
	public int blades;
	public int vents;
	public int coils;
	public int condensers;
	
	public int lowerVolume;
	
	public Coord4D complex;
	
	public int lastSteamInput;
	public int newSteamInput;
	
	public int flowRemaining;
	
	public int clientDispersers;
	public int clientFlow;
	public float clientRotation;

	// Each blade divides this angle by its layer number before wrapping at 360 degrees.
	private double rotorAngle;
	private double rotorStep;

	public void tickRotor()
	{
		rotorAngle += rotorStep;
		rotorStep = clientRotation * DEGREES_PER_TICK;
	}

	public double getRotorAngle(float partialTick)
	{
		return rotorAngle + rotorStep * partialTick;
	}
	
	public int getDispersers()
	{
		return (volLength-2)*(volWidth-2) - 1;
	}
	
    /** Same server-side flow limit for simulation and computer monitoring. */
    public double getMaxFlow() {
        return Math.min((double) lowerVolume * getDispersers() * generators.turbineDisperserGasFlow,
              (double) vents * generators.turbineVentGasFlow);
    }

	public double getEnergyPerSteam()
	{
		return (general.maxEnergyPerSteam / TurbineUpdateProtocol.MAX_BLADES) * Math.min(blades, coils * generators.turbineBladesPerCoil);
	}

	public int getFluidCapacity()
	{
		return lowerVolume*TurbineUpdateProtocol.FLUID_PER_TANK;
	}
	
	public int getCondensateCapacity()
	{
		return (int)Math.min(Integer.MAX_VALUE, (long)condensers * generators.condenserRate);
	}

	public double getEnergyCapacity()
	{
		return volume*16000000D; //16 MJ energy capacity per volume
	}
	
	public boolean needsRenderUpdate()
	{
		if((fluidStored == null && prevFluid != null) || (fluidStored != null && prevFluid == null))
		{
			return true;
		}
		
		if(fluidStored != null && prevFluid != null)
		{
			if((fluidStored.getFluid() != prevFluid.getFluid()) || (fluidStored.amount != prevFluid.amount))
			{
				return true;
			}
		}
		
		return false;
	}
}
