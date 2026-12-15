package mekanism.ultimate.common.content.chemical;

import javax.annotation.Nullable;
import mekanism.ultimate.api.Action;
import mekanism.ultimate.api.chemical.IChemicalHandlerCE;
import mekanism.ultimate.api.chemical.IChemicalStackCE;
import mekanism.ultimate.api.chemical.IChemicalTankCE;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

/** A retained face must respect subsequent configuration changes on both simulation and execution. */
public final class SidedChemicalTank implements IChemicalTankCE {
    private final IChemicalHandlerCE owner;
    private final int index;
    @Nullable
    private final ForgeDirection side;
    private final IChemicalTankCE tank;

    public static IChemicalTankCE view(IChemicalHandlerCE owner, int index, @Nullable ForgeDirection side, IChemicalTankCE tank) {
        return new SidedChemicalTank(owner, index, side, tank);
    }

    private SidedChemicalTank(IChemicalHandlerCE owner, int index, @Nullable ForgeDirection side, IChemicalTankCE tank) {
        this.owner = owner;
        this.index = index;
        this.side = side;
        this.tank = tank;
    }

    private boolean isValid() {
        return !(owner instanceof TileEntity) || !((TileEntity) owner).isInvalid();
    }

    @Override
    public IChemicalStackCE getStack() {
        return isValid() ? tank.getStack() : null;
    }

    @Override
    public long getStored() {
        return isValid() ? tank.getStored() : 0;
    }

    @Override
    public long getCapacity() {
        return isValid() ? tank.getCapacity() : 0;
    }

    @Override
    public long insert(IChemicalStackCE stack, Action action) {
        return isValid() && (side == null || owner.canInsertChemical(index, stack.getType(), side))
              ? tank.insert(stack, action) : 0;
    }

    @Override
    public IChemicalStackCE extract(long amount, Action action) {
        IChemicalStackCE stored = getStack();
        return stored != null && (side == null || owner.canExtractChemical(index, stored.getType(), side))
              ? tank.extract(amount, action) : null;
    }
}
