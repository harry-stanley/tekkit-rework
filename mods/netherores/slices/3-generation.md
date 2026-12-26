# 3. Generation

The ores appear in the Nether, except tin.

- Vein sizes, counts and heights from the spec, as data files, added to every Nether biome.
- Veins replace only netherrack.

**Server tests:** generate a fixed set of Nether chunks and compare the count and height of each ore with the spec, allowing for blocks a little outside the starting heights. Nothing but netherrack is replaced.

**Client tests:** a Nether view with ores in sight.

Basalt and soul sand areas have less netherrack, so they have fewer ores.
