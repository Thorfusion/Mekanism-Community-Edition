package mekanism.generators.common.tile;

import io.netty.buffer.ByteBuf;

import java.util.ArrayList;

import javax.annotation.Nonnull;

import mekanism.api.MekanismConfig.general;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.GasTank;
import mekanism.api.gas.GasTankInfo;
import mekanism.api.gas.GasTransmission;
import mekanism.api.gas.IGasHandler;
import mekanism.api.gas.IGasItem;
import mekanism.api.gas.IGasTankInfoProvider;
import mekanism.api.gas.ITubeConnection;
import mekanism.common.FuelHandler;
import mekanism.common.FuelHandler.FuelGas;
import mekanism.common.Upgrade;
import mekanism.common.base.ISustainedData;
import mekanism.common.util.ChargeUtils;
import mekanism.common.util.MekanismUtils;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

public class TileEntityGasGenerator extends TileEntityGenerator implements IGasHandler, IGasTankInfoProvider, ITubeConnection, ISustainedData
{
	/** The maximum amount of gas this block can store. */
	public int MAX_GAS = 18000;

	/** The tank this block is storing fuel in. */
	public GasTank fuelTank;

	public int burnTicks = 0;
	public int maxBurnTicks;
	public double generationRate = 0;
	
	public int clientUsed;

	public TileEntityGasGenerator()
	{
		super("gas", "GasGenerator", general.FROM_H2*100, general.FROM_H2*2, Upgrade.SPEED);
		fuelTank = new GasTank(MAX_GAS);
	}

	@Override
	public void onUpdate()
	{
		super.onUpdate();
		
		if(!worldObj.isRemote)
		{
			ChargeUtils.charge(1, this);

			if(inventory[0] != null && fuelTank.getStored() < MAX_GAS)
			{
				Gas gasType = null;
				
				if(fuelTank.getStored() > 0 && fuelTank.getGas() != null)
				{
					gasType = fuelTank.getGas().getGas();
				}
				else if(inventory[0] != null && inventory[0].getItem() instanceof IGasItem)
				{
					GasStack gas = ((IGasItem)inventory[0].getItem()).getGas(inventory[0]);

					if(gas != null && FuelHandler.getFuel(gas.getGas()) != null)
					{
						gasType = gas.getGas();
					}
				}
				
				if(gasType != null && FuelHandler.getFuel(gasType) != null)
				{
					GasStack removed = GasTransmission.removeGas(inventory[0], gasType, fuelTank.getNeeded());
					boolean isTankEmpty = (fuelTank.getGas() == null);
					
					int fuelReceived = fuelTank.receive(removed, true);
					
					if(fuelReceived > 0 && isTankEmpty)
					{
						output = FuelHandler.getFuel(fuelTank.getGas().getGas()).energyPerTick * 2;
					}
				}
			}
			
			clientUsed = 0;
			if(fuelTank.getStored() == 0)
			{
				reset();
			}
			if(canOperate())
			{
				FuelGas fuel = FuelHandler.getFuel(fuelTank.getGasType());
				if(fuel != null && fuel.burnTicks > 0 && fuel.energyPerTick > 0)
				{
					maxBurnTicks = fuel.burnTicks;
					generationRate = fuel.energyPerTick;
					clientUsed = getToUse(true);
					if(clientUsed > 0)
					{
						// Keep a partially burned unit in the tank until its last tick.
						long progress = (long) burnTicks + clientUsed;
						fuelTank.draw((int) (progress / maxBurnTicks), true);
						burnTicks = (int) (progress % maxBurnTicks);
						setEnergy(getEnergy() + generationRate * clientUsed);
					}
				}
			}
			setActive(clientUsed > 0);
		}
	}
	
	public void reset()
	{
		burnTicks = 0;
		maxBurnTicks = 0;
		generationRate = 0;
		output = general.FROM_H2*2;
		fuelTank.setGas(null);
	}
	
	public int getToUse()
	{
		return getToUse(false);
	}

	private int getToUse(boolean consume)
	{
		if(generationRate <= 0 || fuelTank.getStored() == 0)
		{
			return 0;
		}
		int rate = (int) Math.ceil(256D * fuelTank.getStored() / fuelTank.getMaxGas());
		long available = (long) fuelTank.getStored() * maxBurnTicks - burnTicks;
		return getBurnTicks(rate, available, generationRate, consume);
	}

	@Override
	public double getMaxOutput()
	{
		return Math.max(super.getMaxOutput(), generationRate * clientUsed * 2);
	}

	@Override
	public boolean canExtractItem(int slotID, ItemStack itemstack, int side)
	{
		if(slotID == 1)
		{
			return ChargeUtils.canBeOutputted(itemstack, true);
		}
		else if(slotID == 0)
		{
			return (itemstack.getItem() instanceof IGasItem && ((IGasItem)itemstack.getItem()).getGas(itemstack) == null);
		}

		return false;
	}

	@Override
	public boolean isItemValidForSlot(int slotID, ItemStack itemstack)
	{
		if(slotID == 0)
		{
			return itemstack.getItem() instanceof IGasItem && ((IGasItem)itemstack.getItem()).getGas(itemstack) != null &&
					FuelHandler.getFuel((((IGasItem)itemstack.getItem()).getGas(itemstack).getGas())) != null;
		}
		else if(slotID == 1)
		{
			return ChargeUtils.canBeCharged(itemstack);
		}

		return super.isItemValidForSlot(slotID, itemstack);
	}

