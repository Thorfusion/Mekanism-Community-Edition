package mekanism.common.tile;

import io.netty.buffer.ByteBuf;
import java.util.List;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import mekanism.api.TileNetworkList;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.GasTank;
import mekanism.api.gas.GasTankInfo;
import mekanism.api.gas.IGasHandler;
import mekanism.api.gas.IGasItem;
import mekanism.common.Mekanism;
import mekanism.common.recipe.RotaryRecipes;
import mekanism.common.Upgrade;
import mekanism.common.Upgrade.IUpgradeInfoHandler;
import mekanism.common.base.FluidHandlerWrapper;
import mekanism.common.base.IComparatorSupport;
import mekanism.common.base.IFluidHandlerWrapper;
import mekanism.common.base.ISustainedData;
import mekanism.common.base.ITankManager;
import mekanism.common.block.states.BlockStateMachine.MachineType;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.network.PacketTileEntity.TileEntityMessage;
import mekanism.common.tile.prefab.TileEntityMachine;
import mekanism.common.util.ChargeUtils;
import mekanism.common.util.FluidContainerUtils;
import mekanism.common.util.ItemDataUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.PipeUtils;
import mekanism.common.util.TileUtils;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.common.FMLCommonHandler;

public class TileEntityRotaryCondensentrator extends TileEntityMachine implements ISustainedData, IFluidHandlerWrapper, IGasHandler, IUpgradeInfoHandler, ITankManager,
      IComparatorSupport {

    private static final int[] GAS_SLOTS = {0, 1};
    private static final int[] LIQUID_SLOTS = {2, 3};
    private static final int[] ENERGY_SLOT = {4};

    public static final int MAX_FLUID = 10000;
    public GasTank gasTank = new GasTank(MAX_FLUID) {
        @Override
        public int receive(GasStack stack, boolean doReceive) {
            return isValidGas(stack) ? super.receive(stack, doReceive) : 0;
        }
    };

    public FluidTank fluidTank = new FluidTank(MAX_FLUID) {
        @Override
        public int fill(FluidStack stack, boolean doFill) {
            return isValidFluid(stack) ? super.fill(stack, doFill) : 0;
        }
    };
    /**
     * 0: gas -> fluid; 1: fluid -> gas
     */
    public int mode;

    public int gasOutput = 256;

    public double clientEnergyUsed;
    private int currentRedstoneLevel;

    public TileEntityRotaryCondensentrator() {
        super("machine.rotarycondensentrator", MachineType.ROTARY_CONDENSENTRATOR, 5);
        inventory = NonNullList.withSize(6, ItemStack.EMPTY);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (!world.isRemote) {
            ChargeUtils.discharge(4, this);

            if (mode == 0) {
                ItemStack source = inventory.get(1);
                if (!source.isEmpty() && source.getItem() instanceof IGasItem && isValidGas(((IGasItem) source.getItem()).getGas(source))) {
                    TileUtils.receiveGas(source, gasTank);
                }
                if (FluidContainerUtils.isFluidContainer(inventory.get(2))) {
                    FluidContainerUtils.handleContainerItemFill(this, fluidTank, 2, 3);
                }
            } else if (mode == 1) {
                TileUtils.drawGas(inventory.get(0), gasTank);
                TileUtils.emitGas(this, gasTank, gasOutput, MekanismUtils.getLeft(facing));

                if (isValidFluid(FluidUtil.getFluidContained(inventory.get(2)))) {
                    FluidContainerUtils.handleContainerItemEmpty(this, fluidTank, 2, 3);
                }
            }

            int moved = getEnergy() >= energyPerTick && MekanismUtils.canFunction(this)
                  ? RotaryRecipes.convert(gasTank, fluidTank, mode == 0, getUpgradedUsage()) : 0;
            if (moved > 0) {
                setActive(true);
                double previous = getEnergy();
                setEnergy(previous - energyPerTick * moved);
                clientEnergyUsed = previous - getEnergy();
            } else if (prevEnergy >= getEnergy()) {
                setActive(false);
            }
            prevEnergy = getEnergy();
            int newRedstoneLevel = getRedstoneLevel();
            if (newRedstoneLevel != currentRedstoneLevel) {
                world.updateComparatorOutputLevel(pos, getBlockType());
                currentRedstoneLevel = newRedstoneLevel;
            }
        }
    }

    public int getUpgradedUsage() {
        int possibleProcess = RotaryRecipes.getRate(upgradeComponent.getUpgrades(Upgrade.SPEED));
        if (mode == 0) { //Gas to fluid
            possibleProcess = Math.min(Math.min(gasTank.getStored(), fluidTank.getCapacity() - fluidTank.getFluidAmount()), possibleProcess);
        } else { //Fluid to gas
            possibleProcess = Math.min(Math.min(fluidTank.getFluidAmount(), gasTank.getNeeded()), possibleProcess);
        }
        if (energyPerTick > 0) {
            possibleProcess = Math.min((int) (getEnergy() / energyPerTick), possibleProcess);
        }
        return possibleProcess;
    }

    public boolean isValidGas(GasStack g) {
        return g != null && g.amount > 0 && g.getGas() != null && g.getGas().hasFluid();

    }

    public boolean isValidFluid(@Nonnull Fluid f) {
        return GasRegistry.getGas(f) != null;
    }

    public boolean isValidFluid(FluidStack f) {
        return f != null && f.amount > 0 && RotaryRecipes.gasFor(f) != null;
    }

    @Override
    public void handlePacketData(ByteBuf dataStream) {
        if (FMLCommonHandler.instance().getEffectiveSide().isServer()) {
            int type = dataStream.readInt();
            if (type == 0) {
                mode = mode == 0 ? 1 : 0;
            }
            for (EntityPlayer player : playersUsing) {
                Mekanism.packetHandler.sendTo(new TileEntityMessage(this), (EntityPlayerMP) player);
            }

            return;
        }

        super.handlePacketData(dataStream);
        if (FMLCommonHandler.instance().getEffectiveSide().isClient()) {
            mode = dataStream.readInt();
            clientEnergyUsed = dataStream.readDouble();
            TileUtils.readTankData(dataStream, fluidTank);
            TileUtils.readTankData(dataStream, gasTank);
        }
    }

    @Override
    public TileNetworkList getNetworkedData(TileNetworkList data) {
        super.getNetworkedData(data);
        data.add(mode);
        data.add(clientEnergyUsed);
        TileUtils.addTankData(data, fluidTank);
        TileUtils.addTankData(data, gasTank);
        return data;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbtTags) {
        super.readFromNBT(nbtTags);
        mode = nbtTags.getInteger("mode");
        gasTank.read(nbtTags.getCompoundTag("gasTank"));
        if (nbtTags.hasKey("fluidTank")) {
            fluidTank.readFromNBT(nbtTags.getCompoundTag("fluidTank"));
        }
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbtTags) {
        super.writeToNBT(nbtTags);
        nbtTags.setInteger("mode", mode);
        nbtTags.setTag("gasTank", gasTank.write(new NBTTagCompound()));
        if (fluidTank.getFluid() != null) {
            nbtTags.setTag("fluidTank", fluidTank.writeToNBT(new NBTTagCompound()));
        }
        return nbtTags;
    }

    @Override
    public int receiveGas(EnumFacing side, GasStack stack, boolean doTransfer) {
        return isValidGas(stack) && canReceiveGas(side, stack.getGas()) ? gasTank.receive(stack, doTransfer) : 0;
    }

    @Override
    public GasStack drawGas(EnumFacing side, int amount, boolean doTransfer) {
        return canDrawGas(side, null) ? gasTank.draw(amount, doTransfer) : null;
    }

    @Override
    public boolean canDrawGas(EnumFacing side, Gas type) {
        return mode == 1 && side == MekanismUtils.getLeft(facing) && gasTank.canDraw(type);
    }

    @Override
    public boolean canReceiveGas(EnumFacing side, Gas type) {
        return mode == 0 && side == MekanismUtils.getLeft(facing) && (type == null || type.hasFluid()) && gasTank.canReceive(type);
    }

    @Nonnull
    @Override
    public GasTankInfo[] getTankInfo() {
        return new GasTankInfo[]{gasTank};
    }

    @Override
    public boolean hasCapability(@Nonnull Capability<?> capability, EnumFacing side) {
        if (isCapabilityDisabled(capability, side)) {
            return false;
        }
        return capability == Capabilities.GAS_HANDLER_CAPABILITY || capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY || super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(@Nonnull Capability<T> capability, EnumFacing side) {
        if (isCapabilityDisabled(capability, side)) {
            return null;
        } else if (capability == Capabilities.GAS_HANDLER_CAPABILITY) {
            return Capabilities.GAS_HANDLER_CAPABILITY.cast(this);
        } else if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            // The Rotary tank validates the stack in fill. Avoid a second lookup in canFill.
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(new FluidHandlerWrapper(this, side) {
                @Override
                public int fill(FluidStack resource, boolean doFill) {
                    return TileEntityRotaryCondensentrator.this.fill(side, resource, doFill);
                }
            });
        }
        return super.getCapability(capability, side);
    }

    @Override
    public boolean isCapabilityDisabled(@Nonnull Capability<?> capability, EnumFacing side) {
        if (capability == Capabilities.GAS_HANDLER_CAPABILITY) {
            return side != null && side != MekanismUtils.getLeft(facing);
        }
        return super.isCapabilityDisabled(capability, side);
    }

    @Override
    public void writeSustainedData(ItemStack itemStack) {
        if (fluidTank.getFluid() != null) {
            ItemDataUtils.setCompound(itemStack, "fluidTank", fluidTank.getFluid().writeToNBT(new NBTTagCompound()));
        }
        if (gasTank.getGas() != null) {
            ItemDataUtils.setCompound(itemStack, "gasTank", gasTank.getGas().write(new NBTTagCompound()));
        }
    }

    @Override
    public void readSustainedData(ItemStack itemStack) {
        fluidTank.setFluid(FluidStack.loadFluidStackFromNBT(ItemDataUtils.getCompound(itemStack, "fluidTank")));
        gasTank.setGas(GasStack.readFromNBT(ItemDataUtils.getCompound(itemStack, "gasTank")));
    }

    @Override
    public int fill(EnumFacing from, @Nonnull FluidStack resource, boolean doFill) {
        // The tank validates the fluid and its tags for both simulated and real fills.
        return acceptsFluidFrom(from) ? fluidTank.fill(resource, doFill) : 0;
    }

    private boolean acceptsFluidFrom(EnumFacing from) {
        return mode == 1 && from == MekanismUtils.getRight(facing);
    }

    @Override
    @Nullable
    public FluidStack drain(EnumFacing from, int maxDrain, boolean doDrain) {
        return canDrain(from, null) ? fluidTank.drain(maxDrain, doDrain) : null;
    }

    @Override
    public boolean canFill(EnumFacing from, @Nonnull FluidStack fluid) {
        return acceptsFluidFrom(from) && isValidFluid(fluid)
              && (fluidTank.getFluid() == null || fluidTank.getFluid().isFluidEqual(fluid));
    }

    @Override
    public boolean canDrain(EnumFacing from, @Nullable FluidStack fluid) {
        return mode == 0 && from == MekanismUtils.getRight(facing) && FluidContainerUtils.canDrain(fluidTank.getFluid(), fluid);
    }

    @Override
    public FluidTankInfo[] getTankInfo(EnumFacing from) {
        if (from == MekanismUtils.getRight(facing)) {
            return new FluidTankInfo[]{fluidTank.getInfo()};
        }
        return PipeUtils.EMPTY;
    }

    @Override
    public FluidTankInfo[] getAllTanks() {
        return new FluidTankInfo[]{fluidTank.getInfo()};
    }

    @Override
    public List<String> getInfo(Upgrade upgrade) {
        return upgrade == Upgrade.SPEED ? upgrade.getExpScaledInfo(this) : upgrade.getMultScaledInfo(this);
    }

    @Override
    public Object[] getTanks() {
        return new Object[]{gasTank, fluidTank};
    }

    @Nonnull
    @Override
    public int[] getSlotsForFace(@Nonnull EnumFacing side) {
        if (side == MekanismUtils.getLeft(facing)) {
            //Gas
            return GAS_SLOTS;
        } else if (side == MekanismUtils.getRight(facing)) {
            //Fluid
            return LIQUID_SLOTS;
        }
        return ENERGY_SLOT;
    }

    @Override
    public boolean isItemValidForSlot(int slot, @Nonnull ItemStack stack) {
        if (slot == 0) {
            return mode == 1 && stack.getItem() instanceof IGasItem && ((IGasItem) stack.getItem()).canReceiveGas(stack, gasTank.getGasType());
        } else if (slot == 1) {
            return mode == 0 && stack.getItem() instanceof IGasItem && isValidGas(((IGasItem) stack.getItem()).getGas(stack));
        } else if (slot == 2) {
            return mode == 0 ? FluidContainerUtils.isFluidContainer(stack)
                  : isValidFluid(FluidUtil.getFluidContained(stack));
        }
        return slot == 4 && ChargeUtils.canBeDischarged(stack);
    }

    @Override
    public int getRedstoneLevel() {
        if (mode == 0) {
            return MekanismUtils.redstoneLevelFromContents(gasTank.getStored(), gasTank.getMaxGas());
        }
        return MekanismUtils.redstoneLevelFromContents(fluidTank.getFluidAmount(), fluidTank.getCapacity());
    }
}
