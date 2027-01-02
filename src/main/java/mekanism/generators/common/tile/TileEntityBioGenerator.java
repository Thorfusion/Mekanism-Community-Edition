package mekanism.generators.common.tile;

import io.netty.buffer.ByteBuf;

import java.util.ArrayList;

import javax.annotation.Nonnull;

import mekanism.api.MekanismConfig;
import mekanism.api.MekanismConfig.generators;
import mekanism.api.MekanismConfig.mekce_generators;
import mekanism.api.gas.*;
import mekanism.common.MekanismItems;
import mekanism.common.Upgrade;
import mekanism.common.base.ISustainedData;
import mekanism.common.util.ChargeUtils;
import mekanism.common.util.MekanismUtils;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

public class TileEntityBioGenerator extends TileEntityGenerator implements IGasHandler, IGasTankInfoProvider, ITubeConnection, ISustainedData, IFluidHandler
{
	/** The maximum amount of gas this block can store. */
	public int MAX_GAS = 18000;
	public double producingEnergy;
	public int gasDuration;
	private static final int LEGACY_CAPACITY = 24000;
	private int legacyFuel;


	public GasTank fuelTank;


	public TileEntityBioGenerator()
	{
		super("bio", "BioGenerator", 180000, generators.bioGeneration * mekce_generators.ethanolMultiplier * 2, Upgrade.SPEED);
		fuelTank = new GasTank(MAX_GAS);
	}

	@Override
	public void onUpdate() {
		super.onUpdate();
		if (worldObj.isRemote) {
			return;
		}
		ChargeUtils.charge(1, this);
		loadFuelItem();
		double generation = getGenerationRate();
		int ticks = canOperate() && generation > 0 ? burnFuelTick() : 0;
		output = generation * 2;
		producingEnergy = generation * ticks;
		setActive(ticks > 0);
		if (ticks > 0) {
			setEnergy(getEnergy() + producingEnergy);
		}
	}

	private void loadFuelItem() {
		ItemStack stack = inventory[0];
		if (stack == null) {
			return;
		}
		if (canAcceptLegacyFuel()) {
			int units = legacyItemFuel(stack);
			if (units > 0 && units <= LEGACY_CAPACITY - legacyFuel) {
				ItemStack empty = FluidContainerRegistry.drainFluidContainer(stack);
				if (empty == null && stack.getItem().hasContainerItem(stack)) {
					empty = stack.getItem().getContainerItem(stack);
				}
				// A single fuel slot cannot return an empty container alongside other filled ones.
				if (empty != null && stack.stackSize != 1) {
					return;
				}
				legacyFuel += units;
				if (--stack.stackSize == 0) {
					inventory[0] = empty;
				}
				markDirty();
			}
		} else if (MekanismConfig.mekce.reworkedBiofuel && legacyFuel == 0 && stack.getItem() instanceof IGasItem) {
			GasStack contents = ((IGasItem) stack.getItem()).getGas(stack);
			if (contents != null && isValidGas(contents.getGas()) && fuelTank.canReceive(contents.getGas())) {
				GasStack removed = GasTransmission.removeGas(stack, contents.getGas(), fuelTank.getNeeded());
				if (fuelTank.receive(removed, true) > 0) {
					markDirty();
				}
			}
		}
	}

	int burnFuelTick() {
		if (legacyFuel > 0) {
			int ticks = getBurnTicks(1, legacyFuel, getGenerationRate(), true);
			legacyFuel -= ticks;
			return ticks;
		}

		long duration = 1L + Math.max(0, getFuelType() == 1 ? mekce_generators.ethanolDuration : mekce_generators.biogasDuration);
		// The saved duration is the number of ticks left in the first unit.
		long progress = gasDuration > 0 ? Math.max(0, duration - gasDuration) : 0;
		int ticks = getBurnTicks(1, fuelTank.getStored() * duration - progress, getGenerationRate(), true);
		progress += ticks;
		fuelTank.draw((int) (progress / duration), true);
		gasDuration = (int) ((duration - progress % duration) % duration);
		return ticks;
	}

