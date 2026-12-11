package mekanism.generators.common.tile;

import io.netty.buffer.ByteBuf;
import javax.annotation.Nonnull;
import mekanism.api.TileNetworkList;
import mekanism.common.FluidSlot;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.GasTank;
import mekanism.api.gas.GasTankInfo;
import mekanism.api.gas.IGasHandler;
import mekanism.api.gas.IGasItem;
import mekanism.common.MekanismFluids;
import mekanism.common.MekanismItems;
import mekanism.common.base.FluidHandlerWrapper;
import mekanism.common.base.IComparatorSupport;
import mekanism.common.base.IFluidHandlerWrapper;
import mekanism.common.base.ISustainedData;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.config.GeneratorsConfig;
import mekanism.common.config.MekanismConfig;
import mekanism.common.recipe.BiofuelRecipes;
import mekanism.common.util.ChargeUtils;
import mekanism.common.util.GasUtils;
import mekanism.common.util.ItemDataUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.TileUtils;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fml.common.FMLCommonHandler;

public class TileEntityBioGenerator extends TileEntityGenerator implements IGasHandler, IFluidHandlerWrapper, ISustainedData, IComparatorSupport {

    private static final String[] methods = new String[]{"getEnergy", "getOutput", "getMaxEnergy", "getEnergyNeeded", "getBioFuel", "getBioFuelNeeded"};
    // Keep legacy fuel units separate so placed and packed generators retain their fuel across mode switches.
    public FluidSlot bioFuelSlot = new FluidSlot(24000, -1);
    private final GasTank fuelTank = new GasTank(18000);
    private int ticksOnCurrentUnit;

    private int currentRedstoneLevel;

    public TileEntityBioGenerator() {
        super("bio", "BioGenerator", 160000, MekanismConfig.current().generators.bioGeneration.val() * 2);
        inventory = NonNullList.withSize(2, ItemStack.EMPTY);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (world.isRemote) {
            return;
        }
        ChargeUtils.charge(1, this);
        fillFromItem();
        boolean running = canOperate();
        setActive(running);
        GeneratorsConfig config = MekanismConfig.current().generators;
        Gas gas = getFuelGas();
        double generation = config.bioGeneration.val() * (gas == MekanismFluids.Bioethanol ? config.ethanolMultiplier.val() : 1);
        output = generation * 2;
        if (running) {
            if (gas == null) {
                bioFuelSlot.setFluid(bioFuelSlot.fluidStored - 1);
            } else {
                int extraTicks = gas == MekanismFluids.Bioethanol ? config.ethanolDuration.val() : config.biogasDuration.val();
                if (ticksOnCurrentUnit >= extraTicks) {
                    fuelTank.draw(1, true);
                    ticksOnCurrentUnit = 0;
                } else {
                    ticksOnCurrentUnit++;
                }
            }
            setEnergy(electricityStored + generation);
        }
        int newRedstoneLevel = getRedstoneLevel();
        if (newRedstoneLevel != currentRedstoneLevel) {
            world.updateComparatorOutputLevel(pos, getBlockType());
            currentRedstoneLevel = newRedstoneLevel;
        }
    }

    private static boolean reworkedBiofuel() {
        return BiofuelRecipes.isReworked();
    }

    private static boolean isFuelGas(Gas gas) {
        return gas == MekanismFluids.Biomass || gas == MekanismFluids.Bioethanol;
    }

    private void fillFromItem() {
        ItemStack stack = inventory.get(0);
        if (stack.isEmpty()) {
            return;
        }
        if (reworkedBiofuel()) {
            if (stack.getItem() instanceof IGasItem && stack.getCount() == 1) {
                GasStack gas = ((IGasItem) stack.getItem()).getGas(stack);
                if (gas != null && isFuelGas(gas.getGas()) && fuelTank.canReceive(gas.getGas())) {
                    GasStack removed = GasUtils.removeGas(stack, gas.getGas(), fuelTank.getNeeded());
                    if (fuelTank.receive(removed, true) > 0) {
                        markDirty();
                    }
                }
            }
            return;
        }

        int available = bioFuelSlot.MAX_FLUID - bioFuelSlot.fluidStored;
        int fuel = getFuel(stack);
        if (fuel > 0 && fuel <= available) {
            bioFuelSlot.setFluid(bioFuelSlot.fluidStored + fuel);
            stack.shrink(1);
            markDirty();
        } else if (available > 0 && stack.getCount() == 1) {
            IFluidHandlerItem handler = FluidUtil.getFluidHandler(stack);
            if (handler != null) {
                FluidStack drained = handler.drain(new FluidStack(MekanismFluids.Bioethanol.getFluid(), available), true);
                if (drained != null && drained.amount > 0) {
                    bioFuelSlot.setFluid(bioFuelSlot.fluidStored + drained.amount);
                    inventory.set(0, handler.getContainer());
                    markDirty();
                }
            }
        }
    }

