# 1. Ores

The eight blocks can be placed, mined and smelted.

- Mod id and package: `netherores`, `tekkit.netherores`. Block ids: `nether_coal_ore`, `nether_diamond_ore` and so on.
- Blocks, items, names, a creative tab entry, and the game's own ore marks over its netherrack texture.
- Drops, pickaxe levels and hardness.
- Smelting for every ore except tin.
- Tags: not in the ordinary ore tags such as `c:ores/iron`, so other mods' machines don't give the wrong amount.

**Server tests:** each ore drops exactly one of itself, also with Fortune; each pickaxe level works and the one below drops nothing; each smelting result and count; solid like netherrack; not in the ordinary ore tags.

**Client tests:** all eight side by side, in the world and in the inventory, with the right names; mine one and pick it up; smelt one in a furnace.

**Left out:** tin smelting (slice 4).
