package mekanism.ultimate.api.chemical;

import javax.annotation.Nullable;
import net.minecraftforge.common.util.ForgeDirection;

/** Exposes the chemical tanks available through an optional side. */
public interface IChemicalHandlerCE
{
    int getChemicalTankCount(@Nullable ForgeDirection side);

    /**
     * Use the connected face for automation. A null side requests unsided access.
     * Check canInsertChemical and canExtractChemical even when retaining a view.
     */
    IChemicalTankCE getChemicalTank(int tank, @Nullable ForgeDirection side);

    boolean canInsertChemical(int tank, IChemicalTypeCE type, @Nullable ForgeDirection side);

    boolean canExtractChemical(int tank, IChemicalTypeCE type, @Nullable ForgeDirection side);

    /** Return a view bound to the connected face, including when the caller omits the side later. */
    static IChemicalHandlerCE forSide(IChemicalHandlerCE owner, @Nullable ForgeDirection face) {
        if (face == null) {
            return owner;
        }
        return new IChemicalHandlerCE() {
            @Override
            public int getChemicalTankCount(ForgeDirection ignored) {
                return owner.getChemicalTankCount(face);
            }

            @Override
            public IChemicalTankCE getChemicalTank(int tank, ForgeDirection ignored) {
                return owner.getChemicalTank(tank, face);
            }

            @Override
            public boolean canInsertChemical(int tank, IChemicalTypeCE type, ForgeDirection ignored) {
                return owner.canInsertChemical(tank, type, face);
            }

            @Override
            public boolean canExtractChemical(int tank, IChemicalTypeCE type, ForgeDirection ignored) {
                return owner.canExtractChemical(tank, type, face);
            }
        };
    }
}