	@Override
	public int[] getAccessibleSlotsFromSide(int side)
	{
		return ForgeDirection.getOrientation(side) == MekanismUtils.getRight(facing) ? new int[] {1} : new int[] {0};
	}

	@Override
	public boolean canOperate()
	{
		return fuelTank.getStored() > 0 && MekanismUtils.canFunction(this);
	}

	/**
	 * Gets the scaled gas level for the GUI.
	 * @param i - multiplier
	 * @return
	 */
	public int getScaledGasLevel(int i)
	{
		return fuelTank.getStored()*i / MAX_GAS;
	}

    private static final String[] methods = new String[] {"getEnergy", "getOutput", "getMaxEnergy", "getEnergyNeeded", "getGas", "getGasNeeded"};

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
				return new Object[] {getEnergy()};
			case 1:
				return new Object[] {getMaxOutput()};
			case 2:
				return new Object[] {getMaxEnergy()};
			case 3:
				return new Object[] {getMaxEnergy()-getEnergy()};
			case 4:
				return new Object[] {fuelTank.getStored()};
			case 5:
				return new Object[] {fuelTank.getNeeded()};
			default:
				throw new NoSuchMethodException();
		}
	}

	@Override
	public void handlePacketData(ByteBuf dataStream)
	{
		super.handlePacketData(dataStream);
		
		if(worldObj.isRemote)
		{
			if(dataStream.readBoolean())
			{
				fuelTank.setGas(new GasStack(GasRegistry.getGas(dataStream.readInt()), dataStream.readInt()));
			}
			else {
				fuelTank.setGas(null);
			}
			
			generationRate = dataStream.readDouble();
			output = dataStream.readDouble();
			clientUsed = dataStream.readInt();
		}
	}

	@Override
	public ArrayList getNetworkedData(ArrayList data)
	{
		super.getNetworkedData(data);
		
		if(fuelTank.getGas() != null)
		{
			data.add(true);
			data.add(fuelTank.getGas().getGas().getID());
			data.add(fuelTank.getStored());
		}
		else {
			data.add(false);
		}
		
		data.add(generationRate);
		data.add(output);
		data.add(clientUsed);
		
		return data;
	}

	@Override
	public int receiveGas(ForgeDirection side, GasStack stack, boolean doTransfer)
	{
		boolean isTankEmpty = (fuelTank.getGas() == null);
		
		if(canReceiveGas(side, stack.getGas()) && (isTankEmpty || fuelTank.getGas().isGasEqual(stack)))
		{
			int fuelReceived = fuelTank.receive(stack, doTransfer);
			
			if(doTransfer && isTankEmpty && fuelReceived > 0) 
			{
				output = FuelHandler.getFuel(fuelTank.getGas().getGas()).energyPerTick*2;
			}
			
			return fuelReceived;
		}

		return 0;
	}

	@Override
	public int receiveGas(ForgeDirection side, GasStack stack)
	{
		return receiveGas(side, stack, true);
	}

	private NBTTagCompound writeFuel()
	{
		NBTTagCompound tag = fuelTank.write(new NBTTagCompound());
		tag.setInteger("burnProgress", burnTicks);
		return tag;
	}

	private void readFuel(NBTTagCompound tag)
	{
		fuelTank.read(tag);
		FuelGas fuel = fuelTank.getStored() > 0 ? FuelHandler.getFuel(fuelTank.getGasType()) : null;
		if(fuel != null)
		{
			output = fuel.energyPerTick * 2;
			burnTicks = Math.max(0, Math.min(tag.getInteger("burnProgress"), fuel.burnTicks - 1));
		}
	}

	@Override
	public void readFromNBT(NBTTagCompound nbtTags)
	{
		super.readFromNBT(nbtTags);

		readFuel(nbtTags.getCompoundTag("fuelTank"));
	}

	@Override
	public void writeToNBT(NBTTagCompound nbtTags)
	{
		super.writeToNBT(nbtTags);

		nbtTags.setTag("fuelTank", writeFuel());
	}

	@Override
	public boolean canReceiveGas(ForgeDirection side, Gas type)
	{
		return FuelHandler.getFuel(type) != null && side != ForgeDirection.getOrientation(facing);
	}

	@Override
	public GasStack drawGas(ForgeDirection side, int amount, boolean doTransfer)
	{
		return null;
	}

	@Override
	public GasStack drawGas(ForgeDirection side, int amount)
	{
		return drawGas(side, amount, true);
	}

	@Override
	public boolean canDrawGas(ForgeDirection side, Gas type)
	{
		return false;
	}

	@Override
	@Nonnull
	public GasTankInfo[] getTankInfo()
	{
		return new GasTankInfo[] {fuelTank};
	}

	@Override
	public boolean canTubeConnect(ForgeDirection side)
	{
		return side != ForgeDirection.getOrientation(facing);
	}

	@Override
	public void writeSustainedData(ItemStack itemStack)
	{
		if(fuelTank != null)
		{
			itemStack.stackTagCompound.setTag("fuelTank", writeFuel());
		}
	}

	@Override
	public void readSustainedData(ItemStack itemStack) 
	{
		if(itemStack.stackTagCompound.hasKey("fuelTank"))
		{
			readFuel(itemStack.stackTagCompound.getCompoundTag("fuelTank"));
		}
	}
}
