package mekanism.api.computer;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import mekanism.api.energy.IStrictEnergyStorage;

/** Stable, ordered single-value getters for computer adapters and Java add-ons. */
public final class ComputerMethods<T> {
    private final Class<T> type;
    private final String name;
    private final String[] names;
    private final Map<String, Function<T, ?>> getters;

    private ComputerMethods(Builder<T> builder) {
        type = builder.type;
        name = builder.name;
        getters = new LinkedHashMap<>(builder.getters);
        names = getters.keySet().toArray(new String[0]);
    }

    public static <T> Builder<T> builder(Class<T> type, String name) {
        return new Builder<>(type, name);
    }

    /**
     * Standard CE energy getters plus explicit joule names for networks where another
     * peripheral driver already provides getEnergy in its own units.
     */
    public static <T extends IStrictEnergyStorage> Builder<T> powered(Class<T> type, String name) {
        return builder(type, name)
              .add("getEnergy", IStrictEnergyStorage::getEnergy)
              .add("getMaxEnergy", IStrictEnergyStorage::getMaxEnergy)
              .add("getEnergyJoules", IStrictEnergyStorage::getEnergy)
              .add("getMaxEnergyJoules", IStrictEnergyStorage::getMaxEnergy);
    }

    public String getName() {
        return name;
    }

    public String[] getNames() {
        return names.clone();
    }

    public Object read(IComputerPeripheral tile, int index) throws NoSuchMethodException {
        if (index < 0 || index >= names.length) {
            throw new NoSuchMethodException(String.valueOf(index));
        }
        return read(tile, names[index]);
    }

    public Object read(IComputerPeripheral tile, String method) throws NoSuchMethodException {
        Function<T, ?> getter = getters.get(method);
        if (getter == null) {
            throw new NoSuchMethodException(String.valueOf(method));
        }
        return getter.apply(type.cast(tile));
    }

    public static final class Builder<T> {
        private final Class<T> type;
        private final String name;
        private final Map<String, Function<T, ?>> getters = new LinkedHashMap<>();

        private Builder(Class<T> type, String name) {
            this.type = Objects.requireNonNull(type);
            this.name = Objects.requireNonNull(name);
        }

        /** Return numbers, strings or booleans. Never expose mutable stacks or tanks. */
        public Builder<T> add(String method, Function<T, ?> getter) {
            if (method == null || method.isEmpty() || getters.putIfAbsent(method, Objects.requireNonNull(getter)) != null) {
                throw new IllegalArgumentException("Missing or duplicate computer method " + method);
            }
            return this;
        }

        public ComputerMethods<T> build() {
            return new ComputerMethods<>(this);
        }
    }
}
