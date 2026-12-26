# Trunnion paper tests: base and network

2026-12-26. Companion to [TECH-CORE.md](TECH-CORE.md). Each module is tried against very different mods before any code exists. The point is to break the design cheaply. All code is a sketch of shape, not final names.

**Result:** both first sketches failed. The machine base needed six changes and the network needed seven. The corrected sketches are at the end of each part.

---

# Part 1: base (machines)

**First sketch:** a host holds components, found by their type. A component can save, load, sync and tick. A sleeping host wakes when something changes.

## Use 1, ours: IC2 electric furnace

Parts: an input slot, an output slot, a battery slot, an EU buffer (from the IC2 mod), and a smelting process.

*Walkthrough:* an item arrives in the input slot. The process wakes, checks the recipe, uses EU each tick, and puts the result in the output slot.

| Problem | Change |
|---|---|
| Three inventories have the same type, so "find by type" is ambiguous | **1. Look up by key, not type.** Each part of a machine has its own named key |
| A furnace with power arriving but nothing to smelt would be woken every tick | **2. Wake for specific reasons.** The process says which parts it listens to, instead of the whole machine waking for any change |
| Fabric transfers can be tried and then cancelled. Reacting too early would start smelting an item that never arrived | **3. Report changes only once a transfer is final** |

## Use 2, different style: 3×3×3 steam boiler

No energy. Water and fuel go in, steam comes out. Pipes connect to several different blocks of the structure.

*Walkthrough:* the structure forms, and one controller block owns the state. A pipe touching a port at the top asks for a tank and must get the steam tank. A pipe at the bottom must get the water tank.

| Problem | Change |
|---|---|
| "The machine's position" is not one position | **4. The host declares access points:** this tank, at this block, on this side. Components never expose themselves |
| Half of the boiler can be in an unloaded chunk | The host can be **paused**. Components don't run, and nothing is lost |
| Unforming the structure, breaking it and unloading it need different results | **5. Components are told why they stop:** broken, unloaded, moved or unformed. Only "broken" drops the contents |

## Use 3, awkward: furnace on a moving frame

A RedPower-style frame moves a running furnace one block, perhaps while a player has its screen open.

*Walkthrough:* the furnace leaves its old position and appears at a new one, still 60% through a smelt.

| Problem | Change |
|---|---|
| Anything that remembered its position now points to the wrong place | Components **ask the host where they are** and never store it. "Moved" from change 5 stops the contents dropping |
| "Wake at game time 48,200" is wrong if the machine was unloaded or paused in between | **6. Save the time remaining,** not the time to finish |
| The open screen refers to the old position | The menu refers to the host, and closes if that host stops for any reason except a move |

## Corrected sketch

```java
interface Host {
    Level level();
    Placement placement();                       // position and front; ask, never store
    <C extends Component> C get(ComponentKey<C> key);
    <A> void expose(BlockApiLookup<A, Direction> lookup, A api, AccessPoint where);
    void changed(Component component);           // needs saving; wakes its listeners
}

interface Component {
    default void start(Host host) {}
    default void stop(StopReason reason) {}      // BROKEN, UNLOADED, MOVED, UNFORMED
    default void save(ValueOutput out) {}
    default void load(ValueInput in, int savedVersion) {}
}

interface Worker extends Component {
    int work();                                  // ticks until it wants to run again, or SLEEP
}
```

A furnace says "process listens to input, output and energy" when it is defined.

**Still fits everything?** The furnace, the boiler and the moving frame all work without `base` knowing about energy, recipes or structures. A filter on a pipe cover also works: its host is one part of a shared block.

---

# Part 2: network

**First sketch:** `connects(a, b)` says yes or no. The mod keeps one state per network. `changed` reports any change, and `tick` is optional.

## Use 1, ours: IC2 cables

Cables lose EU over distance, and melt if the voltage is too high. Machines touch the cables but aren't cables.

*Walkthrough:* a generator offers EU. The mod finds paths to machines, applies losses and delivers. One cable gets too much voltage and melts.

| Problem | Change |
|---|---|
| A cable melting removes a block while its own network is still running | **1. Changes made during a tick are queued** and applied afterwards |
| The machines are not part of the network, and may come from other mods | **2. Networks have endpoints:** a node's side facing something outside. They are looked up through Fabric's cached lookup when used, never stored as objects |
| 5,000 cables with 5,000 block entities is a lot of memory for blocks that only conduct | **3. Nodes come from the block itself,** and each chunk keeps a compact list. A block entity is needed only if the block has something else to store |

## Use 2, different style: rotating shafts

Shafts carry speed and load. A gear pair reverses direction or doubles the speed. Shafts must visibly turn at the right speed.

*Walkthrough:* a water wheel turns a shaft, a gear doubles the speed, and two drills use the load.

| Problem | Change |
|---|---|
| A connection isn't only yes or no: this one is "times two, reversed" | **4. A connection can carry data.** `connect` returns that data, or nothing if the two don't join |
| Every shaft must show its speed on players' screens | **5. A node can have one visible value** that Trunnion sends to nearby players in batches. Glowing wires and pipe contents need the same |
| Two gears can form an impossible loop | The mod detects it and breaks a shaft. The queue from change 1 covers this |

## Use 3, awkward: RedPower wires

Up to six wires in one block, one on each face. Wires go round the outside corner of a block, so they join a wire in a **diagonal** position. A bundled cable carries 16 separate colours.

*Walkthrough:* a red wire and a blue wire both join a bundled cable. A signal on red must not reach blue.

| Problem | Change |
|---|---|
| Neighbours aren't only the six touching blocks | **6. The mod lists possible neighbours,** within one block in any direction, diagonals included. The default is the usual six |
| Red and blue touch the same cable but must stay separate | One block can supply **many nodes**. A bundled cable supplies 16, one for each colour. No special case is needed |
| A signal changes without anything being built, and wires never tick | **Structure changes and nudges are separate events.** `poke` means "something next to you changed" |

## Extra check: item pipes and chunk borders

Pipes hold travelling items, and pipelines are often half unloaded.

| Problem | Change |
|---|---|
| If the network owned the items, splitting or unloading it could lose or copy them | **7. Networks are never saved.** Anything that must survive belongs to a node, and the network state is rebuilt from the nodes |
| Unloading looks like the pipe being cut | Every change says why: placed, broken, loaded, unloaded or moved |
| Walking along a chunk border would rebuild a long pipeline again and again | Changes are collected and applied once per tick |

## Corrected sketch

```java
record NodeKey(BlockPos pos, int part) {}        // the mod chooses what "part" means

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

**Still fits everything?** EU cables, shafts, bundled wires and item pipes all work without Trunnion knowing which one it is running.

---

# What the paper tests can't answer

These need real code and a benchmark, in this order:

1. **Is a bundled cable as 16 nodes cheap enough?** Compare 5,000 bundled cables (80,000 nodes) with 5,000 plain ones.
2. **Is the generic network fast enough for EU?** Compare it with a purpose-written grid. The aim is no more than about 20% slower.
3. **How much does crossing chunk borders cost?** Walk a player along a long pipeline.

# Left out on purpose

- **Long-distance links,** such as wires strung between pylons or wireless links. The design leaves room to add stored links later. Nobody needs them yet.
- **Adding components to other mods' machines.** Possible later, because components have ids.
- **One-way connections.** The mod can already store a direction in the connection data.

# Next paper tests

`process` before IndustrialCraft 2 starts, and `multipart` alongside it. `ui` only needs a short one.
