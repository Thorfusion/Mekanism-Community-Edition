package mekanism.ultimate.common.tile;

import io.netty.buffer.ByteBuf;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import mekanism.api.TileNetworkList;
import mekanism.api.computer.ComputerMethods;
import mekanism.api.computer.IComputerMonitor;
import mekanism.common.Upgrade;
import mekanism.common.util.ChargeUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.ultimate.api.Action;
import mekanism.ultimate.api.chemical.ChemicalKind;
import mekanism.ultimate.api.chemical.IChemicalStackCE;
import mekanism.ultimate.api.chemical.IChemicalTankCE;
import mekanism.ultimate.api.chemical.IChemicalTypeCE;
import mekanism.ultimate.common.content.chemical.ChemicalStackCE;
import mekanism.ultimate.common.content.chemical.LongChemicalTank;
import mekanism.ultimate.common.content.chemical.SidedChemicalTank;
import mekanism.ultimate.common.content.chemical.UltimateChemicalRegistry;
import mekanism.ultimate.common.recipe.UltimatePigmentRecipes;
import mekanism.ultimate.common.recipe.type.ChemicalChemicalToChemicalRecipeCE;
import mekanism.ultimate.common.util.ChemicalTransferUtilsCE;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fml.common.FMLCommonHandler;

public final class TileEntityPigmentMixer extends TileEntityPigmentMachine implements IComputerMonitor {

    public static final int LEFT_CONTAINER_SLOT = 0;
    public static final int RIGHT_CONTAINER_SLOT = 1;
    public static final int OUTPUT_CONTAINER_SLOT = 2;
    public static final int ENERGY_SLOT = 3;
    private static final int[] SLOTS = {LEFT_CONTAINER_SLOT, RIGHT_CONTAINER_SLOT,
          OUTPUT_CONTAINER_SLOT, ENERGY_SLOT};

    public final LongChemicalTank leftTank = new LongChemicalTank(TANK_CAPACITY, this::onTankChanged, UltimateChemicalRegistry.INSTANCE);
    public final LongChemicalTank rightTank = new LongChemicalTank(TANK_CAPACITY, this::onTankChanged, UltimateChemicalRegistry.INSTANCE);
    public final LongChemicalTank outputTank = new LongChemicalTank(2 * TANK_CAPACITY, this::onTankChanged, UltimateChemicalRegistry.INSTANCE);

    public TileEntityPigmentMixer() {
        super("PigmentMixer", "tile.PigmentMixer.name", 80_000, 200, 4);
        inventory = NonNullList.withSize(5, ItemStack.EMPTY);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote) return;
        ChargeUtils.discharge(ENERGY_SLOT, this);
        boolean changed = ChemicalTransferUtilsCE.drainItem(inventory.get(LEFT_CONTAINER_SLOT), leftTank,
              256, ChemicalKind.PIGMENT) > 0;
        changed |= ChemicalTransferUtilsCE.drainItem(inventory.get(RIGHT_CONTAINER_SLOT), rightTank,
              256, ChemicalKind.PIGMENT) > 0;
        changed |= ChemicalTransferUtilsCE.fillItem(inventory.get(OUTPUT_CONTAINER_SLOT), outputTank, 256) > 0;

