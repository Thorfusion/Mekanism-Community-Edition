<p align="center">
  <img src="https://files.thorfusion.com/mekanism/MEKBANNERWHITENEW.png" alt="Mekanism Community Edition banner" />
</p>

Mekanism Community Edition (Mek:CE) is a community-maintained fork of Mekanism for Minecraft **1.7.10** and **1.12.2** on Forge. It began as a collection of fixes for the Terralization modpack. Today we support both versions long term, backport machines and equipment from newer Mekanism, and develop new ways to process resources and generate power. We also fix crashes, item duplication bugs, and performance problems. MEK:CE also backports V10 features like the MekaSuit and fission reactors, and improves mod compatibility. Our goal is to keep the two versions close in gameplay.

## What CE adds and fixes on both versions

These are just a few highlights. Mekanism CE does a lot more.

- **Ultimate Factories.** Upgrade from an Elite Factory’s seven processing slots to nine and run more jobs in parallel.
- **Nuclear fission.** Build a multiblock fission reactor and process the radioactive waste it produces.
- **Modular equipment.** Use the Modification Station to install upgrades in your MekaSuit armor and Meka-Tool.
- **Reworked biofuel.** Ferment BioGas with yeast to make ethanol for a Bio-Generator. Modpacks can also enable the legacy recipes to use Bio Fuel directly.
- **Immersive Deuterium.** A Filter Upgrade lets the Electrolytic Separator collect heavy water during electrolysis. Process it into deuterium for fusion fuel.
- **Bug and duplication fixes.** CE fixes longstanding crashes and inventory bugs, including duplication issues with Personal Chests and Chemical Washers.
- **Improved modpack compatibility.** Mekanism machines process raw ores from other mods and poor ores from Railcraft. Control circuit recipes can also use silicon supplied by other tech mods.
- **Performance fixes.** CE reduces the work the server does each tick to run factories and distribute power through cable networks.
- **More control for pack authors.** Choose which dimensions allow Wind Generators and set the IndustrialCraft 2 power tiers for Mekanism machines and generators.

## Modules and downloads

