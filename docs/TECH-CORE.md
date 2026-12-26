# Trunnion: a general library for tech mods on Fabric

Design agreed 2026-12-26. Companion to [PLAN.md](PLAN.md) and [PAPER-TESTS.md](PAPER-TESTS.md).

A trunnion is the mount that carries a heavy machine. Mod id and package: `trunnion`. The folder is `core/`, and this document says `core` for short.

## The goal

A library any Fabric tech mod could use, that grows only as real mods need it.

- **Not a Tekkit library.** Nothing in `core` knows about EU, RedPower or any Tekkit mod. Tekkit is its first user, not its purpose.
- **Not a finished framework.** We don't build features on the chance that somebody wants them.
- **The balance:** build small, but choose shapes that leave room. Most code can be rewritten later. A few decisions can't, so those get the design effort now.

We don't extend or fork Fabric Loader or Fabric API. Two earlier test ports of large tech mods needed no patches to Minecraft; what they lacked was shared machinery.

## The main rule: core provides how, mods decide what

`core` supplies mechanisms. Anything that is a game design choice belongs to the mod.

| Area | `core` knows | The mod decides |
|---|---|---|
| Networks | What is connected, when it splits or merges, what is loaded | What flows, how much, losses, limits, what happens on overload |
| Machines | Saving, syncing, sleeping, waking, connecting parts | Tiers, speeds, slots, upgrades, power use |
| Energy | Nothing. It has no unit | EU, RF, rotation, steam, or no energy at all |
| Processing | Start, progress, pause, finish, and undoing a failed step | What goes in and out, which conditions apply |
| Screens | Widgets that show a value | Look, layout and theme |

**Test for every feature:** if two reasonable tech mods would want it to behave differently, that part is not `core`'s to decide.

## Decisions that are hard to undo

These end up in saved worlds or in every mod's code, so they are settled before the code that depends on them.

| Decision | The easy choice that would trap us | What we do instead |
|---|---|---|
| What a network connects | One node per block. An earlier port did this, which rules out several wires in one block | A node is a position **plus a part**. Ordinary cables just use a default part |
| What a machine is | A base class every machine extends. Earlier ports had 16 and 10 classes hanging off single base classes | A machine is a set of components held by a **host** |
| Where a machine lives | A machine is its block entity | The host can be a block, a multiblock, or a part sharing a block. A moving host is possible later |
| Amounts | An energy number built into the network | Whole-number `long` amounts, with the meaning left to the mod |
| Sides | Six fixed sides, always present | A side can be absent, and can be relative to the machine's front |
| Saved data | One fixed layout | Each component saves under its own id with a version number. Data from a missing add-on is kept, not deleted |
| Threads | Undefined | Changes happen on the main thread. Heavy calculations read a snapshot, so they can move off it later |
| Finding parts of a machine | By type, which fails with two inventories | By named key |
| Why something stopped | One "removed" event | Broken, unloaded, moved or unformed, so contents drop only when they should |
| Who owns stored contents | The network | The nodes. Networks are never saved, so splitting or unloading can't lose or copy anything |
| What a connection is | Yes or no | It can carry data, such as a gear ratio |
| Names | `tekkit` in the mod id and packages | `trunnion` from the first commit, because ids are stored in worlds |

Everything else, such as config files, widgets, rendering helpers and recipe indexing, can be replaced later. We keep those simple.

## Shape: small modules that don't depend on each other

```
core/
  base/        components, hosts, saving, syncing, sleep and wake
  network/     graphs of connected nodes
  process/     recipes and work in progress
  ui/          widgets and menu syncing
  render/      cable, tank and moving-part helpers
  multipart/   several parts in one block
  multiblock/  structures made of many blocks
  bridge/      Team Reborn Energy, JEI, Jade
  testkit/     fixtures, screenshots, benchmarks
```

- Each module depends on `base` at most. A mod can use networks without machines, or machines without our screens.
- **They meet through Fabric's own standards.** A machine exposes items, fluids or energy through API Lookup, and a network finds them there. A cable built on `core` therefore works with machines that aren't, and the reverse.
- Players install one jar. The split is for developers, and the build enforces it.
- A module is created when the first mod needs it. The list is a map, not a to-do list.

## How a mod plugs in

