# Module APIs and radiation

Compile against the `-API.jar` for the Minecraft and CE versions you target. Use a compile-only dependency. Leave the interfaces out of your add-on JAR so Forge loads the installed mod's classes. The Core JAR provides `mekanism.api`, including the radiation service. Guard references to packages owned by optional modules behind a check for the corresponding mod.

| Package | Owner | Use |
| --- | --- | --- |
| `mekanism.api.radiation` | Core | Read the active backend, environmental level, player dose and equipment coverage. Nuclear supplies the service. |
| `mekanism.nuclear.api` | Nuclear | Read fission and SPS status snapshots. |
| `mekanism.mekasuit.api.gear` | MekaSuit | Register upgrades and inspect installed modules. |
| `mekanism.ultimate.api` | Ultimate | Register chemicals and pigment recipes and access tanks. |

See the [module API guide](ModuleAPI.md) for mod IDs, availability and add-on examples.

## Computer integration

The [computer API and Lua examples](ComputerIntegration.md) cover reactor and machine readings. `RadiationAPI.getLevel(tile)` reads the ambient value at the tile. Check the backend for the units.

## Reading and releasing radiation

Call the API from the logical server thread after mods have initialized. In the absence of Nuclear, or when its `radiation.Enabled` setting is false, the backend is `DISABLED`. Environmental and player readings return zero and releases return false. Item shielding remains queryable independently of Nuclear.

```java
import mekanism.api.radiation.RadiationAPI;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

class ExampleIntegration {
    static boolean releaseWaste(World world, int x, int y, int z, long millibuckets) {
        return RadiationAPI.releaseGas(world, x, y, z, "nuclear_waste", millibuckets);
    }

    static double readDose(EntityPlayer player) {
        return RadiationAPI.getDose(player);
    }
}
```

- `getBackend()` identifies the units for `getLevel(world, x, y, z)` and `getDose(player)`. CE uses Sv/h and Sv. NuclearCraft uses Rad/t and Rad.
- `releaseGas` uses the gas registry name and amount in mB. Unknown or nonradioactive gases produce no source. `release` takes a positive finite CE source strength. Use the overload without a hold time. This version rejects nonzero delays.
- A release creates one environmental source. The selected system calculates exposure, armor and damage. Applying a second player dose would count the same release twice.
- `getShielding(entity)` returns the CE coverage fraction. `getItemShielding(stack)` reads one item. Implement `IRadiationGear` on armor and use the stack's current module settings. The optional `hasGeiger` and `hasDosimeter` methods control instrument lines on chest armor.
- Use `RadiationAPI.registerItemShielding(item, coverage)` during initialization for fixed coverage between 0 and 1. `IRadiationGear` takes precedence for items with dynamic shielding.
- Nuclear registers the provider. Add-ons call the static methods and do not need to import Nuclear implementation classes.

## NuclearCraft

Set these options in the `radiation` category of `config/mekanism/MekanismNuclear.cfg`.

| Setting | Default | Effect |
| --- | --- | --- |
| `UseNuclearCraftRadiation` | `true` | Use NuclearCraft 2 or Overhauled when its radiation system is enabled and the capabilities are available. CE handles radiation otherwise. |
| `NuclearCraftSourceScale` | `0.001` | Rad/t added to a loaded chunk per CE source unit. This is a game balance multiplier. Tune it for the pack. |

The server chooses the backend. When NuclearCraft handles radiation, CE reads the chunk and player capabilities and skips CE accumulation and damage. The handheld instruments and MekaSuit use the server's units. The CE HUD shows only the enabled MekaSuit instrument lines while NuclearCraft handles its ambient warnings. A release into an unloaded chunk returns false.

Existing CE exposure and sources stay in the CE save data. Switching systems does not convert accumulated dose. Explicitly disabling the bridge while keeping both radiation systems enabled leaves them independent.

NuclearCraft recognizes CE hazmat armor and enabled MekaSuit radiation shielding. Each qualifying armor piece supplies its slot's standard NuclearCraft hazmat resistance (2 helmet, 3 chest, 2 legs, 2 boots). Explicit NuclearCraft armor entries take priority, and installed NuclearCraft shielding still applies. MekaSuit support works with Core and Ultimate even if CE Nuclear is absent. Under CE radiation, NuclearCraft hazmat pieces also protect their matching slots.

If `heavy_water` is registered by NuclearCraft, CE mirrors its existing `heavywater` separator recipe unless the pack already has a recipe for the alternate fluid.

With CE Nuclear installed, compatible `ingotUraniumOxide` and `dustUraniumOxide` entries yield 500 mB of uranium oxide in the Chemical Oxidizer unless a recipe already exists. See the [Rotary Condensentrator settings](RotaryCondensentrator.md) for the fluid mappings and separate radioactive conversion opt-in.
