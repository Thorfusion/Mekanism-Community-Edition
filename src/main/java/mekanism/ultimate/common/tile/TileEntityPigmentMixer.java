package mekanism.ultimate.common.tile;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import javax.annotation.Nullable;
import mekanism.api.computer.ComputerMethods;
import mekanism.api.computer.IComputerMonitor;
import mekanism.common.Upgrade;
import mekanism.common.base.IUpgradeItem;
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
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.ForgeDirection;

/** Mixes two pigments symmetrically with speed-scaled operations per tick. */
public final class TileEntityPigmentMixer extends TileEntityPigmentMachine implements IComputerMonitor
{
    public static final int LEFT_CONTAINER_SLOT = 0;
    public static final int RIGHT_CONTAINER_SLOT = 1;
    public static final int OUTPUT_CONTAINER_SLOT = 2;
    public static final int ENERGY_SLOT = 3;
    public static final int UPGRADE_SLOT = 4;

    private static final int[] SLOTS = {
          LEFT_CONTAINER_SLOT, RIGHT_CONTAINER_SLOT,
          OUTPUT_CONTAINER_SLOT, ENERGY_SLOT
    };

    public final LongChemicalTank leftTank =
          new LongChemicalTank(TANK_CAPACITY, this::onTankChanged, UltimateChemicalRegistry.INSTANCE);
    public final LongChemicalTank rightTank =
          new LongChemicalTank(TANK_CAPACITY, this::onTankChanged, UltimateChemicalRegistry.INSTANCE);
    public final LongChemicalTank outputTank =
          new LongChemicalTank(2 * TANK_CAPACITY, this::onTankChanged, UltimateChemicalRegistry.INSTANCE);

    public TileEntityPigmentMixer()
    {
        super("PigmentMixer", "tile.PigmentMixer.name",
              80_000D, 200D, UPGRADE_SLOT);
        inventory = new ItemStack[5];
    }

    @Override
    public void onUpdate()
    {
        super.onUpdate();
        if (worldObj.isRemote)
        {
            return;
        }

        ChargeUtils.discharge(ENERGY_SLOT, this);
        boolean changed = ChemicalTransferUtilsCE.drainItem(
              inventory[LEFT_CONTAINER_SLOT], leftTank, 256,
              ChemicalKind.PIGMENT) > 0;
        changed |= ChemicalTransferUtilsCE.drainItem(
              inventory[RIGHT_CONTAINER_SLOT], rightTank, 256,
              ChemicalKind.PIGMENT) > 0;
        changed |= ChemicalTransferUtilsCE.fillItem(
              inventory[OUTPUT_CONTAINER_SLOT], outputTank, 256) > 0;

        int completed = 0;
        if (getEnergy() >= energyPerTick && MekanismUtils.canFunction(this))
        {
            int limit = 1 << upgradeComponent.getUpgrades(Upgrade.SPEED);
            if (energyPerTick > 0)
            {
                limit = Math.min(limit, (int) (getEnergy() / energyPerTick));
            }
            completed = mix(getRecipe(), limit, Action.EXECUTE);
        }
        clientEnergyUsed = completed * energyPerTick;
        setActive(completed > 0);
        if (completed > 0)
        {
            setEnergy(getEnergy() - clientEnergyUsed);
            changed = true;
        }
        changed |= ChemicalTransferUtilsCE.emit(this, outputTank, 256) > 0;
        if (changed)
        {
            markDirty();
        }
        prevEnergy = getEnergy();
        updateComparator(outputTank);
    }

    @Nullable
    public ChemicalChemicalToChemicalRecipeCE getRecipe()
    {
        return UltimatePigmentRecipes.findMixing(leftTank.getStack(),
              rightTank.getStack());
    }

    public boolean canOperate(@Nullable ChemicalChemicalToChemicalRecipeCE recipe)
    {
        return mix(recipe, 1, Action.SIMULATE) != 0;
    }

    void operate(ChemicalChemicalToChemicalRecipeCE recipe)
    {
        if (mix(recipe, 1, Action.EXECUTE) == 0)
        {
            throw new IllegalStateException("Pigment mixing attempted without valid inputs");
        }
        markDirty();
    }

