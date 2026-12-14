package mekanism.mekasuit.api.gear;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** Ordered registry used by module containers and optional integrations. */
public final class ModuleRegistry
{
    private static final ModuleRegistry INSTANCE = new ModuleRegistry();

    private final Map<ResourceLocation, ModuleType> types =
          new LinkedHashMap<ResourceLocation, ModuleType>();

    private final Map<ModuleType, Item> items = new IdentityHashMap<>();
    private final Map<Item, ModuleType> byItem = new IdentityHashMap<>();
    private final Map<ModuleType, IModuleBehavior> behaviors = new IdentityHashMap<>();
    private volatile Function<ItemStack, Collection<ModuleData>> reader;

    public static ModuleRegistry getInstance()
    {
        return INSTANCE;
    }

    public synchronized ModuleType register(ModuleType type)
    {
        if (type == null)
        {
            throw new IllegalArgumentException("Module type is required");
        }
        ModuleType previous = types.get(type.getId());
        if (previous != null && previous != type)
        {
            throw new IllegalArgumentException("Duplicate module id: " + type.getId());
        }
        types.put(type.getId(), type);
        return type;
    }

    /** Bind a dedicated, metadata-zero item. The station returns this same item on removal. */
    public ModuleType register(ModuleType type, Item item) {
        return register(type, item, null);
    }

    /** Register identical types and item bindings on both sides during mod initialization. */
    public synchronized ModuleType register(ModuleType type, Item item, @Nullable IModuleBehavior behavior) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(item, "item");
        if (type.getMaxInstallCount() > Math.min(64, item.getItemStackLimit())) {
            throw new IllegalArgumentException("All installed modules must fit one returned item stack: " + type.getId());
        }
        if ((items.containsKey(type) && (items.get(type) != item || behaviors.get(type) != behavior))
              || (byItem.containsKey(item) && byItem.get(item) != type)) {
            throw new IllegalArgumentException("Conflicting module item binding for " + type.getId());
        }
        register(type);
        items.put(type, item);
        byItem.put(item, type);
        if (behavior != null) {
            behaviors.put(type, behavior);
        }
        return type;
    }

    @Nullable
    public synchronized Item getModuleItem(ModuleType type) {
        return items.get(type);
    }

    /** Item metadata and custom NBT would be lost on extraction, so only accept plain module stacks. */
    @Nullable
    public synchronized ModuleType getModuleType(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0 || stack.getItemDamage() != 0 || stack.hasTagCompound()) {
            return null;
        }
        return byItem.get(stack.getItem());
    }

    @Nullable
    public synchronized IModuleBehavior getBehavior(ModuleType type) {
        return behaviors.get(type);
    }

    public synchronized boolean hasBehaviors() {
        return !behaviors.isEmpty();
    }

    /** Installed once by MekaSuit. The same reader handles station validation and saved unknown modules. */
    public synchronized void installReader(Function<ItemStack, Collection<ModuleData>> source) {
        if (reader != null) {
            throw new IllegalStateException("Module reader already installed");
        }
        reader = Objects.requireNonNull(source, "source");
    }

    public List<InstalledModule> getInstalledModules(ItemStack host) {
        if (host == null || host.stackSize <= 0 || !(host.getItem() instanceof IModuleContainerItem)) {
            return Collections.emptyList();
        }
        if (reader == null) {
            throw new IllegalStateException("Wait for MekaSuit initialization before querying modules");
        }
        List<InstalledModule> result = new ArrayList<>();
        for (ModuleData data : reader.apply(host)) {
            result.add(new InstalledModule(data));
        }
        return Collections.unmodifiableList(result);
    }

    @Nullable
    public InstalledModule getInstalledModule(ItemStack host, ResourceLocation id) {
        for (InstalledModule module : getInstalledModules(host)) {
            if (module.getType().getId().equals(id)) {
                return module;
            }
        }
        return null;
    }

    public synchronized ModuleType get(ResourceLocation id)
    {
        return types.get(id);
    }

    public synchronized Collection<ModuleType> values()
    {
        return Collections.unmodifiableList(new ArrayList<ModuleType>(types.values()));
    }
}
