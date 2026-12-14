package mekanism.ultimate.common.content.chemical;

import javax.annotation.Nullable;
import mekanism.ultimate.api.Action;
import mekanism.ultimate.api.chemical.IChemicalHandlerCE;
import mekanism.ultimate.api.chemical.IChemicalStackCE;
import mekanism.ultimate.api.chemical.IChemicalTankCE;
import net.minecraftforge.common.util.ForgeDirection;

/** A retained face must respect subsequent configuration changes on both simulation and execution. */
public final class SidedChemicalTank implements IChemicalTankCE {
    private final IChemicalHandlerCE owner;
    private final int index;
    private final ForgeDirection side;
    private final IChemicalTankCE tank;

    public static IChemicalTankCE view(IChemicalHandlerCE owner, int index, @Nullable ForgeDirection side, IChemicalTankCE tank) {
        return side == null ? tank : new SidedChemicalTank(owner, index, side, tank);
    }

    private SidedChemicalTank(IChemicalHandlerCE owner, int index, ForgeDirection side, IChemicalTankCE tank) {
        this.owner = owner;
        this.index = index;
        this.side = side;
        this.tank = tank;
    }

    @Override
    public IChemicalStackCE getStack() {
        return tank.getStack();
    }

    @Override
    public long getStored() {
        return tank.getStored();
    }

    @Override
    public long getCapacity() {
        return tank.getCapacity();
    }

    @Override
    public long insert(IChemicalStackCE stack, Action action) {
        return owner.canInsertChemical(index, stack.getType(), side) ? tank.insert(stack, action) : 0;
    }

    @Override
    public IChemicalStackCE extract(long amount, Action action) {
        IChemicalStackCE stored = tank.getStack();
        return stored != null && owner.canExtractChemical(index, stored.getType(), side)
              ? tank.extract(amount, action) : null;
    }
}
