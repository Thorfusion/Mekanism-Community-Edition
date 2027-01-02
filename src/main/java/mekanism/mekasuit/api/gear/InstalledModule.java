package mekanism.mekasuit.api.gear;

/** Immutable snapshot of one installed upgrade, including its effective configuration. */
public final class InstalledModule {
    private final ModuleData data;

    public InstalledModule(ModuleData source) {
        data = new ModuleData(source.getType(), source.getInstalledCount(), source.isEnabled(),
              source.getMode(), source.getConfig());
    }

    public ModuleType getType() {
        return data.getType();
    }

    public int getInstalledCount() {
        return data.getInstalledCount();
    }

    public boolean isEnabled() {
        return data.isEnabled();
    }

    public String getMode() {
        return data.getMode();
    }

    public boolean getBooleanConfig(String key) {
        return data.getBooleanConfig(key);
    }

    public String getEnumConfig(String key) {
        return data.getEnumConfig(key);
    }
}