	private static int legacyItemFuel(ItemStack stack) {
		if (stack.getItem() == MekanismItems.BioFuel) {
			return 200;
		}
		FluidStack fluid = FluidContainerRegistry.getFluidForFilledItem(stack);
		return fluid != null && fluid.getFluid() == FluidRegistry.getFluid("bioethanol") ? fluid.amount : 0;
	}

	private boolean canAcceptLegacyFuel() {
		return !MekanismConfig.mekce.reworkedBiofuel && fuelTank.getStored() == 0;
	}

	public boolean usesLegacyFuel() {
		return legacyFuel > 0 || canAcceptLegacyFuel();
	}

	public int getStoredFuel() {
		return usesLegacyFuel() ? legacyFuel : fuelTank.getStored();
	}

	public int getFuelCapacity() {
		return usesLegacyFuel() ? LEGACY_CAPACITY : fuelTank.getMaxGas();
	}

	public double getGenerationRate() {
		return generators.bioGeneration * (usesLegacyFuel() || fuelTank.getStored() == 0 ? 1 : getMultiplier(fuelTank.getGasType()));
	}
	@Override
	public boolean isItemValidForSlot(int slotID, ItemStack itemstack)
	{
		if(slotID == 0)
		{
			if (!MekanismConfig.mekce.reworkedBiofuel) {
				return legacyItemFuel(itemstack) > 0;
			}
			return itemstack.getItem() instanceof IGasItem && ((IGasItem)itemstack.getItem()).getGas(itemstack) != null &&
					isValidGas((((IGasItem)itemstack.getItem()).getGas(itemstack).getGas()));
		}
		else if(slotID == 1)
		{
			return ChargeUtils.canBeCharged(itemstack);
		}

		return super.isItemValidForSlot(slotID, itemstack);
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
			return FluidContainerRegistry.isEmptyContainer(itemstack) ||
					(itemstack.getItem() instanceof IGasItem && ((IGasItem)itemstack.getItem()).getGas(itemstack) == null);
		}