A sketch of the idea, not final code. This is the version corrected by the [paper tests](PAPER-TESTS.md), which also cover machines:

```java
interface NetworkType<N, C, S> {                 // node data, connection data, network state
    void nodes(NodeSource source, NodeOutput<N> out);        // zero, one or many per block
    default void neighbours(Node<N> node, NeighbourOutput out) { out.sixSides(node); }
    @Nullable C connect(Node<N> a, Node<N> b);               // null means they don't join

    S create(NetworkView<N, C> network);
    void structureChanged(S state, StructureChange<N, C> change);
    default void poke(S state, Node<N> node) {}
    default void tick(S state) {}                            // only for types that ask for it
}
```

- An EU cable mod keeps paths and losses in its state.
- A redstone wire mod keeps signal strengths, and never ticks.
- An item pipe mod keeps routes and travelling items.
- A rotating-shaft mod keeps speed and load.

All four fit without `core` knowing about any of them.

**No private shortcuts.** Components that ship with `core` use the same public interfaces as everybody else's. If ours need special access, the interface is wrong.

## How we keep it general without over-building

1. **Paper test.** Before building a module, write a page showing how three very different mods would use it: one of ours, one in a different style, and one awkward case. If a use doesn't fit, change the design. This costs a page, not a feature.
2. **Build only the part our mod needs,** in the shape the paper test proved.
3. **A stranger in the tests.** `example/` is a small mod with no link to Tekkit. It uses `core` only through its public interfaces, and CI builds and plays it on every change. It replaces today's smoke test.
4. **Two real uses before a promise.** An interface stays experimental until two different mods use it.
5. **When unsure, leave it out.** Adding later is easy. Removing breaks people.

| Module | Our use | Different style | Awkward case |
|---|---|---|---|
| network | EU cables with loss | Rotating shafts with speed and load | Several coloured wires in one block |
| base | Electric furnace | Steam multiblock with no energy | Machine on a moving frame |
| process | Macerator recipe | Recipe needing heat, with random by-products | A process with no items, such as a reactor |

## Promises to other developers

- **Public and internal code are separate.** Packages named `api` are for everyone. Packages named `impl` can change at any time, and CI stops mods from using them.
- **Each interface is marked** experimental or stable.
- **Breaking changes to stable interfaces happen only with a new Minecraft version,** when mods have to update anyway, and come with migration notes. CI compares each change with the last release and flags breaks.
- **`core` has its own version number, changelog and MIT licence,** separate from the Tekkit mods.
- **Version 0.x until IC2 and one unrelated kind of mod run on it.** Until then, others may use it but should expect changes.

It stays in the `tekkit-rework` repository for now, so a change and the mod that needs it can land together. Because `core` never depends on the mods, it can move to its own repository later without a redesign.

## What this costs

- The paper tests and the example mod add some work to every new module.
- General code can be slower than purpose-built code. The benchmarks decide: if a general interface costs too much, it gets a faster path that any mod can use.
- We will still get some things wrong. Version 0.x is the time to fix them.

## What is deliberately left out

No built-in energy system, machine tiers, ores, items, blocks or world generation. No scripting, no in-game editor, no support for other loaders. Mods bring all content.

## What exists and what we build

| Need | Fabric 26.4.1 already has | What `core` adds, when a mod needs it |
|---|---|---|
| Moving items and fluids | Transfer API with transactions, so a failed move undoes itself | Ready-made machine inventories, tanks, side settings, filters |
| Finding a neighbour's inventory or power | API Lookup, with a cached version for repeated use | Machines and networks use the cached version by default |
| Energy | Team Reborn Energy 5.0.0, a shared standard | An optional bridge to it. `core` has no energy unit of its own |
| Extra data on blocks, entities, chunks | Data Attachments, with saving and syncing | Nothing |
| Pipes, cables, wires | Nothing | **Network engine** |
| Machines | Nothing | **Machine framework** |
| Several parts in one block (RedPower wires, covers) | Nothing | **Multipart system** |
| Multiblock structures | Nothing | Pattern matching and formed-structure tracking |
| Machine recipes | Recipe types, custom ingredients, recipe syncing | Indexed lookup, so a machine doesn't scan every recipe |
| Menus and screens | Basic menu support | Widgets: energy bars, tanks, progress, side configuration |
| Configuration files | Nothing | A small config system with a Mod Menu screen |
| Events | Many, but not everything Forge had. An earlier port found no "block placed" event | Only the missing events a mod actually needs, as small mixins |
| Moving parts and connected models | Renderer and Model Loading APIs, which Sodium supports | Helpers for pipes, cables, tanks and spinning parts |
| Game tests | Server and client test APIs | Test kit: machine fixtures, screenshots, benchmarks |

