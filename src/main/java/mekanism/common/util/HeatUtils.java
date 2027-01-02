package mekanism.common.util;

import mekanism.api.IHeatTransfer;
import mekanism.api.transmitters.ITransmitterTile;
import net.minecraftforge.common.util.ForgeDirection;

public class HeatUtils
{
	public static double[] simulate(IHeatTransfer source)
{
		double[] losses = new double[2];
		for(ForgeDirection side : ForgeDirection.VALID_DIRECTIONS)
		{
			IHeatTransfer sink = source.getAdjacent(side);
			double heat = source.getTemp() / getResistance(source, side, sink);
			transfer(source, side, sink, heat, losses);
		}
		return losses;
	}

	public static double getResistance(IHeatTransfer source, ForgeDirection side, IHeatTransfer sink)
	{
		double resistance = sink == null ? IHeatTransfer.AIR_INVERSE_COEFFICIENT + source.getInsulationCoefficient(side)
			  : sink.getInverseConductionCoefficient();
		return resistance + source.getInverseConductionCoefficient();
	}

	public static void transfer(IHeatTransfer source, ForgeDirection side, IHeatTransfer sink, double heat, double[] losses)
	{
		source.transferHeatTo(-heat);
		if(sink == null)
		{
			losses[1] += heat;
			return;
		}
		sink.transferHeatTo(heat);
		if(!(sink instanceof ITransmitterTile))
		{
			losses[0] += heat;
		}
	}
}
