package mekanism.api.radiation;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Optional Nuclear service. Call from the server thread after mod initialization.
 * Core alone returns DISABLED, zero readings and false for releases.
 * Values use the active game's units. Never add a second dose after releasing a source.
 */
public final class RadiationAPI {
    public enum Backend {
        DISABLED,
        /** Environmental Sv/h and accumulated Sv. */
        MEKANISM,
        /** Environmental Rad/t and accumulated Rad. */
        NUCLEARCRAFT
    }

    /** Implemented by the Nuclear module. Consumers should call RadiationAPI directly. */
    public interface Provider {
        Backend getBackend();
        double level(World world, int x, int y, int z);
        double dose(EntityPlayer player);
        double shielding(EntityLivingBase entity);
        double radioactivity(String gasName);
        boolean release(World world, int x, int y, int z, double magnitude, long holdTicks);
    }

    private static final Map<Item, Double> ITEM_SHIELDING = new IdentityHashMap<>();
    private static volatile Provider provider;

    private RadiationAPI() {}

    /** Installed once by Nuclear during pre-initialization. */
    public static synchronized void register(Provider service) {
        if (service == null || provider != null && provider != service) {
            throw new IllegalStateException("Invalid or duplicate radiation provider");
        }
        provider = service;
    }

    public static Backend getBackend() {
        return provider == null ? Backend.DISABLED : provider.getBackend();
    }

    /** Whether Nuclear classifies this gas as radioactive, independent of the active exposure system. */
    public static boolean isRadioactiveGas(String gasName) {
        Provider service = provider;
        return service != null && gasName != null && service.radioactivity(gasName) > 0;
    }

    public static boolean isEnabled() {
        return getBackend() != Backend.DISABLED;
    }

    public static double getLevel(World world, int x, int y, int z) {
        return world != null && !world.isRemote && isEnabled() ? provider.level(world, x, y, z) : 0;
    }

    /** Ambient reading at a loaded tile, in the active backend's units. */
    public static double getLevel(TileEntity tile) {
        return tile == null || tile.isInvalid() ? 0
              : getLevel(tile.getWorld(), tile.getPos().getX(), tile.getPos().getY(), tile.getPos().getZ());
    }

    public static double getDose(EntityPlayer player) {
        return player != null && player.world != null && !player.world.isRemote && isEnabled() ? provider.dose(player) : 0;
    }

    /** CE armor coverage, from 0 to 1. NuclearCraft applies its own resistance calculation. */
    public static double getShielding(EntityLivingBase entity) {
        return entity != null && isEnabled() ? clamp(provider.shielding(entity)) : 0;
    }

    /**
     * Register fixed armor coverage during mod initialization. Item identity ignores
     * durability. An item's own IRadiationGear implementation takes precedence.
     */
    public static void registerItemShielding(Item item, double coverage) {
        if (item == null || !Double.isFinite(coverage) || coverage < 0 || coverage > 1) {
            throw new IllegalArgumentException("Invalid radiation shielding");
        }
        ITEM_SHIELDING.put(item, coverage);
    }

    public static double getItemShielding(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        Item item = stack.getItem();
        if (item instanceof IRadiationGear) {
            return clamp(((IRadiationGear) item).getRadiationShielding(stack));
        }
        return ITEM_SHIELDING.getOrDefault(item, 0D);
    }

    private static double clamp(double value) {
        return Double.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0;
    }

    /** Release an environmental source in CE source units, independent of the selected backend. */
    public static boolean release(World world, int x, int y, int z, double magnitude) {
        return release(world, x, y, z, magnitude, 0);
    }

    /** This version has no delayed decay. Nonzero hold times are rejected. */
    public static boolean release(World world, int x, int y, int z, double magnitude, long holdTicks) {
        return world != null && !world.isRemote && magnitude > 0 && Double.isFinite(magnitude)
              && holdTicks == 0 && isEnabled() && provider.release(world, x, y, z, magnitude, holdTicks);
    }

    public static boolean releaseGas(World world, int x, int y, int z, String gasName, long amount) {
        return releaseGas(world, x, y, z, gasName, amount, 0);
    }

    /** Release a registered radioactive chemical by gas registry name and mB. */
    public static boolean releaseGas(World world, int x, int y, int z, String gasName, long amount, long holdTicks) {
        return gasName != null && amount > 0 && isEnabled()
              && release(world, x, y, z, provider.radioactivity(gasName) * amount, holdTicks);
    }
}