		return false;
	}

	@Override
	public boolean canOperate()
	{
		return getStoredFuel() > 0 && electricityStored < getMaxEnergy() && MekanismUtils.canFunction(this);
	}

	@Override
	public int[] getAccessibleSlotsFromSide(int side)
	{
		return ForgeDirection.getOrientation(side) == MekanismUtils.getRight(facing) ? new int[] {1} : new int[] {0};
	}

	@Override
	public void readFromNBT(NBTTagCompound nbtTags)
	{
		super.readFromNBT(nbtTags);

		readFuel(nbtTags, "bioFuelStored");
	}

	@Override
	public void writeToNBT(NBTTagCompound nbtTags)
	{
		super.writeToNBT(nbtTags);

		writeFuel(nbtTags, "bioFuelStored");
	}

	public double getMultiplier(Gas gas)
	{
		if (gas == GasRegistry.getGas("bioethanol")) {

			return mekce_generators.ethanolMultiplier;
		}
		return 1;
	}

	public int getFuelType()
	{
		if (fuelTank.getStored() > 0) {
			Gas gas = fuelTank.getGas().getGas();
			if (isValidGas(gas) && gas == GasRegistry.getGas("bioethanol"))
					return 1;
		}
		return 0; //Biogas
	}

	/**
	 * Gets the scaled fuel level for the GUI.
	 * @param i - multiplier
	 * @return
	 */
	public int getScaledFuelLevel(int i)
	{
		return getStoredFuel()*i / getFuelCapacity();
	}

	@Override
	public boolean canSetFacing(int facing)
	{
		return facing != 0 && facing != 1;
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

			output = dataStream.readDouble();
			legacyFuel = dataStream.isReadable(4) ? dataStream.readInt() : 0;
			producingEnergy = dataStream.isReadable(8) ? dataStream.readDouble() : 0;
		}
	}

	public boolean isValidGas(Gas gas)
	{
		if (gas != null) {
			if (gas == GasRegistry.getGas("biomass") || gas == GasRegistry.getGas("bioethanol")) {
				return true;
			}
		}
		return false;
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

		data.add(output);
		data.add(legacyFuel);
		data.add(producingEnergy);

		return data;
	}
    private static final String[] methods = new String[] {"getEnergy", "getOutput", "getMaxEnergy", "getEnergyNeeded", "getBioFuel", "getBioFuelNeeded"};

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
				return new Object[] {getStoredFuel()};
			case 5:
				return new Object[] {getFuelCapacity() - getStoredFuel()};
			default:
				throw new NoSuchMethodException();
		}
	}

	@Override
	public boolean canReceiveGas(ForgeDirection side, Gas type)
	{
		return MekanismConfig.mekce.reworkedBiofuel && legacyFuel == 0 && isValidGas(type) && fuelTank.canReceive(type)
				&& side != ForgeDirection.getOrientation(facing);
	}

	@Override
	public int receiveGas(ForgeDirection side, GasStack stack, boolean doTransfer) {
		boolean isTankEmpty = (fuelTank.getGas() == null);

		if(stack != null && canReceiveGas(side, stack.getGas()))
		{
			int fuelReceived = fuelTank.receive(stack, doTransfer);

			if (doTransfer && fuelReceived > 0) {
				if (isTankEmpty) {
					output = generators.bioGeneration * getMultiplier(stack.getGas()) * 2;
				}
				markDirty();
			}

			return fuelReceived;
		}

		return 0;
	}

	@Override
	public int receiveGas(ForgeDirection side, GasStack stack) {
		return receiveGas(side, stack, true);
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
		return MekanismConfig.mekce.reworkedBiofuel && side != ForgeDirection.getOrientation(facing);
	}
	@Override
	public void writeSustainedData(ItemStack itemStack) {
		writeFuel(itemStack.stackTagCompound, "fluidStored");
	}

	@Override
	public void readSustainedData(ItemStack itemStack) {
		readFuel(itemStack.stackTagCompound, "fluidStored");
	}

	private void writeFuel(NBTTagCompound tag, String legacyKey) {
		tag.setTag("fuelTank", fuelTank.write(new NBTTagCompound()));
		tag.setInteger(legacyKey, legacyFuel);
		tag.setInteger("bioBurnTicks", gasDuration);
	}

	private void readFuel(NBTTagCompound tag, String legacyKey) {
		fuelTank.setGas(null);
		fuelTank.read(tag.getCompoundTag("fuelTank"));
		if (fuelTank.getStored() <= 0) {
			fuelTank.setGas(null);
		}
		legacyFuel = Math.max(0, Math.min(LEGACY_CAPACITY, tag.getInteger(legacyKey)));
		gasDuration = fuelTank.getStored() > 0 ? Math.max(0, tag.getInteger("bioBurnTicks")) : 0;
		output = getGenerationRate() * 2;
	}

	@Override
	public boolean canFill(ForgeDirection from, Fluid fluid) {
		return canAcceptLegacyFuel() && fluid != null && fluid == FluidRegistry.getFluid("bioethanol")
				&& from != ForgeDirection.getOrientation(facing);
	}

	@Override
	public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
		if (resource == null || resource.amount <= 0 || !canFill(from, resource.getFluid())) {
			return 0;
		}
		int accepted = Math.min(resource.amount, LEGACY_CAPACITY - legacyFuel);
		if (doFill && accepted > 0) {
			legacyFuel += accepted;
			markDirty();
		}
		return accepted;
	}

	@Override
	public boolean canDrain(ForgeDirection from, Fluid fluid) {
		return false;
	}

	@Override
	public FluidStack drain(ForgeDirection from, int amount, boolean doDrain) {
		return null;
	}

	@Override
	public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
		return null;
	}

	@Override
	public FluidTankInfo[] getTankInfo(ForgeDirection from) {
		Fluid fluid = FluidRegistry.getFluid("bioethanol");
		if (!canFill(from, fluid)) {
			return new FluidTankInfo[0];
		}
		return new FluidTankInfo[] {new FluidTankInfo(legacyFuel == 0 ? null : new FluidStack(fluid, legacyFuel), LEGACY_CAPACITY)};
	}
}
