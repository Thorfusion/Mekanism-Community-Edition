package mekanism.mekasuit.api.gear;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Optional server callbacks for an add-on upgrade. Station callbacks receive a copy of the updated host. */
public interface IModuleBehavior {
    default void onInstalled(ItemStack host, int added) {}

    default void onRemoved(ItemStack host, int removed) {}

    /**
     * Called once per enabled upgrade type on equipped armor or the selected Meka-Tool.
     * Return true to consume the type's configured energy cost in joules for this tick.
     * Skipped entirely if the host cannot afford the cost.
     */
    boolean onServerTick(EntityPlayer player, InstalledModule module);
}