    @Override
    public boolean isItemValidForSlot(int slotID, @Nonnull ItemStack stack) {
        if (slotID == 0) {
            if (reworkedBiofuel()) {
                if (!(stack.getItem() instanceof IGasItem)) {
                    return false;
                }
                IGasItem item = (IGasItem) stack.getItem();
                GasStack gas = item.getGas(stack);
                return gas != null && isFuelGas(gas.getGas()) && item.canProvideGas(stack, gas.getGas());
            }
            if (getFuel(stack) > 0) {
                return true;
            }
            FluidStack fluid = FluidUtil.getFluidContained(stack);
            return fluid != null && fluid.getFluid() == MekanismFluids.Bioethanol.getFluid();
        }
        return slotID == 1 && ChargeUtils.canBeCharged(stack);
    }

    @Override
    public boolean canExtractItem(int slot, @Nonnull ItemStack stack, @Nonnull EnumFacing side) {
        return slot == 0 ? !isItemValidForSlot(0, stack) : ChargeUtils.canBeOutputted(stack, true);
    }

    public Gas getFuelGas() {
        return bioFuelSlot.fluidStored > 0 ? null : fuelTank.getGasType();
    }

    public int getFuelStored() {
        return bioFuelSlot.fluidStored > 0 ? bioFuelSlot.fluidStored : fuelTank.getStored();
    }

    private int displayedCapacity() {
        return bioFuelSlot.fluidStored > 0 || (fuelTank.getStored() == 0 && !reworkedBiofuel()) ? bioFuelSlot.MAX_FLUID : fuelTank.getMaxGas();
    }

    @Override
    public boolean canOperate() {
        return electricityStored < BASE_MAX_ENERGY && getFuelStored() > 0 && MekanismUtils.canFunction(this);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbtTags) {
        super.readFromNBT(nbtTags);
        bioFuelSlot.setFluid(nbtTags.getInteger("bioFuelStored"));
        readGasFuel(nbtTags);
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbtTags) {
        super.writeToNBT(nbtTags);
        nbtTags.setInteger("bioFuelStored", bioFuelSlot.fluidStored);
        writeGasFuel(nbtTags);
        return nbtTags;
    }

    public int getFuel(ItemStack itemstack) {
        return !reworkedBiofuel() && itemstack.getItem() == MekanismItems.BioFuel ? 200 : 0;
    }

    /**
     * Gets the scaled fuel level for the GUI.
     *
     * @param i - multiplier
     *
     * @return Scaled fuel level
     */
    public int getScaledFuelLevel(int i) {
        return getFuelStored() * i / displayedCapacity();
    }

    @Nonnull
    @Override
    public int[] getSlotsForFace(@Nonnull EnumFacing side) {
        return side == MekanismUtils.getRight(facing) ? new int[]{1} : new int[]{0};
    }

    @Override
    public boolean canSetFacing(@Nonnull EnumFacing facing) {
        return facing != EnumFacing.DOWN && facing != EnumFacing.UP;
    }

    @Override
    public void handlePacketData(ByteBuf dataStream) {
        super.handlePacketData(dataStream);
        if (FMLCommonHandler.instance().getEffectiveSide().isClient()) {
            bioFuelSlot.setFluid(dataStream.readInt());
            if (dataStream.isReadable()) {
                TileUtils.readTankData(dataStream, fuelTank);
                output = dataStream.readDouble();
            } else {
                fuelTank.setGas(null);
                output = MekanismConfig.current().generators.bioGeneration.val() * 2;
            }
        }
    }

    @Override
    public TileNetworkList getNetworkedData(TileNetworkList data) {
        super.getNetworkedData(data);
        data.add(bioFuelSlot.fluidStored);
        TileUtils.addTankData(data, fuelTank);
        data.add(output);
        return data;
    }

    @Override
    public String[] getMethods() {
        return methods;
    }

    @Override
    public Object[] invoke(int method, Object[] arguments) throws NoSuchMethodException {
        switch (method) {
            case 0:
                return new Object[]{electricityStored};
            case 1:
                return new Object[]{output};
            case 2:
                return new Object[]{BASE_MAX_ENERGY};
            case 3:
                return new Object[]{BASE_MAX_ENERGY - electricityStored};
            case 4:
                return new Object[]{getFuelStored()};
            case 5:
                return new Object[]{reworkedBiofuel() ? fuelTank.getNeeded() : bioFuelSlot.MAX_FLUID - bioFuelSlot.fluidStored};
            default:
                throw new NoSuchMethodException();
        }
    }

