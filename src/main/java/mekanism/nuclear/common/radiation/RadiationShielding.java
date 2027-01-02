package mekanism.nuclear.common.radiation;

import mekanism.api.radiation.RadiationAPI;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** Calculates protection from the entity's equipped Nuclear radiation gear. */
public final class RadiationShielding {

    private static final EntityEquipmentSlot[] ARMOR_SLOTS = {
          EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST,
          EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET
    };

    private RadiationShielding() {
    }

    // Also recognize the physical NC suit when its radiation system is turned off.
    static double nuclearCraftHazmat(ItemStack stack, EntityEquipmentSlot slot) {
        ResourceLocation id = stack.isEmpty() ? null : stack.getItem().getRegistryName();
        if (id == null || !"nuclearcraft".equals(id.getNamespace())) {
            return 0;
        }
        switch (slot) {
            case HEAD: return "helm_hazmat".equals(id.getPath()) ? 0.25D : 0;
            case CHEST: return "chest_hazmat".equals(id.getPath()) ? 0.40D : 0;
            case LEGS: return "legs_hazmat".equals(id.getPath()) ? 0.20D : 0;
            case FEET: return "boots_hazmat".equals(id.getPath()) ? 0.15D : 0;
            default: return 0;
        }
    }

    public static double getResistance(EntityLivingBase entity) {
        double resistance = 0;
        for (EntityEquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = entity.getItemStackFromSlot(slot);
            resistance += Math.max(RadiationAPI.getItemShielding(stack), nuclearCraftHazmat(stack, slot));
            if (resistance >= 1) {
                return 1;
            }
        }
        return Math.max(0, resistance);
    }
}
