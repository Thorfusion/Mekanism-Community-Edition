package mekanism.api.radiation;

import net.minecraft.item.ItemStack;

/** Implement on an armor item. Query the current stack so toggled modules take effect immediately. */
public interface IRadiationGear {
    /** Fraction of CE exposure blocked by this piece, between 0 and 1. */
    double getRadiationShielding(ItemStack stack);

    default boolean hasGeiger(ItemStack stack) {
        return false;
    }

    default boolean hasDosimeter(ItemStack stack) {
        return false;
    }
}