    @Override
    public int fill(EnumFacing from, @Nonnull FluidStack resource, boolean doFill) {
        if (!canFill(from, resource) || resource.amount <= 0) {
            return 0;
        }
        int received = Math.min(resource.amount, bioFuelSlot.MAX_FLUID - bioFuelSlot.fluidStored);
        if (doFill && received > 0) {
            bioFuelSlot.setFluid(bioFuelSlot.fluidStored + received);
            markDirty();
        }
        return received;
    }

    @Override
    public boolean canFill(EnumFacing side, @Nonnull FluidStack fluid) {
        return !reworkedBiofuel() && side != facing && fluid.getFluid() == MekanismFluids.Bioethanol.getFluid();
    }

    @Override
    public FluidTankInfo[] getTankInfo(EnumFacing side) {
        return side != facing ? getAllTanks() : new FluidTankInfo[0];
    }

    @Override
    public FluidTankInfo[] getAllTanks() {
        if (reworkedBiofuel()) {
            return new FluidTankInfo[0];
        }
        FluidStack contents = bioFuelSlot.fluidStored == 0 ? null : new FluidStack(MekanismFluids.Bioethanol.getFluid(), bioFuelSlot.fluidStored);
        return new FluidTankInfo[]{new FluidTankInfo(contents, bioFuelSlot.MAX_FLUID)};
    }

    @Override
    public int receiveGas(EnumFacing side, GasStack gas, boolean doTransfer) {
        if (gas == null || gas.amount <= 0 || !canReceiveGas(side, gas.getGas())) {
            return 0;
        }
        int received = fuelTank.receive(gas, doTransfer);
        if (doTransfer && received > 0) {
            markDirty();
        }
        return received;
    }

    @Override
    public boolean canReceiveGas(EnumFacing side, Gas gas) {
        return reworkedBiofuel() && side != facing && isFuelGas(gas) && fuelTank.canReceive(gas);
    }

    @Override
    public GasStack drawGas(EnumFacing side, int amount, boolean doTransfer) {
        return null;
    }

    @Override
    public boolean canDrawGas(EnumFacing side, Gas gas) {
        return false;
    }

    @Nonnull
    @Override
    public GasTankInfo[] getTankInfo() {
        return reworkedBiofuel() ? new GasTankInfo[]{fuelTank} : IGasHandler.NONE;
    }

    private void writeGasFuel(NBTTagCompound data) {
        data.setTag("fuelTank", fuelTank.write(new NBTTagCompound()));
        data.setInteger("bioBurnProgress", ticksOnCurrentUnit);
    }

    private void readGasFuel(NBTTagCompound data) {
        GasStack gas = GasStack.readFromNBT(data.getCompoundTag("fuelTank").getCompoundTag("stored"));
        fuelTank.setGas(gas != null && isFuelGas(gas.getGas()) ? gas : null);
        ticksOnCurrentUnit = fuelTank.getStored() == 0 ? 0 : Math.max(0, data.getInteger("bioBurnProgress"));
    }

    @Override
    public void writeSustainedData(ItemStack stack) {
        ItemDataUtils.setInt(stack, "fluidStored", bioFuelSlot.fluidStored);
        writeGasFuel(ItemDataUtils.getDataMap(stack));
    }

    @Override
    public void readSustainedData(ItemStack stack) {
        bioFuelSlot.setFluid(ItemDataUtils.getInt(stack, "fluidStored"));
        readGasFuel(ItemDataUtils.getDataMapIfPresentNN(stack));
    }

    @Override
    public boolean hasCapability(@Nonnull Capability<?> capability, EnumFacing side) {
        if (capability == Capabilities.GAS_HANDLER_CAPABILITY) {
            return side != facing && reworkedBiofuel();
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return side != facing && !reworkedBiofuel();
        }
        return super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, EnumFacing side) {
        if (capability == Capabilities.GAS_HANDLER_CAPABILITY) {
            return hasCapability(capability, side) ? Capabilities.GAS_HANDLER_CAPABILITY.cast(this) : null;
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return hasCapability(capability, side) ? CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(new FluidHandlerWrapper(this, side)) : null;
        }
        return super.getCapability(capability, side);
    }

    @Override
    public int getRedstoneLevel() {
        return Container.calcRedstoneFromInventory(this);
    }
}