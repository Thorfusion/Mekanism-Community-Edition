package mekanism.mekasuit.common.content.gear;

import java.util.ArrayDeque;
import mekanism.mekasuit.api.gear.IModuleContainerItem;
import mekanism.mekasuit.api.gear.ModuleData;
import mekanism.mekasuit.common.MekaSuitItems;
import mekanism.mekasuit.common.item.ItemMekaModule;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.item.ItemExpireEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/** Recovers installed units when an abandoned modular item expires in the world. */
public final class MekaSuitModuleDropHandler {

    public static final MekaSuitModuleDropHandler INSTANCE = new MekaSuitModuleDropHandler();

    private final ArrayDeque<ItemExpireEvent> pending = new ArrayDeque<>();

    private MekaSuitModuleDropHandler() {
    }

    @SubscribeEvent(receiveCanceled = true)
    public void onItemExpire(ItemExpireEvent event) {
        EntityItem entity = event.getEntityItem();
        ItemStack host = entity.getItem();
        if (entity.world.isRemote || host.isEmpty() || !(host.getItem() instanceof IModuleContainerItem)) {
            return;
        }
        pending.add(event);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent tick) {
        if (tick.phase != TickEvent.Phase.END) {
            return;
        }
        // Forge decides whether to extend the item's life after all expiry listeners have run.
        while (!pending.isEmpty()) {
            ItemExpireEvent event = pending.remove();
            EntityItem entity = event.getEntityItem();
            if (!event.isCanceled() && entity.isDead) {
                dropModules(entity);
            }
        }
    }

    private void dropModules(EntityItem entity) {
        ItemStack host = entity.getItem();
        if (host.isEmpty() || !(host.getItem() instanceof IModuleContainerItem)) {
            return;
        }
        IModuleContainerItem item = (IModuleContainerItem) host.getItem();
        for (ModuleData module : ModuleContainer.fromStack(host, item.getModuleTarget()).getModules()) {
            ItemMekaModule moduleItem = MekaSuitItems.getModuleItem(module.getType());
            if (moduleItem != null) {
                EntityItem drop = new EntityItem(entity.world, entity.posX, entity.posY, entity.posZ,
                      new ItemStack(moduleItem, module.getInstalledCount()));
                drop.setDefaultPickupDelay();
                entity.world.spawnEntity(drop);
            }
        }
    }
}
