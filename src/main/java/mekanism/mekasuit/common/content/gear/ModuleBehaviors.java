package mekanism.mekasuit.common.content.gear;

import java.util.HashSet;
import java.util.Set;
import mekanism.api.energy.IEnergizedItem;
import mekanism.common.Mekanism;
import mekanism.mekasuit.api.gear.IModuleBehavior;
import mekanism.mekasuit.api.gear.IModuleContainerItem;
import mekanism.mekasuit.api.gear.InstalledModule;
import mekanism.mekasuit.api.gear.ModuleData;
import mekanism.mekasuit.api.gear.ModuleRegistry;
import mekanism.mekasuit.api.gear.ModuleType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Dispatch only committed changes, never validation or station progress checks. */
public final class ModuleBehaviors {
    private static final Set<ModuleType> reportedTickFailures = new HashSet<>();

    private ModuleBehaviors() {}

    static void changed(ItemStack host, ModuleType type, int delta) {
        IModuleBehavior behavior = ModuleRegistry.getInstance().getBehavior(type);
        if (behavior == null) {
            return;
        }
        // A faulty add-on must not interrupt the station between saving the host
        // and consuming or returning the physical items.
        try {
            if (delta > 0) {
                behavior.onInstalled(host.copy(), delta);
            } else {
                behavior.onRemoved(host.copy(), -delta);
            }
        } catch (RuntimeException ex) {
            Mekanism.logger.error("Module change callback failed for " + type.getId(), ex);
        }
    }

    public static void tick(ItemStack host, EntityPlayer player) {
        ModuleRegistry registry = ModuleRegistry.getInstance();
        if (!registry.hasBehaviors() || !host.hasTagCompound()) {
            return;
        }
        IEnergizedItem item = (IEnergizedItem) host.getItem();
        IModuleContainerItem container = (IModuleContainerItem) host.getItem();
        for (ModuleData module : ModuleContainer.fromStack(host, container.getModuleTarget()).getModules()) {
            if (!module.isEnabled()) {
                continue;
            }
            IModuleBehavior behavior = registry.getBehavior(module.getType());
            if (behavior == null) {
                continue;
            }
            long cost = module.getType().getEnergyCost();
            boolean free = cost == 0 || player.capabilities.isCreativeMode;
            if (free || item.getEnergy(host) >= cost) {
                boolean used;
                try {
                    used = behavior.onServerTick(player, new InstalledModule(module));
                } catch (RuntimeException ex) {
                    if (reportedTickFailures.add(module.getType())) {
                        Mekanism.logger.error("Module tick callback failed for " + module.getType().getId(), ex);
                    }
                    continue;
                }
                if (used && !free) {
                    item.setEnergy(host, Math.max(0, item.getEnergy(host) - cost));
                }
            }
        }
    }
}
