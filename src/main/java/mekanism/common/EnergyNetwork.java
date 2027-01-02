package mekanism.common;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.Set;

import mekanism.api.Chunk3D;
import mekanism.api.Coord4D;
import mekanism.api.MekanismConfig.mekce;
import mekanism.api.MekanismConfig.mekce_client;
import mekanism.api.energy.EnergyStack;
import mekanism.api.transmitters.DynamicNetwork;
import mekanism.api.transmitters.IGridTransmitter;
import mekanism.common.base.EnergyAcceptorWrapper;
import mekanism.common.multipart.MultipartTransmitter;
import mekanism.common.multipart.PartUniversalCable;
import mekanism.common.util.MekanismUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.Event;

public class EnergyNetwork extends DynamicNetwork<EnergyAcceptorWrapper, EnergyNetwork>
{
	private static final int UNIVERSAL_CABLE_VISUAL_UPDATE_TICKS = 10;
	private static final int SHARE_SAVE_INTERVAL_TICKS = 20;
	private static final int ENERGY_DISTRIBUTION_PASSES = 2;
	private static final Comparator<AcceptorTarget> ACCEPTOR_DEMAND_COMPARATOR = new Comparator<AcceptorTarget>()
	{
		@Override
		public int compare(AcceptorTarget first, AcceptorTarget second)
		{
			return Double.compare(first.remainingDemand, second.remainingDemand);
		}
	};

	private double lastPowerScale = 0;
	private double joulesTransmitted = 0;
	private double jouleBufferLastTick = 0;
	private int visualUpdateDelay = 0;
	private int shareSaveDelay = 0;
	private int nextTargetOffset;
	private long cableStorageCapacity;
	private int storageMembers;

	public double clientEnergyScale = 0;
	public double currentPower = 0;

	public EnergyStack buffer = new EnergyStack(0);

	public EnergyNetwork() {}

	public EnergyNetwork(Collection<EnergyNetwork> networks)
	{
		for(EnergyNetwork net : networks)
		{
			if(net != null)
			{
				currentPower = Math.max(currentPower, net.currentPower);

				if(net.jouleBufferLastTick > jouleBufferLastTick || net.clientEnergyScale > clientEnergyScale)
				{
					clientEnergyScale = net.clientEnergyScale;
					jouleBufferLastTick = net.jouleBufferLastTick;
					joulesTransmitted = net.joulesTransmitted;
					lastPowerScale = net.lastPowerScale;
				}

				buffer.amount += net.buffer.amount;

				adoptTransmittersAndAcceptorsFrom(net);
				net.deregister();
			}
		}

		register();
	}
	
	public static double round(double d)
	{
		return Math.round(d * 10000) / 10000D;
	}

	@Override
	public void absorbBuffer(IGridTransmitter<EnergyAcceptorWrapper, EnergyNetwork> transmitter)
	{
		EnergyStack energy = (EnergyStack)transmitter.getBuffer();
		buffer.amount += energy.amount;
		energy.amount = 0;
	}

	@Override
	public void clampBuffer()
	{
		// A mixed-tier split can inherit more than its input limit but still fit in its cables.
		buffer.amount = Math.max(0, Math.min(buffer.amount, getCableStorageCapacity()));
	}

	@Override
	protected void updateMeanCapacity()
	{
        int numCables = transmitters.size();
		storageMembers = numCables;
		cableStorageCapacity = 0;

		if(numCables == 0)
		{
			meanCapacity = 0;
			return;
		}

        double reciprocalSum = 0;
        
        for(IGridTransmitter<EnergyAcceptorWrapper, EnergyNetwork> cable : transmitters)
        {
            reciprocalSum += 1.0/(double)cable.getCapacity();
			cableStorageCapacity += cable.getCapacity();
        }

		meanCapacity = (double)numCables / reciprocalSum;
	}

	@Override
	public synchronized void updateCapacity()
	{
		updateMeanCapacity();
		capacity = (int)Math.min(Integer.MAX_VALUE, getCapacityAsDouble());
	}

	public double getCapacityAsDouble()
	{
		return meanCapacity * transmitters.size();
	}

	private long getCableStorageCapacity()
	{
		if(storageMembers != transmitters.size())
		{
			updateCapacity();
		}
		return cableStorageCapacity;
	}

	public double getSaveShare(int cableCapacity)
	{
		long total = getCableStorageCapacity();
		return total == 0 ? 0 : (buffer.amount / total) * cableCapacity;
	}