## Performance built into the design

- **Networks** change only when something is placed, removed or loaded, and changes are applied once per tick. Breaking one cable re-checks only its own network. They never load a chunk by accident.
- **Plain cables have no block entity.** Each chunk keeps a compact list of its nodes.
- **Machines** sleep when idle, and wake when their inventory, power or redstone changes.
- **Syncing** sends only changed values, only to players who can see them. Full details go only to a player with the screen open.

## Using modern Minecraft properly

- **Draw still things as part of the world.** Cables, pipes and machine bodies are built into the chunk like ordinary blocks. Only moving parts get a special renderer, and those stop at a distance.
- **Use Fabric's renderer API, never raw graphics calls**, so Sodium can optimise our blocks too.
- **Use data files for recipes, tags, loot and ore generation**, so packs can adjust them without code.
- **Use item components** instead of custom item data.
- **Keep game logic on the main thread.** Move only self-contained calculations off it, and only when a benchmark shows the need.

## Living with lots of other mods

- **Always tested with the performance mods.** Sodium, Lithium, FerriteCore, ImmediatelyFast and Entity Culling all have 26.4.1 releases. C2ME is alpha, so it is tested but not required.
- **Shared standards only:** Transfer API, Team Reborn Energy and common tags such as `c:ingots/tin`, so other tech mods connect without special support.
- **Few mixins.** Each needs a written reason, does one small thing, and never replaces a whole Minecraft method.
- **Optional integrations** for JEI or REI, Jade and Mod Menu. Nothing breaks if they are missing.

## Proving it is fast

Every benchmark compares the change against `main` on the same machine in the same run, because CI machines vary in speed.

| Measured in CI | Why it is trustworthy |
|---|---|
| Counts: active machines, network rebuilds, packets, chunk redraws, special renderers | The same on any machine, so these can fail a build |
| Server time per tick in a test factory, for example 1,000 machines and 5,000 cables | Good for before-and-after comparison, not as an absolute number |
| Memory used per machine and per cable | Stable enough to track |

**Starting targets, to be adjusted after the first real measurements**

- 1,000 idle machines add close to nothing to the tick.
- A busy test factory stays under 10 ms of the 50 ms tick.
- No network rebuilds while nothing is being built or broken.

**What CI can't tell us:** frames per second. It draws in software, with no graphics card. Real FPS has to be checked on a machine that plays the game.

## Build order

| Stage | Driven by | Built in `core` | Paper-tested first |
|---|---|---|---|
| 1 | NetherOres | Nothing beyond the test kit. It is simple enough not to need `core` | |
| 2 | TubeStuff | `base`, `ui`, first benchmark | `base` |
| 3 | Machines and cables | `network`, `process`, `render`, energy bridge | `network`, `process` |
| 4 | Add-on mods | Little. This shows whether the interfaces hold up | |
| 5 | Large machines | `multiblock` | `multiblock` |
| 6 | RedPower-style wiring | `multipart` | `multipart`, sketched during stage 3 |

`multipart` comes last but is sketched early, because the node and host decisions above exist mainly to make room for it.

**Rules for `core`**

- No code from any restricted mod. It is written from scratch.
- Every feature has tests, a benchmark if it runs often, and a short usage example.
- When Minecraft updates, `core` is updated first.

## Where Fabric will still cost more

- **RedPower:** Project Red relies on CodeChickenLib, which has no Fabric version. Much of RedPower will be rebuilt on `core`, using Project Red as the reference.
- **Equivalent Exchange:** ProjectE's NeoForge code must be converted. Fabric forks exist and are worth checking first.
- **Fewer examples to follow.** The current Modrinth builds of Modern Industrialization and Create for Fabric stop at 1.20.1. Tech Reborn is on 26.4 and MIT licensed, so it is the best working reference.
