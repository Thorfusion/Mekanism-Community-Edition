package mekanism.nuclear.common.radiation;

import mekanism.api.radiation.IRadiationGear;
import mekanism.api.radiation.RadiationAPI;
import net.minecraft.item.ItemStack;

/** Equipment hooks shared by the HUD and optional armor integrations. */
public final class MekaSuitRadiationBridge {
    private MekaSuitRadiationBridge() {}

    public static double getShielding(ItemStack stack) {
        return RadiationAPI.getItemShielding(stack);
    }

    public static boolean hasDosimeter(ItemStack stack) {
        return stack != null && stack.getItem() instanceof IRadiationGear
              && ((IRadiationGear)stack.getItem()).hasDosimeter(stack);
    }

    public static boolean hasGeiger(ItemStack stack) {
        return stack != null && stack.getItem() instanceof IRadiationGear
              && ((IRadiationGear)stack.getItem()).hasGeiger(stack);
    }
}
