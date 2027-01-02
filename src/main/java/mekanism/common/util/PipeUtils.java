package mekanism.common.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import mekanism.api.Coord4D;
import mekanism.api.transmitters.ITransmitterTile;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

public final class PipeUtils
{
	public static final FluidTankInfo[] EMPTY = new FluidTankInfo[] {};

	public static boolean isValidAcceptorOnSide(TileEntity tile, ForgeDirection side)
	{
		if(tile instanceof ITransmitterTile || !(tile instanceof IFluidHandler))
			return false;

		IFluidHandler container = (IFluidHandler)tile;
		FluidTankInfo[] infoArray = container.getTankInfo(side.getOpposite());

		if(container.canDrain(side.getOpposite(), FluidRegistry.WATER)
			|| container.canFill(side.getOpposite(), FluidRegistry.WATER)) //I hesitate to pass null to these.
		{
			return true;
		}
		else if(infoArray != null && infoArray.length > 0)
		{
			for(FluidTankInfo info : infoArray)
			{
				if(info != null)
				{
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * Gets all the acceptors around a tile entity.
	 * @param tileEntity - center tile entity
	 * @return array of IFluidHandlers
	 */
	public static IFluidHandler[] getConnectedAcceptors(TileEntity tileEntity)
	{
		return getConnectedAcceptors(tileEntity, Arrays.asList(ForgeDirection.VALID_DIRECTIONS));
	}

	private static IFluidHandler[] getConnectedAcceptors(TileEntity tileEntity, List<ForgeDirection> sides)
	{
		IFluidHandler[] acceptors = new IFluidHandler[] {null, null, null, null, null, null};

		for(ForgeDirection orientation : sides)
		{
			TileEntity acceptor = Coord4D.get(tileEntity).getFromSide(orientation).getTileEntity(tileEntity.getWorldObj());

			if(acceptor instanceof IFluidHandler)
			{
				acceptors[orientation.ordinal()] = (IFluidHandler)acceptor;
			}
		}

		return acceptors;
	}
	
	/**
	 * Emits fluid from a central block by splitting the received stack among the sides given.
	 * @param sides - the list of sides to output from
	 * @param stack - the stack to output
	 * @param from - the TileEntity to output from
	 * @return the amount of gas emitted
	 */
	public static int emit(List<ForgeDirection> sides, FluidStack stack, TileEntity from)
	{
		if(stack == null || stack.amount <= 0 || sides.isEmpty())
		{
			return 0;
		}
		
		List<ForgeDirection> availableAcceptors = new ArrayList<ForgeDirection>();
		IFluidHandler[] possibleAcceptors = getConnectedAcceptors(from, sides);
		
		for(int i = 0; i < possibleAcceptors.length; i++)
		{
			IFluidHandler handler = possibleAcceptors[i];
			
			if(handler != null && handler.canFill(ForgeDirection.getOrientation(i).getOpposite(), stack.getFluid()))
			{
				availableAcceptors.add(ForgeDirection.getOrientation(i));
			}
		}

		Collections.shuffle(availableAcceptors);

		int toSend = stack.amount;
		int prevSending = toSend;

		if(!availableAcceptors.isEmpty())
		{
			int divider = availableAcceptors.size();
			int remaining = toSend % divider;
			int sending = (toSend-remaining)/divider;

			for(ForgeDirection side : availableAcceptors)
			{
				int currentSending = sending;

				if(remaining > 0)
				{
					currentSending++;
					remaining--;
				}
				
				if(currentSending > 0)
				{
					IFluidHandler acceptor = possibleAcceptors[side.ordinal()];
					int accepted = acceptor.fill(side.getOpposite(), copy(stack, currentSending), true);
					toSend -= Math.max(0, Math.min(currentSending, accepted));
				}
			}
		}

		return prevSending-toSend;
	}
	
	public static FluidStack copy(FluidStack fluid, int amount)
	{
		FluidStack ret = fluid.copy();
		ret.amount = amount;
		
		return ret;
	}
}
