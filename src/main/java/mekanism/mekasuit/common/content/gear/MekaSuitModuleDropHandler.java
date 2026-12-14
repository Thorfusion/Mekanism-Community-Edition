package mekanism.mekasuit.common.content.gear;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import mekanism.mekasuit.api.gear.IModuleContainerItem;
import mekanism.mekasuit.api.gear.ModuleData;
import mekanism.mekasuit.api.gear.ModuleRegistry;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.item.ItemExpireEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Recovers installed units when an abandoned modular item expires. */
public final class MekaSuitModuleDropHandler
{
    public static final MekaSuitModuleDropHandler INSTANCE =
          new MekaSuitModuleDropHandler();
    private final ArrayDeque<ItemExpireEvent> pending = new ArrayDeque<ItemExpireEvent>();

    private MekaSuitModuleDropHandler()
    {
    }

    @SubscribeEvent(receiveCanceled = true)
    public void onItemExpire(ItemExpireEvent event)
    {
        EntityItem entity = event.entityItem;
        if (entity == null || entity.worldObj == null
              || entity.worldObj.isRemote)
        {
            return;
        }
        ItemStack host = entity.getEntityItem();
        if (host != null && host.getItem() instanceof IModuleContainerItem)
        {
            pending.add(event);
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent tick)
    {
        if (tick.phase != TickEvent.Phase.END)
        {
            return;
        }
        // Forge decides whether to extend the item's life after all expiry listeners have run.
        while (!pending.isEmpty())
        {
            ItemExpireEvent event = pending.remove();
            if (!event.isCanceled() && event.entityItem.isDead)
            {
                dropModules(event.entityItem);
            }
        }
    }

    private void dropModules(EntityItem entity)
    {
        for (ItemStack recovered : collectModuleDrops(entity.getEntityItem()))
        {
            EntityItem drop = new EntityItem(entity.worldObj, entity.posX,
                  entity.posY, entity.posZ, recovered);
            drop.delayBeforeCanPickup = 10;
            entity.worldObj.spawnEntityInWorld(drop);
        }
    }

    static List<ItemStack> collectModuleDrops(ItemStack host)
    {
        if (host == null
              || !(host.getItem() instanceof IModuleContainerItem))
        {
            return Collections.emptyList();
        }
        IModuleContainerItem item = (IModuleContainerItem)host.getItem();
        List<ItemStack> recovered = new ArrayList<ItemStack>();
        for (ModuleData module : ModuleContainer.fromStack(host,
              item.getModuleTarget()).getModules())
        {
            Item moduleItem = ModuleRegistry.getInstance().getModuleItem(module.getType());
            if (moduleItem != null)
            {
                recovered.add(new ItemStack(moduleItem,
                      module.getInstalledCount()));
            }
        }
        return recovered;
    }
}