    private int mix(@Nullable ChemicalChemicalToChemicalRecipeCE recipe, int limit, Action action)
    {
        if (recipe == null)
        {
            return 0;
        }
        IChemicalStackCE left = leftTank.getStack();
        IChemicalStackCE right = rightTank.getStack();
        boolean normal = recipe.hasRequiredAmounts(left, right);
        if (!normal && !recipe.hasRequiredAmounts(right, left))
        {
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
        if (normal && leftAmount != rightAmount && operations < limit && recipe.hasRequiredAmounts(right, left))
        {
            int reversed = (int) Math.min(limit - operations, Math.min(
                  (left.getAmount() - leftTotal) / rightAmount, (right.getAmount() - rightTotal) / leftAmount));
            leftTotal += reversed * rightAmount;
            rightTotal += reversed * leftAmount;
            operations += reversed;
        }
        if (operations <= 0)
        {
            return 0;
        }
        output = output.copyWithAmount(output.getAmount() * operations);
        if (outputTank.insert(output, Action.SIMULATE) != output.getAmount())
        {
            return 0;
        }
        if (!action.execute())
        {
            return operations;
        }
        IChemicalStackCE leftUsed = leftTank.extract(leftTotal, Action.EXECUTE);
        IChemicalStackCE rightUsed = rightTank.extract(rightTotal, Action.EXECUTE);
        long inserted = outputTank.insert(output, Action.EXECUTE);
        if (leftUsed == null || leftUsed.getAmount() != leftTotal
              || rightUsed == null || rightUsed.getAmount() != rightTotal
              || inserted != output.getAmount())
        {
            throw new IllegalStateException("Pigment mixing commit diverged from simulation");
        }
        return operations;
    }

    @Override
    public int getChemicalTankCount(@Nullable ForgeDirection side)
    {
        return 3;
    }

    @Override
    public IChemicalTankCE getChemicalTank(int tank,
          @Nullable ForgeDirection side)
    {
        switch (tank)
        {
            case 0:
                return SidedChemicalTank.view(this, tank, side, leftTank);
            case 1:
                return SidedChemicalTank.view(this, tank, side, rightTank);
            case 2:
                return SidedChemicalTank.view(this, tank, side, outputTank);
            default:
                throw new IndexOutOfBoundsException(
                      "Chemical tank index: " + tank);
        }
    }

    @Override
    public boolean canInsertChemical(int tank, IChemicalTypeCE type,
          @Nullable ForgeDirection side)
    {
        return (tank == 0 || tank == 1) && type != null
              && type.getKind() == ChemicalKind.PIGMENT
              && getChemicalTank(tank, null).insert(
                    new ChemicalStackCE(type, 1), Action.SIMULATE) > 0;
    }

    @Override
    public boolean canExtractChemical(int tank, IChemicalTypeCE type,
          @Nullable ForgeDirection side)
    {
        IChemicalStackCE stored = outputTank.getStack();
        return tank == 2 && type != null && stored != null
              && LongChemicalTank.isSameType(stored.getType(), type);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side)
    {
        return SLOTS.clone();
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack)
    {
        if (stack == null)
        {
            return false;
        }
        if (slot >= LEFT_CONTAINER_SLOT && slot <= OUTPUT_CONTAINER_SLOT)
        {
            return ChemicalTransferUtilsCE.itemHandler(stack) != null;
        }
        if (slot == ENERGY_SLOT)
        {
            return ChargeUtils.canBeDischarged(stack);
        }
        if (slot == UPGRADE_SLOT
              && stack.getItem() instanceof IUpgradeItem)
        {
            return upgradeComponent.supports(((IUpgradeItem)stack.getItem())
                  .getUpgradeType(stack));
        }
        return false;
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side)
    {
        return stack != null && (slot >= LEFT_CONTAINER_SLOT
              && slot <= OUTPUT_CONTAINER_SLOT || slot == ENERGY_SLOT
                    && ChargeUtils.canBeOutputted(stack, false));
    }

    public int getRedstoneLevel()
    {
        return redstoneLevel(outputTank);
    }

    @Override
    public void readFromNBT(NBTTagCompound data)
    {
        super.readFromNBT(data);
        readTank(data, "leftPigment", leftTank);
        readTank(data, "rightPigment", rightTank);
        readTank(data, "outputPigment", outputTank);
    }

    @Override
    public void writeToNBT(NBTTagCompound data)
    {
        super.writeToNBT(data);
        writeTank(data, "leftPigment", leftTank);
        writeTank(data, "rightPigment", rightTank);
        writeTank(data, "outputPigment", outputTank);
    }

    @Override
    public void handlePacketData(ByteBuf data)
    {
        super.handlePacketData(data);
        if (worldObj.isRemote)
        {
            readTankSnapshot(data, leftTank);
            readTankSnapshot(data, rightTank);
            readTankSnapshot(data, outputTank);
        }
    }

    @Override
    @SuppressWarnings("rawtypes")
    public ArrayList getNetworkedData(ArrayList data)
    {
        super.getNetworkedData(data);
        addTankSnapshot(data, leftTank);
        addTankSnapshot(data, rightTank);
        addTankSnapshot(data, outputTank);
        return data;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox()
    {
        return AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord,
              xCoord + 1, yCoord + 2, zCoord + 1);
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
    public ComputerMethods<TileEntityPigmentMixer> getComputerMethods()
    {
        return COMPUTER_METHODS;
    }
}
