# Module APIs and radiation

Compile against the `-API.jar` for the Minecraft and CE versions you target. Use a compile-only dependency. Leave the interfaces out of your add-on JAR so Forge loads the installed mod's classes. The MDK ZIP contains the same sources. The Core JAR provides `mekanism.api`, including the radiation service. Guard references to packages owned by optional modules behind a check for the corresponding mod.

| Package | Owner | Use |
| --- | --- | --- |
| `mekanism.api.radiation` | Core | Read the active backend, environmental level, player dose and equipment coverage. Nuclear supplies the service. |
| `mekanism.nuclear.api` | Nuclear | Read fission and SPS status snapshots. |
| `mekanism.mekasuit.api.gear` | MekaSuit | Register upgrades and inspect installed modules. |
| `mekanism.ultimate.api` | Ultimate | Register chemicals and pigment recipes and access tanks. |
| `defense.api` | DefenseTech | Use the existing module interfaces. |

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

- `getBackend()` identifies the units for `getLevel(world, x, y, z)` and `getDose(player)`. CE uses Sv/h and Sv.
- `releaseGas` uses the gas registry name and amount in mB. Unknown or nonradioactive gases produce no source. `release` takes a positive finite CE source strength. Both methods have a final optional hold time in ticks. Decay waits for that period while exposure starts immediately.
- A release creates one environmental source. The selected system calculates exposure, armor and damage. Applying a second player dose would count the same release twice.
- `getShielding(entity)` returns the CE coverage fraction. `getItemShielding(stack)` reads one item. Implement `IRadiationGear` on armor and use the stack's current module settings. The optional `hasGeiger` and `hasDosimeter` methods control instrument lines on chest armor.
- Nuclear registers the provider. Add-ons call the static methods and do not need to import Nuclear implementation classes.

## IC2 equipment

IC2's hazmat helmet, chestplate, leggings and boots contribute 25%, 40%, 20% and 15% CE shielding respectively. Durability does not change these values. CE hazmat and enabled MekaSuit shielding units can cover the other slots. When the total reaches 100% and at least one equipped piece provides active `IRadiationGear` shielding, CE blocks IC2 radiation damage while the armor is worn. IC2 keeps its own potion timer. Removing protection can expose a player to any remaining effect. CE leaves purely IC2 suits and other damage sources alone.

Call `RadiationAPI.registerItemShielding(item, coverage)` during mod initialization to register a fixed fraction between 0 and 1 for another mod's armor. The item's own `IRadiationGear` implementation takes priority, so disabling a module still removes its coverage.

## NuclearCraft

NuclearCraft 1.9g has no native radiation system. CE handles radiation on this version. DefenseTech uses the same optional API for its existing fallout, so gear providing CE coverage also protects against that exposure. Other add-ons can call the same service.

With NuclearCraft present, one compatible hydrogen, deuterium or tritium cell exchanges 1,000 mB and returns the empty cell. Existing Forge container registrations take priority.

With CE Nuclear installed, compatible `ingotUraniumOxide` and `dustUraniumOxide` entries yield 500 mB of uranium oxide in the Chemical Oxidizer unless a recipe already exists. See the [Rotary Condensentrator settings](RotaryCondensentrator.md) for the fluid mappings and separate radioactive conversion opt-in.
