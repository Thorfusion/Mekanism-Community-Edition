package mekanism.ultimate.api.chemical;

import javax.annotation.Nullable;
import mekanism.ultimate.api.Action;

/**
 * Long-backed single-chemical storage.
 */
public interface IChemicalTankCE {

    @Nullable
    IChemicalStackCE getStack();

    /** Stable chemical registry name for automation, or an empty string for an empty tank. */
    default String getChemicalName() {
        IChemicalStackCE stack = getStack();
        return stack == null ? "" : stack.getType().getRegistryName();
    }

    long getStored();

    long getCapacity();

    /**
     * @return the non-negative amount accepted
     */
    long insert(IChemicalStackCE stack, Action action);

    /**
     * @return the extracted stack, or {@code null} when nothing can be extracted
     */
    @Nullable
    IChemicalStackCE extract(long amount, Action action);
}
