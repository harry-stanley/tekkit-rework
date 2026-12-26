# 3. Generation

The ores appear in the Nether, except tin.

- Vein sizes, counts and heights from the spec, as data files, added to every Nether biome.
- Veins replace only netherrack.

**Server tests:** generate a fixed set of Nether chunks and compare the count and height of each ore with the spec, allowing for blocks a little outside the starting heights. Nothing but netherrack is replaced.

**Client tests:** a Nether view with ores in sight.

Basalt and soul sand areas have less netherrack, so they have fewer ores.

**Not tested:** generating next to fortresses and bastions, because the test worlds have no structures. A mistake of about one vein in eight is too small for the amounts test to see.