        int completed = 0;
        if (getEnergy() >= energyPerTick && MekanismUtils.canFunction(this)) {
            int limit = 1 << upgradeComponent.getUpgrades(Upgrade.SPEED);
            if (energyPerTick > 0) {
                limit = Math.min(limit, (int) (getEnergy() / energyPerTick));
            }
            completed = mix(limit);
        }
        clientEnergyUsed = completed * energyPerTick;
        setActive(completed > 0);
        if (completed > 0) {
            setEnergy(getEnergy() - clientEnergyUsed);
            changed = true;
        }
        changed |= ChemicalTransferUtilsCE.emit(this, outputTank, 256) > 0;
        if (changed) markDirty();
        prevEnergy = getEnergy();
    }

    private int mix(int limit) {
        ChemicalChemicalToChemicalRecipeCE recipe = UltimatePigmentRecipes.findMixing(
              leftTank.getStack(), rightTank.getStack());
        if (recipe == null) {
            return 0;
        }
        IChemicalStackCE left = leftTank.getStack();
        IChemicalStackCE right = rightTank.getStack();
        boolean normal = recipe.hasRequiredAmounts(left, right);
        if (!normal && !recipe.hasRequiredAmounts(right, left)) {
            return 0;
        }
        long leftAmount = normal ? recipe.getLeftInput().getAmount() : recipe.getRightInput().getAmount();
        long rightAmount = normal ? recipe.getRightInput().getAmount() : recipe.getLeftInput().getAmount();
        ChemicalStackCE output = recipe.getOutput();
        long space = outputTank.getCapacity() - outputTank.getStored();
        limit = (int) Math.min(limit, space / output.getAmount());
        int operations = (int) Math.min(limit, Math.min(left.getAmount() / leftAmount, right.getAmount() / rightAmount));
        long leftTotal = leftAmount * operations;
        long rightTotal = rightAmount * operations;
        // An add-on may use unequal amounts of the same pigment. Once the preferred
        // order runs out, the remaining inputs can still fit the reversed recipe.
        if (normal && leftAmount != rightAmount && operations < limit && recipe.hasRequiredAmounts(right, left)) {
            int reversed = (int) Math.min(limit - operations, Math.min(
                  (left.getAmount() - leftTotal) / rightAmount, (right.getAmount() - rightTotal) / leftAmount));
            leftTotal += reversed * rightAmount;
            rightTotal += reversed * leftAmount;
            operations += reversed;
        }
        if (operations <= 0) {
            return 0;
        }
        output = output.copyWithAmount(output.getAmount() * operations);
        if (outputTank.insert(output, Action.SIMULATE) != output.getAmount()) {
            return 0;
        }
        leftTank.extract(leftTotal, Action.EXECUTE);
        rightTank.extract(rightTotal, Action.EXECUTE);
        outputTank.insert(output, Action.EXECUTE);
        return operations;
    }

    @Override
    public int getChemicalTankCount(@Nullable EnumFacing side) {
        return 3;
    }

    @Override
    public IChemicalTankCE getChemicalTank(int tank, @Nullable EnumFacing side) {
        if (tank == 0) return SidedChemicalTank.view(this, tank, side, leftTank);
        if (tank == 1) return SidedChemicalTank.view(this, tank, side, rightTank);
        if (tank == 2) return SidedChemicalTank.view(this, tank, side, outputTank);
        throw new IndexOutOfBoundsException("Chemical tank index: " + tank);
    }

    @Override
    public boolean canInsertChemical(int tank, IChemicalTypeCE type, @Nullable EnumFacing side) {
        return (tank == 0 || tank == 1) && type != null && type.getKind() == ChemicalKind.PIGMENT
              && getChemicalTank(tank, null).insert(
                    new mekanism.ultimate.common.content.chemical.ChemicalStackCE(type, 1), Action.SIMULATE) > 0;
    }

    @Override
    public boolean canExtractChemical(int tank, IChemicalTypeCE type, @Nullable EnumFacing side) {
        IChemicalStackCE stored = outputTank.getStack();
        return tank == 2 && stored != null && type != null
              && LongChemicalTank.isSameType(stored.getType(), type);
    }

    @Nonnull
    @Override
    public int[] getSlotsForFace(@Nonnull EnumFacing side) {
        return SLOTS;
    }

    @Override
    public boolean isItemValidForSlot(int slot, @Nonnull ItemStack stack) {
        if (slot >= LEFT_CONTAINER_SLOT && slot <= OUTPUT_CONTAINER_SLOT) {
            return stack.hasCapability(mekanism.ultimate.common.capability.UltimateChemicalCapabilities
                  .CHEMICAL_HANDLER_CAPABILITY, null);
        }
        return slot == ENERGY_SLOT && ChargeUtils.canBeDischarged(stack);
    }

    @Override
    public boolean canExtractItem(int slot, @Nonnull ItemStack stack, @Nonnull EnumFacing side) {
        return slot <= OUTPUT_CONTAINER_SLOT || slot == ENERGY_SLOT && ChargeUtils.canBeOutputted(stack, false);
    }

    public int getRedstoneLevel() {
        return MekanismUtils.redstoneLevelFromContents(outputTank.getStored(), outputTank.getCapacity());
    }

    @Override
    public void readFromNBT(NBTTagCompound data) {
        super.readFromNBT(data);
        readTank(data, "leftPigment", leftTank);
        readTank(data, "rightPigment", rightTank);
        readTank(data, "outputPigment", outputTank);
    }

    @Nonnull
    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound data) {
        super.writeToNBT(data);
        writeTank(data, "leftPigment", leftTank);
        writeTank(data, "rightPigment", rightTank);
        writeTank(data, "outputPigment", outputTank);
        return data;
    }

    private static void readTank(NBTTagCompound data, String key, LongChemicalTank tank) {
        tank.readFromNBT(data.getCompoundTag(key), UltimateChemicalRegistry.INSTANCE);
    }

    private static void writeTank(NBTTagCompound data, String key, LongChemicalTank tank) {
        NBTTagCompound tag = new NBTTagCompound();
        tank.writeToNBT(tag);
        data.setTag(key, tag);
    }

    @Override
    public void handlePacketData(ByteBuf data) {
        super.handlePacketData(data);
        if (FMLCommonHandler.instance().getEffectiveSide().isClient()) {
            clientEnergyUsed = data.readDouble();
            readTankSnapshot(data, leftTank);
            readTankSnapshot(data, rightTank);
            readTankSnapshot(data, outputTank);
        }
    }

    @Override
    public TileNetworkList getNetworkedData(TileNetworkList data) {
        super.getNetworkedData(data);
        data.add(clientEnergyUsed);
        addTankSnapshot(data, leftTank);
        addTankSnapshot(data, rightTank);
        addTankSnapshot(data, outputTank);
        return data;
    }

    private static final ComputerMethods<TileEntityPigmentMixer> COMPUTER_METHODS =
          ComputerMethods.powered(TileEntityPigmentMixer.class, "pigment_mixer")
                .add("isActive", tile -> tile.getActive())
                .add("getEnergyUsage", tile -> tile.clientEnergyUsed)
                .add("getLeftStored", tile -> tile.leftTank.getStored())
                .add("getLeftCapacity", tile -> tile.leftTank.getCapacity())
                .add("getLeftChemical", tile -> tile.leftTank.getChemicalName())
                .add("getRightStored", tile -> tile.rightTank.getStored())
                .add("getRightCapacity", tile -> tile.rightTank.getCapacity())
                .add("getRightChemical", tile -> tile.rightTank.getChemicalName())
                .add("getOutputStored", tile -> tile.outputTank.getStored())
                .add("getOutputCapacity", tile -> tile.outputTank.getCapacity())
                .add("getOutputChemical", tile -> tile.outputTank.getChemicalName())
                .build();

    @Override
    public ComputerMethods<TileEntityPigmentMixer> getComputerMethods() {
        return COMPUTER_METHODS;
    }
}
