# Plan

Draft, 2026-12-26. Nothing here has been created yet. Items marked **(prove)** are assumptions that phase 0 tests.

## 1. Principles

These come from an earlier feasibility test.

- **Seen means done.** Work isn't finished until a headless client has opened it, clicked it and taken a screenshot.
- **Slices, not layers.** Each slice is one complete, playable feature.
- **Features own their files.** No shared registration files, and generated files are never committed.
- **One behaviour target:** Tekkit Classic, Minecraft 1.2.5.
- **One shared `core` library,** instead of a base layer per mod.

## 2. Target

- **Minecraft 26.4.1** (released 2026-12-17), **Java 25**.
- **Fabric** (decided 2026-12-26): Loader 0.20.1, Fabric API 0.170.1+26.4.1. Its official client test API opens the real game, clicks through screens and compares screenshots, and works on 26.4.1 today.
- **A shared tech library, `core`, named Trunnion,** fills the gaps Fabric leaves for large tech mods. Its design is in [TECH-CORE.md](TECH-CORE.md).
- **Everything can be built and tested on a Linux machine without a screen.**
- The version is pinned in one file. Minecraft now ships breaking updates every few months, so moving version is its own task and never part of a port.

## 3. Which mods, and in what order

About half the pack already runs on current Minecraft, so the effort should go to what is missing. Licences marked * come from repository or Modrinth metadata, or were not found; they matter only if you ever share a port. The mod list comes from a wiki, because Technic's own page could not be read.

**Already exists: use it, don't port it**

| Mod | Current version |
|---|---|
| BuildCraft | BuildCraft Community Edition, 26.4.1, both loaders |
| Additional Pipes | BCCE team's version; its README says some features are missing |
| ComputerCraft | CC: Tweaked, 26.4.1, both loaders |
| Balkon's Weapon Mod | Legacy version, 26.4.1, both loaders |
| Iron Chests | 26.2, separate Fabric and NeoForge projects |
| NEI | Replaced by JEI, 26.4.1, both loaders |

**Source available: port it**

| Mod | Starting point | Licence |
|---|---|---|
| NetherOres | 1.2.3 source, 6 Java files | MIT |
| TubeStuff + Immibis Core | 48.2.1, May 2012 | MIT |
| Compact Solars | 1.2.5 source | GPL-3.0 |
| Charging Bench | 2012 source | Author allows ports, except code derived from IC2 |
| IC2 Nuclear Control | 2012 source | BSD |
| Wireless Redstone CBE | 1.12 source | MIT* |
| Equivalent Exchange 2 | ProjectE, up to 1.21.1 | MIT; EE2 itself is all rights reserved* |
| RedPower 2 | Project Red, up to 1.21.1 | MIT*; RedPower itself has no usable source or licence |
| Dimensional Anchors | 1.7.2 source | Conflicting: MIT in the repository, modified AGPL on the author's page |

**Not in this repository**

IndustrialCraft 2, Railcraft and RedPower 2 do not allow modified versions to be published, or have no usable licence. No code, assets or decompiled source from them may ever be committed here, not even briefly, because Git history keeps it. The same goes for any other mod until its licence has been read and recorded in its `SOURCE.md`.

Advanced Machines, Power Converters and ccSensors are small enough to rewrite from behaviour.

| Mod | Starting point |
|---|---|
| EnderStorage | Public source, MIT*. Its 26.x version is NeoForge only. |
| MFFS | Public 1.2.5-era source (LGPL-3.0 according to its author). |

**Order**

1. **NetherOres**: tiny and standalone, proves the pipeline end to end.
2. **TubeStuff**: the pilot. MIT source from the right era, with machines and GUIs that exercise client tests.
3. **`core`** energy, networks and machines.
4. **Compact Solars, Charging Bench, Nuclear Control.** They connect to IC2, so check each for IC2-derived code first.
5. **Equivalent Exchange 2**, converted from ProjectE.
6. **RedPower 2 style features**, built on `core` with Project Red as the reference.
7. The rest: Wireless Redstone, Power Converters, ccSensors, Dimensional Anchors, EnderStorage, MFFS.

`core` is MIT licensed so mods under GPL, AGPL and MIT can all use it. Code never moves between mods with different licences.

## 4. Structure

```
core/                 Trunnion, the shared library
mods/<mod>/           one folder per mod, each builds its own jar
  SOURCE.md LICENSE   where the code came from, and its licence
  SPEC.md             what the mod did in Tekkit Classic
  slices/             one short file per feature, with its status
  src/                code, assets and tests
smoke/                test block, removed once a real mod replaces it
pack/                 runs all the mods together
docs/                 plan, workflow, designs
tools/                setup and test scripts
```

Folders appear when they are needed. How a mod gets ported is in [WORKFLOW.md](WORKFLOW.md).

## 5. Phases

| Phase | Work | Done when |
|---|---|---|
| 0. Prove the setup | One test block | It builds, and the real client opens it without a screen and returns correct screenshots |
| 1. First port | NetherOres | It goes from spec to merged pull request |
| 2. Pilot | TubeStuff, and Trunnion's machine base | It has been played, and the workflow is corrected from what we learned |
| 3. Core | Networks and processing | Generator, cable and machine work together |
| 4. Main mods | The order in section 3 | Each mod passes its spec |
| 5. Pack | Balance, cross-mod recipes, server test | The mods play together as Tekkit Classic did |

## 6. Decisions

| Decision | Choice |
|---|---|
| Loader | Fabric |
| Shared library | General-purpose, not Tekkit-specific. Named Trunnion |
| Existing modern mods | Use them where they exist (default, still open) |
| How strict is "Tekkit Classic"? | Same behaviour and numbers, modern ore generation and recipe data (default, still open) |
