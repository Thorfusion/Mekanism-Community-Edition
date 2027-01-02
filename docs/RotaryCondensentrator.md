# Rotary Condensentrator

The button in the top left switches between gas → fluid and fluid → gas. Both directions exchange 1 mB for 1 mB. Facing the front of the machine, connect gas on the left and Forge fluid on the right. An ordinary fluid pipe can carry the liquid side of a conversion. Use a Pressurized Tube on the gas side.

## Pack settings

In `config/mekanism/MekanismCE.cfg`, the `mekce` category has two settings.

- `RotaryCondensentratorBaseRate` defaults to 1 mB per tick and accepts 1 through 10000. Each speed upgrade doubles throughput. The machine charges for the amount actually converted.
- `AdditionalRotaryFluids` defaults to an empty list. Add exact Forge registry names, one per line. For example, if your air mod registers a fluid called `compressedair`, use the following entry.

```text
S:AdditionalRotaryFluids <
    compressedair
>
```

The list creates a matching Mekanism gas. It preserves the original Forge fluid, including its texture and name. Unknown names and conflicts are skipped. The gaseous flag alone does not opt a fluid in. Fluids with extra NBT cannot round-trip through a gas tank and are rejected.

Install matching configs on clients and servers and restart after editing the list. Empty any tanks containing custom gases before removing entries.

With CraftTweaker you can also use `mods.mekanism.rotarycondensentrator.addFluid(<liquid:compressedair>);` in a startup script. Install the same script on both sides.

## Built-in conversions

Clean and dirty slurries are separate. For example, `clean_iron_slurry` and `dirty_iron_slurry` cannot be exchanged for molten iron.

With Nuclear installed, hydrofluoric acid uses `hydrofluoric_acid`. Uranium oxide, uranium hexafluoride, fissile fuel, superheated sodium and antimatter use the prefix `mekanism_`. Sodium keeps its Core mapping.

In `config/mekanism/MekanismNuclear.cfg`, the `radiation` category has `AllowRadioactiveFluidConversion=false`. Enabling it adds both directions for nuclear waste, spent nuclear waste, plutonium and polonium. Ordinary Forge storage may bypass Nuclear's gas containment rules. The fluid IDs remain registered when the setting is off so stored fluids survive a restart. Change the setting on both client and server.

Use JEI to look up the available conversions. A gas left in the machine by an older version can be extracted in fluid-to-gas mode.
