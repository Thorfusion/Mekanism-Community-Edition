package mekanism.ultimate.api.chemical;

import javax.annotation.Nullable;
import net.minecraft.util.EnumFacing;

/**
 * Exposes the chemical tanks available through an optional side.
 */
public interface IChemicalHandlerCE {

    int getChemicalTankCount(@Nullable EnumFacing side);

    /**
     * Use the connected face for automation. A null side requests unsided access.
     * Check canInsertChemical and canExtractChemical even when retaining a view.
     */
    IChemicalTankCE getChemicalTank(int tank, @Nullable EnumFacing side);

    boolean canInsertChemical(int tank, IChemicalTypeCE type, @Nullable EnumFacing side);

    boolean canExtractChemical(int tank, IChemicalTypeCE type, @Nullable EnumFacing side);

    /** Return a view bound to the connected face, including when the caller omits the side later. */
    static IChemicalHandlerCE forSide(IChemicalHandlerCE owner, @Nullable EnumFacing face) {
        if (face == null) {
            return owner;
        }
        return new IChemicalHandlerCE() {
            @Override
            public int getChemicalTankCount(EnumFacing ignored) {
                return owner.getChemicalTankCount(face);
            }

            @Override
            public IChemicalTankCE getChemicalTank(int tank, EnumFacing ignored) {
                return owner.getChemicalTank(tank, face);
            }

            @Override
            public boolean canInsertChemical(int tank, IChemicalTypeCE type, EnumFacing ignored) {
                return owner.canInsertChemical(tank, type, face);
            }

            @Override
            public boolean canExtractChemical(int tank, IChemicalTypeCE type, EnumFacing ignored) {
                return owner.canExtractChemical(tank, type, face);
            }
        };
    }
}
