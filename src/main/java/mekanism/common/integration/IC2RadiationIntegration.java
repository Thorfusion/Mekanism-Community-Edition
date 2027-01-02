package mekanism.common.integration;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import ic2.api.info.Info;
import ic2.api.item.IC2Items;
import mekanism.api.radiation.IRadiationGear;
import mekanism.api.radiation.RadiationAPI;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

/** Loaded only with IC2. Uses its public item and damage APIs without a Nuclear dependency. */
public final class IC2RadiationIntegration {
    private IC2RadiationIntegration() {}

    static void register() {
        registerArmor("hazmatHelmet", 0.25D);
        registerArmor("hazmatChestplate", 0.40D);
        registerArmor("hazmatLeggings", 0.20D);
        registerArmor("hazmatBoots", 0.15D);
        MinecraftForge.EVENT_BUS.register(new IC2RadiationIntegration());
    }

    private static void registerArmor(String name, double coverage) {
        ItemStack armor = IC2Items.getItem(name);
        if (armor != null && armor.getItem() != null) {
            RadiationAPI.registerItemShielding(armor.getItem(), coverage);
        }
    }

    @SubscribeEvent
    public void onAttack(LivingAttackEvent event) {
        if (event.source != null && event.source == Info.DMG_RADIATION
              && event.entityLiving instanceof EntityPlayer && !event.entityLiving.worldObj.isRemote
              && fullyShielded((EntityPlayer) event.entityLiving)) {
            event.setCanceled(true);
        }
    }

    // Leave all-IC2 equipment and existing potion durations under IC2's control.
    static boolean fullyShielded(EntityPlayer player) {
        double coverage = 0;
        boolean hasGear = false;
        for (int slot = 1; slot <= 4; slot++) {
            ItemStack stack = player.getEquipmentInSlot(slot);
            double shielding = RadiationAPI.getItemShielding(stack);
            coverage += shielding;
            hasGear |= shielding > 0 && stack.getItem() instanceof IRadiationGear;
        }
        return hasGear && coverage >= 1;
    }
}
