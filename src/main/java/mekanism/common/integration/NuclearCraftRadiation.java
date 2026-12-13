package mekanism.common.integration;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Objects;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import mekanism.api.radiation.IRadiationGear;
import mekanism.api.radiation.RadiationAPI;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;

/** The same Forge capabilities exist in NuclearCraft 2 and Overhauled. No NC classes are bundled. */
public final class NuclearCraftRadiation {
    private static final ResourceLocation ARMOR = new ResourceLocation("mekanism", "nc_radiation_armor");
    private static volatile NuclearCraftRadiation instance;

    private final Field enabled;
    private final Capability<?> source;
    private final Capability<?> exposure;
    private final Capability<?> resistance;
    private final ResourceLocation nativeArmor;
    private final Method getLevel, setLevel, getDose;
    private final Constructor<?> armorResistance;

    private NuclearCraftRadiation() throws ReflectiveOperationException {
        enabled = Class.forName("nc.config.NCConfig").getField("radiation_enabled_public");
        Class<?> sources = Class.forName("nc.capability.radiation.source.IRadiationSource");
        Class<?> entities = Class.forName("nc.capability.radiation.entity.IEntityRads");
        Class<?> armor = Class.forName("nc.capability.radiation.resistance.IRadiationResistance");
        source = capability(sources, "CAPABILITY_RADIATION_SOURCE");
        exposure = capability(entities, "CAPABILITY_ENTITY_RADS");
        resistance = capability(armor, "CAPABILITY_RADIATION_RESISTANCE");
        nativeArmor = (ResourceLocation)armor.getField("CAPABILITY_RADIATION_RESISTANCE_NAME").get(null);
        getLevel = sources.getMethod("getRadiationLevel");
        setLevel = sources.getMethod("setRadiationLevel", double.class);
        getDose = entities.getMethod("getTotalRads");
        armorResistance = Class.forName("nc.capability.radiation.resistance.RadiationResistance").getConstructor(double.class);
    }

    private static Capability<?> capability(Class<?> type, String name) throws ReflectiveOperationException {
        return (Capability<?>)Objects.requireNonNull(type.getField(name).get(null), name);
    }

    /** NC injects the capabilities during init. Resolve them only after all mods finish that phase. */
    public static void register() {
        try {
            NuclearCraftRadiation bridge = new NuclearCraftRadiation();
            MinecraftForge.EVENT_BUS.register(bridge);
            instance = bridge;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ex) {
            disable(ex);
        }
    }

    private static void disable(Throwable ex) {
        instance = null;
        LogManager.getLogger("Mekanism").warn("NuclearCraft radiation API unavailable, using Mekanism radiation", ex);
    }

    @Nullable
    public static NuclearCraftRadiation active() {
        NuclearCraftRadiation bridge = instance;
        try {
            return bridge != null && bridge.enabled.getBoolean(null) ? bridge : null;
        } catch (IllegalAccessException ex) {
            disable(ex);
            return null;
        }
    }

    public double getDose(EntityPlayer player) {
        Object data = player.getCapability(exposure, null);
        try {
            return data == null ? 0 : (double)getDose.invoke(data);
        } catch (ReflectiveOperationException ex) {
            disable(ex);
            return 0;
        }
    }

    public double getLevel(@Nullable Chunk chunk) {
        Object data = chunk == null ? null : chunk.getCapability(source, null);
        try {
            return data == null ? 0 : (double)getLevel.invoke(data);
        } catch (ReflectiveOperationException ex) {
            disable(ex);
            return 0;
        }
    }

    public boolean release(@Nullable Chunk chunk, double amount) {
        if (chunk == null || !Double.isFinite(amount) || amount <= 0) {
            return false;
        }
        Object data = chunk.getCapability(source, null);
        if (data == null) {
            return false;
        }
        try {
            double previous = (double)getLevel.invoke(data);
            double total = previous + amount;
            if (!Double.isFinite(total)) {
                return false;
            }
            setLevel.invoke(data, total);
            chunk.markDirty();
            return true;
        } catch (ReflectiveOperationException ex) {
            disable(ex);
            return false;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void attachArmor(AttachCapabilitiesEvent<ItemStack> event) {
        ItemStack stack = event.getObject();
        if (instance != this || !(stack.getItem() instanceof IRadiationGear) || !(stack.getItem() instanceof ItemArmor)
              || event.getCapabilities().containsKey(nativeArmor)) {
            return;
        }
        // Leave explicit pack-defined NC resistances and any ncRadiationResistance NBT intact.
        EntityEquipmentSlot slot = ((ItemArmor)stack.getItem()).armorType;
        event.addCapability(ARMOR, new ICapabilityProvider() {
            private Object value;

            @Override
            public boolean hasCapability(@Nonnull Capability<?> capability, @Nullable EnumFacing side) {
                return capability == resistance && instance != null && RadiationAPI.getItemShielding(stack) > 0;
            }

            @Nullable
            @Override
            @SuppressWarnings("unchecked") // hasCapability checks the identity of NC's resistance capability.
            public <T> T getCapability(@Nonnull Capability<T> capability, @Nullable EnumFacing side) {
                if (!hasCapability(capability, side)) {
                    return null;
                }
                if (value == null) {
                    try {
                        // Match NC's default hazmat resistance per armor slot. Recheck module state on each request.
                        value = armorResistance.newInstance(slot == EntityEquipmentSlot.CHEST ? 3D : 2D);
                    } catch (ReflectiveOperationException ex) {
                        disable(ex);
                        return null;
                    }
                }
                return (T)value;
            }
        });
    }
}