	@Override
	public void removeTransmitter(IGridTransmitter<EnergyAcceptorWrapper, EnergyNetwork> cable)
	{
		int size = transmitters.size();
		super.removeTransmitter(cable);
		if(storageMembers == size && transmitters.size() < size)
		{
			storageMembers--;
			cableStorageCapacity -= cable.getCapacity();
		}
	}
    
	public double getEnergyNeeded()
	{
		if(FMLCommonHandler.instance().getEffectiveSide().isClient())
		{
			return 0;
		}

		return Math.max(0, getCapacityAsDouble()-buffer.amount);
	}

	public double tickEmit(double energyToSend)
	{
		if(FMLCommonHandler.instance().getEffectiveSide().isClient())
		{
			return 0;
		}

		double sent = doEmit(energyToSend);
		joulesTransmitted = sent;
		
		return sent;
	}

	public double emit(double energyToSend, boolean doEmit)
	{
		double toUse = Math.min(getEnergyNeeded(), energyToSend);
		
		if(doEmit)
		{
			buffer.amount += toUse;
		}
		
		return energyToSend-toUse;
	}

	/**
	 * @return sent
	 */
	public double doEmit(double energyToSend)
	{
		if(energyToSend <= 0 || possibleAcceptors.isEmpty())
		{
			return 0;
		}

		List<AcceptorTarget> targets = new ArrayList<>(possibleAcceptors.size());

		for(Entry<Coord4D, EnergyAcceptorWrapper> entry : possibleAcceptors.entrySet())
		{
			EnergyAcceptorWrapper acceptor = entry.getValue();
			EnumSet<ForgeDirection> sides = acceptorDirections.get(entry.getKey());

			if(acceptor == null || sides == null || sides.isEmpty())
			{
				continue;
			}

			for(ForgeDirection side : sides)
			{
				if(!acceptor.canReceiveEnergy(side))
				{
					continue;
				}

				double demand = acceptor.simulateEnergyToAcceptor(side, energyToSend);

				if(demand > 0 && !Double.isNaN(demand))
				{
					targets.add(new AcceptorTarget(acceptor, side, Math.min(demand, energyToSend)));
					break;
				}
			}
		}

		if(targets.size() > 1)
		{
			// Stable demand sorting preserves this rotation for equal-demand receivers.
			// When the offer is one whole RF, the last of those receivers gets the remainder.
			Collections.rotate(targets, nextTargetOffset);
			nextTargetOffset = (nextTargetOffset + 1) % targets.size();
			Collections.sort(targets, ACCEPTOR_DEMAND_COMPARATOR);
		}

		double remaining = energyToSend;

		for(int pass = 0; pass < ENERGY_DISTRIBUTION_PASSES && remaining > 0; pass++)
		{
			int targetsRemaining = 0;

			for(AcceptorTarget target : targets)
			{
				if(target.remainingDemand > 0)
				{
					targetsRemaining++;
				}
			}

			if(targetsRemaining == 0)
			{
				break;
			}

			for(AcceptorTarget target : targets)
			{
				if(target.remainingDemand <= 0)
				{
					continue;
				}

				double offer = Math.min(target.remainingDemand, remaining / targetsRemaining);
				double accepted = target.acceptor.transferEnergyToAcceptor(target.side, offer);

				if(!Double.isNaN(accepted) && accepted > 0)
				{
					double transferred = Math.min(offer, accepted);
					remaining -= transferred;
					target.remainingDemand -= transferred;
				}

				targetsRemaining--;
			}
		}

		return energyToSend - remaining;
	}

	@Override
	public Set<EnergyAcceptorWrapper> getAcceptors(Object data)
	{
		Set<EnergyAcceptorWrapper> toReturn = new HashSet<>();

		if(FMLCommonHandler.instance().getEffectiveSide().isClient())
		{
			return toReturn;
		}

		for(Entry<Coord4D, EnergyAcceptorWrapper> entry : possibleAcceptors.entrySet())
		{
			Coord4D coord = entry.getKey();
			EnumSet<ForgeDirection> sides = acceptorDirections.get(coord);

			if(sides == null || sides.isEmpty())
			{
				continue;
			}

			EnergyAcceptorWrapper acceptor = entry.getValue();

			if(acceptor != null)
			{
				for(ForgeDirection side : sides)
				{
					if(acceptor.canReceiveEnergy(side) && acceptor.needsEnergy(side))
					{
						toReturn.add(acceptor);
						break;
					}
				}
			}
		}

		return toReturn;
	}

	public static class EnergyTransferEvent extends Event
	{
		public final EnergyNetwork energyNetwork;

		public final double power;