Choose your Minecraft version on the module’s file list. The combined `ALL` jar and changelogs are available from [GitHub Releases](https://github.com/Thorfusion/Mekanism-Community-Edition/releases).

| Module | What it adds | CurseForge | Modrinth |
| --- | --- | --- | --- |
| Core | Ore processing, factories, storage, and networks for moving items, fluids, gases, and energy. | [Files](https://www.curseforge.com/minecraft/mc-mods/mekanism-ce/files/all) | [Versions](https://modrinth.com/mod/mekanism-community-edition/versions) |
| Generators | Heat, solar, wind, and biofuel generators, plus industrial turbines and fusion reactors. | [Files](https://www.curseforge.com/minecraft/mc-mods/mekanism-ce-generators/files/all) | [Versions](https://modrinth.com/mod/mekanism-community-edition-generators/versions) |
| Tools | Armor and tools made from materials such as bronze and osmium, including paxels that combine a pickaxe, axe, and shovel. | [Files](https://www.curseforge.com/minecraft/mc-mods/mekanism-ce-tools/files/all) | [Versions](https://modrinth.com/mod/mekanism-community-edition-tools/versions) |
| Ultimate | Ultimate-tier factories, chemical tanks, pigment processing, the Painting Machine, and the Nutritional Liquifier. | [Files](https://www.curseforge.com/minecraft/mc-mods/mekanism-ce-ultimate/files/all) | [Versions](https://modrinth.com/mod/mekanism-community-edition-ultimate/versions) |
| Nuclear | Fission reactors, radioactive waste processing, and antimatter production in the Supercritical Phase Shifter. | [Files](https://www.curseforge.com/minecraft/mc-mods/mekanism-ce-nuclear/files/all) | [Versions](https://modrinth.com/mod/mekanism-community-edition-nuclear/versions) |
| MekaSuit | Modular powered armor, the Meka-Tool, and the Modification Station for installing upgrades. | [Files](https://www.curseforge.com/minecraft/mc-mods/mekanism-ce-mekasuit/files/all) | [Versions](https://modrinth.com/mod/mekanism-community-edition-mekasuit/versions) |
| DefenseTech **(1.7.10 only)** | Missiles, launchers, and radar systems. | [Files](https://www.curseforge.com/minecraft/mc-mods/mekanism-ce-defensetech/files/all) | [Versions](https://modrinth.com/mod/mekanism-community-edition-defensetech/versions) |

## For modpacks

Choose files for your Minecraft version and keep the CE version the same across modules. Install the combined `ALL` jar from GitHub Releases or Maven, or install Core with your chosen add-ons from CurseForge or Modrinth.

- **Nuclear** requires Core, Generators, and Ultimate on both versions.
- **MekaSuit** requires Core and Ultimate on both versions. Install Generators to add the Solar Recharging Unit for the helmet and the Geothermal Generator Unit for the leggings. The Jetpack and Charge Distribution units need polonium pellets. The Gravitational Modulating Unit needs antimatter pellets. The Elytra Unit needs both and also requires Et Futurum Requiem on 1.7.10. The Radiation Shielding Unit needs a lead block and Ultimate's Industrial Alarm needs lead ingots. Install Nuclear or supply the same OreDictionary entries through another mod.
- **DefenseTech** requires Core on 1.7.10. With Nuclear installed, fallout stays at full strength for five Minecraft days before fading. A Geiger Counter shows how long this lasts. A full Hazmat Suit or a MekaSuit with Radiation Shielding Units enabled in all four pieces protects against exposure. Individual pieces provide partial protection. In `config/mekanism/DefenseTech.cfg`, set `Nuclear Fallout Days` to change the duration for new fallout or use `0` for immediate decay. Set `Pollutive Nuclear=false` to disable the contamination, mob, and weather effects.
- With **DefenseTech and Nuclear** installed together, the Elite Launcher Control Panel uses a Fission Reactor Logic Adapter and the EMP Tower uses a Supercharged Coil. With Core alone, those slots take a Reinforced Alloy and a Basic Universal Cable, respectively.
- **Ultimate Launcher (1.7.10).** Upgrade the Elite platform, control panel, and support frame to launch Antimatter and Red Matter missiles. Leave a 2×6 space on the ground and six blocks of clearance for the platform, then place the frame and panel against its edge.
- **1.7.10 packs** should include ForgeMultipart and its matching CodeChicken libraries.
- **Fusion reactors.** `FusionReactorEnergyEfficiency` and `FusionReactorSteamTransferEfficiency` both default to `0.005`. Existing packs keep their configured values. Edit `config/mekanism/MekanismCE.cfg` on 1.7.10 or `config/mekanism/MekanismGenerators.cfg` on 1.12.2. For legacy Mekanism output, set energy efficiency to `0.05` and steam efficiency to `0.1`.

List the mod as **Mekanism Community Edition** in your pack credits. When distributing it, include the license and its copyright notices for the version you ship. [1.7.10 license](https://github.com/Thorfusion/Mekanism-Community-Edition/blob/1.7.10/LICENSE.md) · [1.12.2 license](https://github.com/Thorfusion/Mekanism-Community-Edition/blob/1.12.2/LICENSE.md)

Official modpacks include [Terralization](https://www.technicpack.net/modpack/terralization.654195) and [The Lost Era](https://modrinth.com/modpack/the-lost-era).

## Building and Maven

The [module API guide](docs/ModuleAPI.md) covers Nuclear readings, MekaSuit upgrades and Ultimate chemicals and recipes.

Check out the branch for your Minecraft version and run `./gradlew fullBuild` (`gradlew.bat fullBuild` on Windows) with JDK 25. Gradle uses a Java 8 toolchain for Minecraft and writes the artifacts to `output/`.

For Maven, use `https://mavenfiles.thorfusion.com/thorfusion/` for releases or `https://mavenfiles.thorfusion.com/dev/` for development builds. The coordinates are `mekanism:Mekanism-Community-Edition:<minecraft-version>-<ce-version>:<classifier>`, with classifiers such as `Core`, `Generators`, or `ALL`. [Release versions](https://mavenfiles.thorfusion.com/thorfusion/mekanism/Mekanism-Community-Edition/maven-metadata.xml) · [Development versions](https://mavenfiles.thorfusion.com/dev/mekanism/Mekanism-Community-Edition/maven-metadata.xml)

Before tagging a release, set each module’s `*_release_type` to `stable`, `beta`, or `alpha` in the branch’s `gradle.properties`.

[Project wiki](https://github.com/Thorfusion/Mekanism-Community-Edition/wiki) · [Report an issue](https://github.com/Thorfusion/Mekanism-Community-Edition/issues) · [Discord](https://discord.gg/ykaB7EnYQj)
