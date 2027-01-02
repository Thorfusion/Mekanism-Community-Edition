package mekanism.generators.common.tile;

import io.netty.buffer.ByteBuf;

import java.util.ArrayList;

import mekanism.api.Coord4D;
import mekanism.api.IHeatTransfer;
import mekanism.api.MekanismConfig.generators;
import mekanism.common.Upgrade;
import mekanism.common.base.ISustainedData;
import mekanism.common.util.ChargeUtils;
import mekanism.common.util.FluidContainerUtils;
import mekanism.common.util.FluidContainerUtils.FluidChecker;
import mekanism.common.util.HeatUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.PipeUtils;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.fluids.IFluidHandler;

public class TileEntityHeatGenerator extends TileEntityGenerator implements IFluidHandler, ISustainedData, IHeatTransfer
{
	/** The FluidTank for this generator. */
	public FluidTank lavaTank = new FluidTank(24000);

	public double temperature = 0;

	public double thermalEfficiency = 0.5D;

	public double invHeatCapacity = 1;

	public double heatToAbsorb = 0;
	
	public double producingEnergy;
	
	public double lastTransferLoss;
	public double lastEnvironmentLoss;

	public TileEntityHeatGenerator()
	{
		super("heat", "HeatGenerator", 160000, generators.heatGeneration*2, Upgrade.SPEED);
	}

	@Override
	public void onUpdate()
	{
		super.onUpdate();

		if(!worldObj.isRemote)
		{
			ChargeUtils.charge(1, this);

			if(inventory[0] != null)
			{
				FluidStack fluid = FluidContainerRegistry.getFluidForFilledItem(inventory[0]);
				
				if(inventory[0].getItem() instanceof IFluidContainerItem)
				{
					lavaTank.fill(FluidContainerUtils.extractFluid(lavaTank, inventory[0], FluidChecker.check(FluidRegistry.LAVA)), true);
				}
				else if(fluid != null)
				{
					if(fluid != null && fluid.getFluidID() == FluidRegistry.LAVA.getID())
					{
						if(lavaTank.getFluid() == null || lavaTank.getFluid().amount+fluid.amount <= lavaTank.getCapacity())
						{
							lavaTank.fill(fluid, true);
	
							if(inventory[0].getItem().getContainerItem(inventory[0]) != null)
							{
								inventory[0] = inventory[0].getItem().getContainerItem(inventory[0]);
							}
							else {
								inventory[0].stackSize--;
							}
	
							if(inventory[0].stackSize == 0)
							{
								inventory[0] = null;
							}
						}
					}
				}
				else {
					int fuel = getFuel(inventory[0]);

					if(fuel > 0)
					{
						int fuelNeeded = lavaTank.getCapacity() - (lavaTank.getFluid() != null ? lavaTank.getFluid().amount : 0);

						if(fuel <= fuelNeeded)
						{
							lavaTank.fill(new FluidStack(FluidRegistry.LAVA, fuel), true);

							if(inventory[0].getItem().getContainerItem(inventory[0]) != null)
							{
								inventory[0] = inventory[0].getItem().getContainerItem(inventory[0]);
							}
							else {
								inventory[0].stackSize--;
							}

							if(inventory[0].stackSize == 0)
							{
								inventory[0] = null;
							}
						}
					}
				}
			}
			
			double prev = getEnergy();

			transferHeatTo(getBoost());
			double heat = generators.heatGeneration;
			int ticks = canOperate() && heat > 0 ? getBurnTicks(1, lavaTank.getFluidAmount() / generators.heatGenerationFluidRate, heat, true) : 0;
			setActive(ticks > 0);
			if(ticks > 0)
			{
				lavaTank.drain(ticks * generators.heatGenerationFluidRate, true);
			}

			if(ticks == 1)
{
				transferHeatTo(heat);
			}
			double[] loss = ticks > 1 ? simulateBurns(ticks, heat) : simulateHeat();
			applyTemperatureChange();
			lastTransferLoss = loss[0];
			lastEnvironmentLoss = loss[1];
			producingEnergy = getEnergy()-prev;
		}
	}

	@Override
	public boolean isItemValidForSlot(int slotID, ItemStack itemstack)
	{
		if(slotID == 0)
		{
			return getFuel(itemstack) > 0 || (FluidContainerRegistry.getFluidForFilledItem(itemstack) != null && FluidContainerRegistry.getFluidForFilledItem(itemstack).getFluidID() == FluidRegistry.LAVA.getID());
		}
		else if(slotID == 1)
		{
			return ChargeUtils.canBeCharged(itemstack);
		}

		return super.isItemValidForSlot(slotID, itemstack);
	}

	@Override
	public boolean canOperate()
	{
		return electricityStored < getMaxEnergy() && generators.heatGenerationFluidRate > 0
			&& lavaTank.getFluidAmount() >= generators.heatGenerationFluidRate && MekanismUtils.canFunction(this);
	}