		public EnergyTransferEvent(EnergyNetwork network, double currentPower)
		{
			energyNetwork = network;
			power = currentPower;
		}
	}

	@Override
	public String toString()
	{
		return "[EnergyNetwork] " + transmitters.size() + " transmitters, " + possibleAcceptors.size() + " acceptors.";
	}

	@Override
	public void onUpdate()
	{
		super.onUpdate();

		clearJoulesTransmitted();

		if(!mekce.disableUniversalCableServerVisualUpdates)
		{
			double currentPowerScale = getPowerScale();

			if(Math.abs(currentPowerScale-lastPowerScale) > 0.01 || (currentPowerScale != lastPowerScale && (currentPowerScale == 0 || currentPowerScale == 1)))
			{
				needsUpdate = true;
			}

			if(needsUpdate)
			{
				visualUpdateDelay++;

				if(visualUpdateDelay >= UNIVERSAL_CABLE_VISUAL_UPDATE_TICKS)
				{
					MinecraftForge.EVENT_BUS.post(new EnergyTransferEvent(this, currentPowerScale));
					lastPowerScale = currentPowerScale;
					needsUpdate = false;
					visualUpdateDelay = 0;
				}
			}
			else {
				visualUpdateDelay = 0;
			}
		}
		else {
			needsUpdate = false;
			visualUpdateDelay = 0;
		}

		if(buffer.amount > 0)
		{
			buffer.amount -= tickEmit(buffer.amount);
		}

		shareSaveDelay++;

		if(shareSaveDelay >= SHARE_SAVE_INTERVAL_TICKS)
		{
			flushPendingSaves();
			shareSaveDelay = 0;
		}
	}

	private void updateClientPower()
	{
		if(mekce_client.opaqueTransmitters || mekce_client.opaqueUniversalCable)
		{
			currentPower = 0;
			return;
		}

		double targetPower = mekce.disableUniversalCableServerVisualUpdates ? 1 : clientEnergyScale;

		if(Math.abs(currentPower - targetPower) > 0.01)
		{
			currentPower = (9 * currentPower + targetPower) / 10;
		}
		else {
			currentPower = targetPower;
		}
	}

	@Override
	public void clientTick()
	{
		updateClientPower();
	}

	@Override
	protected void flushPendingSaves()
	{
		for(IGridTransmitter<EnergyAcceptorWrapper, EnergyNetwork> transmitter : transmitters)
		{
			transmitter.updateShare();
		}

		onSharesUpdated();
	}

	@Override
	protected void onSharesUpdated()
	{
		Set<Chunk3D> dirtyChunks = new HashSet<>();

		for(IGridTransmitter<EnergyAcceptorWrapper, EnergyNetwork> transmitter : transmitters)
		{
			if(transmitter instanceof MultipartTransmitter && ((MultipartTransmitter)transmitter).getPart() instanceof PartUniversalCable)
			{
				PartUniversalCable cable = (PartUniversalCable)((MultipartTransmitter)transmitter).getPart();

				if(cable.flushShareSave() && dirtyChunks.add(transmitter.coord().getChunk3D()))
				{
					MekanismUtils.saveChunk(cable.tile());
				}
			}
		}
	}

	public double getPowerScale()
	{
		double networkCapacity = getCapacityAsDouble();
		return Math.max(jouleBufferLastTick == 0 ? 0 : Math.min(Math.ceil(Math.log10(getPower())*2)/10, 1), networkCapacity == 0 ? 0 : buffer.amount/networkCapacity);
	}

	public void clearJoulesTransmitted()
	{
		jouleBufferLastTick = buffer.amount;
		joulesTransmitted = 0;
	}

	public double getLastTransfer()
	{
		return joulesTransmitted;
	}

	public double getPower()
	{
		return jouleBufferLastTick * 20;
	}

	@Override
	public String getNeededInfo()
	{
		return MekanismUtils.getEnergyDisplay(getEnergyNeeded());
	}

	@Override
	public String getStoredInfo()
	{
		return MekanismUtils.getEnergyDisplay(buffer.amount);
	}

	@Override
	public String getFlowInfo()
	{
		return MekanismUtils.getEnergyDisplay(joulesTransmitted) + "/t";
	}

	private static class AcceptorTarget
	{
		private final EnergyAcceptorWrapper acceptor;
		private final ForgeDirection side;
		private double remainingDemand;

		private AcceptorTarget(EnergyAcceptorWrapper acceptor, ForgeDirection side, double demand)
		{
			this.acceptor = acceptor;
			this.side = side;
			remainingDemand = demand;
		}
	}
}
