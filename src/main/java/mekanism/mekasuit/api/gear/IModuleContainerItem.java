package mekanism.mekasuit.api.gear;

import java.util.List;
import net.minecraft.item.ItemStack;

/** Marks an item as a host for the NBT-backed MekaSuit module framework. */
public interface IModuleContainerItem {

    ModuleTarget getModuleTarget();

    /** Read installed upgrades without exposing live data or the NBT layout. */
    default List<InstalledModule> getInstalledModules(ItemStack stack) {
        return ModuleRegistry.getInstance().getInstalledModules(stack);
    }
}