	@Override
	public void readFromNBT(NBTTagCompound nbtTags)
	{
		super.readFromNBT(nbtTags);

		if(nbtTags.hasKey("lavaTank"))
		{
			lavaTank.readFromNBT(nbtTags.getCompoundTag("lavaTank"));
		}
	}

	@Override
	public void writeToNBT(NBTTagCompound nbtTags)
	{
		super.writeToNBT(nbtTags);

		if(lavaTank.getFluid() != null)
		{
			nbtTags.setTag("lavaTank", lavaTank.writeToNBT(new NBTTagCompound()));
		}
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
			return FluidContainerRegistry.isEmptyContainer(itemstack);
		}

		return false;
	}

	public double getBoost()
	{
		int lavaBoost = 0;
		double netherBoost = 0D;

		for(ForgeDirection side : ForgeDirection.VALID_DIRECTIONS)
		{
			Coord4D coord = Coord4D.get(this).getFromSide(side);
			
			if(isLava(coord.xCoord, coord.yCoord, coord.zCoord))
			{
				lavaBoost++;
			}
		}

		if(worldObj.provider.dimensionId == -1)
		{
			netherBoost = generators.heatGenerationNether;
		}

		return (generators.heatGenerationLava * lavaBoost) + netherBoost;
	}
	
	private boolean isLava(int x, int y, int z)
	{
		return worldObj.getBlock(x, y, z) == Blocks.lava;
	}

	public int getFuel(ItemStack itemstack)
	{
		if(itemstack.getItem() == Items.lava_bucket)
		{
			return 1000;
		}

		return TileEntityFurnace.getItemBurnTime(itemstack)/2;
	}

	@Override
	public int[] getAccessibleSlotsFromSide(int side)
	{
		return ForgeDirection.getOrientation(side) == MekanismUtils.getRight(facing) ? new int[] {1} : new int[] {0};
	}

	/**
	 * Gets the scaled fuel level for the GUI.
	 * @param i - multiplier
	 * @return
	 */
	public int getScaledFuelLevel(int i)
	{
		return (lavaTank.getFluid() != null ? lavaTank.getFluid().amount : 0)*i / lavaTank.getCapacity();
	}

	@Override
	public void handlePacketData(ByteBuf dataStream)
	{
		super.handlePacketData(dataStream);
		
		if(worldObj.isRemote)
		{
			producingEnergy = dataStream.readDouble();
			
			lastTransferLoss = dataStream.readDouble();
			lastEnvironmentLoss = dataStream.readDouble();
	
			int amount = dataStream.readInt();
	
			if(amount != 0)
			{
				lavaTank.setFluid(new FluidStack(FluidRegistry.LAVA, amount));
			}
			else {
				lavaTank.setFluid(null);
			}
		}
	}

	@Override
	public ArrayList getNetworkedData(ArrayList data)
	{
		super.getNetworkedData(data);
		
		data.add(producingEnergy);
		
		data.add(lastTransferLoss);
		data.add(lastEnvironmentLoss);

		if(lavaTank.getFluid() != null)
		{
			data.add(lavaTank.getFluid().amount);
		}
		else {
			data.add(0);
		}

		return data;
	}

    private static final String[] methods = new String[] {"getEnergy", "getOutput", "getMaxEnergy", "getEnergyNeeded", "getFuel", "getFuelNeeded"};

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
				return new Object[] {lavaTank.getFluid() != null ? lavaTank.getFluid().amount : 0};
			case 5:
				return new Object[] {lavaTank.getCapacity()-(lavaTank.getFluid() != null ? lavaTank.getFluid().amount : 0)};
			default:
				throw new NoSuchMethodException();
		}
	}

	@Override
	public int fill(ForgeDirection from, FluidStack resource, boolean doFill)
	{
		if(resource.getFluidID() == FluidRegistry.LAVA.getID() && from != ForgeDirection.getOrientation(facing))
		{
			return lavaTank.fill(resource, doFill);
		}

		return 0;
	}

	@Override
	public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain)
	{
		return null;
	}

	@Override
	public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain)
	{
		return null;
	}

	@Override
	public boolean canFill(ForgeDirection from, Fluid fluid)
	{
		return fluid == FluidRegistry.LAVA && from != ForgeDirection.getOrientation(facing);
	}

	@Override
	public boolean canDrain(ForgeDirection from, Fluid fluid)
	{
		return false;
	}

	@Override
	public FluidTankInfo[] getTankInfo(ForgeDirection from)
	{
		if(from == ForgeDirection.getOrientation(facing))
		{
			return PipeUtils.EMPTY;
		}
		
		return new FluidTankInfo[] {lavaTank.getInfo()};
	}

	@Override
	public void writeSustainedData(ItemStack itemStack) 
	{
		if(lavaTank.getFluid() != null)
		{
			itemStack.stackTagCompound.setTag("lavaTank", lavaTank.getFluid().writeToNBT(new NBTTagCompound()));
		}
	}

	@Override
	public void readSustainedData(ItemStack itemStack) 
	{
		lavaTank.setFluid(FluidStack.loadFluidStackFromNBT(itemStack.stackTagCompound.getCompoundTag("lavaTank")));
	}

	@Override
	public double getTemp()
	{
		return temperature;
	}

	@Override
	public double getInverseConductionCoefficient()
	{
		return 1;
	}

	@Override
	public double getInsulationCoefficient(ForgeDirection side)
	{
		return canConnectHeat(side) ? 0 : 10000;
	}

	@Override
	public void transferHeatTo(double heat)
	{
		heatToAbsorb += heat;
	}

	@Override
	public double[] simulateHeat()
{
		if(temperature > 0)
		{
			transferHeatTo(-thermalEfficiency * temperature);
			setEnergy(getEnergy() + workAt(temperature));
		}
		return HeatUtils.simulate(this);
	}

	private double workAt(double temp)
	{
		return temp > 0 ? thermalEfficiency * temp * (temp / (temp + IHeatTransfer.AMBIENT_TEMP)) : 0;
	}

	private static double geometricSum(double ratio, double power, int count)
{
		return ratio == 1 ? count : (1 - power) / (1 - ratio);
	}

	private double[] simulateBurns(int ticks, double heat)
	{
		// Only the bottom can connect to a heat sink. The other five faces lose heat to air.
		IHeatTransfer below = getAdjacent(ForgeDirection.DOWN);
		double bottom = 1 / HeatUtils.getResistance(this, ForgeDirection.DOWN, below);
		double air = 5 / HeatUtils.getResistance(this, ForgeDirection.UP, null);
		double cooling = thermalEfficiency + bottom + air;

		// After the first burn (including passive and incoming heat once), the distance
		// from equilibrium decays geometrically. Sum it for a single heat transfer.
		double equilibrium = heat / cooling;
		double first = temperature + invHeatCapacity * (heatToAbsorb + heat - cooling * temperature);
		double retained = 1 - cooling * invHeatCapacity;
		double offset = (first - equilibrium) * retained;
		int remaining = ticks - 2;
		double totalTemp = temperature + first + remaining * equilibrium;
		double work = workAt(temperature) + workAt(first) + remaining * workAt(equilibrium);
		// At steady temperature, skip the transient calculation entirely.
		if(remaining > 0 && Math.abs(offset) > 1E-9)
		{
			double power = Math.pow(retained, remaining);
			double sum = geometricSum(retained, power, remaining);
			totalTemp += offset * sum;

			// Work is nonlinear. For offset x, the remaining correction to the
			// linear term is proportional to x^2 / (base + x). Use its x^2-weighted
			// mean offset so short burns also stay close to single-burn efficiency.
			double squares = geometricSum(retained * retained, power * power, remaining);
			double cubes = geometricSum(retained * retained * retained, power * power * power, remaining);
			double base = equilibrium + IHeatTransfer.AMBIENT_TEMP;
			double ratio = IHeatTransfer.AMBIENT_TEMP / base;
			double correction = (1 - ratio * ratio) * offset * sum
				  + ratio * ratio * offset * offset * squares / (base + offset * cubes / squares);
			work += thermalEfficiency * correction;
		}
		setEnergy(getEnergy() + work);
		transferHeatTo(ticks * heat - thermalEfficiency * totalTemp);
		double[] losses = new double[2];
		HeatUtils.transfer(this, ForgeDirection.DOWN, below, bottom * totalTemp, losses);
		HeatUtils.transfer(this, ForgeDirection.UP, null, air * totalTemp, losses);
		return losses;
	}

	@Override
	public double applyTemperatureChange()
	{
		if (heatToAbsorb < 0) { // Heat subtraction
			double newTemperature = temperature + (invHeatCapacity * heatToAbsorb);
			temperature = newTemperature >= 0.01 ? newTemperature : 0.0;
		} else {
			temperature += invHeatCapacity * heatToAbsorb;
		}

		heatToAbsorb = 0;
		return temperature;
	}

	@Override
	public boolean canConnectHeat(ForgeDirection side)
	{
		if(generators.heatGenEnable == true){
		return side == ForgeDirection.DOWN;
		}else {
		return side == ForgeDirection.UNKNOWN;
		}
	}

	@Override
	public IHeatTransfer getAdjacent(ForgeDirection side)
	{
		if(canConnectHeat(side))
		{
			TileEntity adj = Coord4D.get(this).getFromSide(side).getTileEntity(worldObj);
			
			if(adj instanceof IHeatTransfer)
			{
				return (IHeatTransfer)adj;
			}
		}
		
		return null;
	}
}
