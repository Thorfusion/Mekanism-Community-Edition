# Writing a Mekanism CE add-on

These entry points target Mekanism CE 9.10.54 for Minecraft 1.7.10 and 9.12.19 for Minecraft 1.12.2. Compile against the matching `-API.jar` as a compile-only dependency. Install the actual CE modules at runtime. Keep CE classes out of your own JAR. The 1.7.10 MDK also includes the API sources.

| Runtime owner | Mod ID | Java entry points |
| --- | --- | --- |
| Core | `Mekanism` on 1.7.10, `mekanism` on 1.12.2 | [Radiation and shielding](RadiationAPI.md), [computer monitoring](ComputerIntegration.md) |
| Nuclear | `mekanismnuclear` | `mekanism.nuclear.api.IFissionReactor` and `ISPS` |
| MekaSuit | `mekanismmekasuit` | `mekanism.mekasuit.api.gear.ModuleRegistry` |
| Ultimate | `MekanismUltimate` on 1.7.10, `mekanismultimate` on 1.12.2 | `mekanism.ultimate.api.UltimateAPI` |

Keep optional module references in a separate integration class. Load it after checking the installed mod and version, or declare a Forge dependency if your add-on requires the module. Earlier development builds can have the same version number. When supporting those, check for `IFissionReactor`, `InstalledModule` or `UltimateAPI` by fully qualified class name before loading the corresponding integration.

## Nuclear

Read an already loaded tile on the logical server thread. Fission ports and logic adapters implement `IFissionReactor`. Supercritical Phase Shifter ports implement `ISPS`. Take one immutable snapshot for each poll. When `isFormed()` is false the structure may be incomplete or its controller unavailable. Reading a port leaves unloaded controller chunks alone.

```java
if (tile instanceof IFissionReactor) {
    IFissionReactor.Status status = ((IFissionReactor) tile).getStatus();
    if (status.isFormed()) {
        long fuelMB = status.getFuel();
        double temperatureK = status.getTemperature();
    }
}
```

Amounts are in mB, rates in mB/t, temperatures in kelvin and damage in percent. SPS energy and usage are in J and J/t. Use the shared Core radiation service for exposure. It reports which backend supplies the readings.

## MekaSuit

Register the same upgrade on the server and client during post-initialization. Supply a dedicated item registered by your mod. Its plain stack must have zero metadata, no custom NBT and enough room to return the full installed count in one stack.

```java
ModuleRegistry modules = ModuleRegistry.getInstance();
ResourceLocation id = new ResourceLocation("example", "boots_upgrade");
ModuleType type = ModuleType.builder(id, ModuleTarget.BOOTS)
        .maxInstallCount(2).energyCost(125).build();
modules.register(type, upgradeItem, behavior);
```

Supply a translation for `module.example.boots_upgrade` in your add-on so the station can display its name. Use the two-argument overload for an upgrade with no callbacks. The Modification Station checks targets, conflicts and counts. It returns the bound item on removal. The optional `IModuleBehavior` receives a copy of the updated host and the number of units installed or removed.

While armor is worn or the Meka-Tool is selected, `onServerTick` runs once per enabled upgrade type with enough power. Return true when the upgrade does work to spend its configured joules once for that tick. Creative players pay no energy. Check `getInstalledCount()` if behavior scales with the number installed.

Read upgrades with `modules.getInstalledModules(host)` or `modules.getInstalledModule(host, id)`. The latter returns null if absent. The immutable snapshots expose count, enabled state, mode and configuration. Query again after a change.

## Ultimate

Use `UltimateAPI.get()` during post-initialization on both sides. Register each immutable non-gas type under a stable lowercase `modid:name` of at most 256 characters. Keep the same kind and name across saves. For gases, use Core's `GasRegistry` and look them up with `api.resolve(ChemicalKind.GAS, gasName)`. An unknown name returns null.

```java
UltimateAPI api = UltimateAPI.get();
IChemicalTypeCE ink = api.register(myPigment);
api.pigments().addExtraction(new ResourceLocation("example", "extract_ink"),
        ItemIngredientCE.direct(inputStack, false), api.stack(ink, 32));
```

Give each recipe a unique ID. `api.pigments()` supports extraction, mixing and painting. The corresponding `getExtraction`, `getMixing` and `getPainting` methods match ingredients. Check quantities before consuming them. For mixing, call `hasRequiredAmounts` in each possible order. Painting duration is in ticks.

Use `api.itemHandler(stack)` for a single portable container or `api.tileHandler(tile, face)` for a loaded machine. Both return null when unavailable. Pass the connected face for automation. A null face requests unsided access. Check the tank count and transfer permissions. Simulate with `Action.SIMULATE`, then account for the actual quantity returned by `Action.EXECUTE`. A retained CE tank view respects subsequent side changes.

Ultimate's separate energy, fluid, frequency, heat, inventory, security and world-data interfaces are experimental. They have no public service lookup. Use the existing Forge or Core integrations for those operations.
