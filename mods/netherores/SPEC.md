# NetherOres: what it did

From the source in [SOURCE.md](SOURCE.md). Behaviour that comes from Minecraft itself was checked in the 1.2.5 client. Where the code and its own comments disagree, the code wins, because that is what people played.

## Blocks

Eight ores in netherrack. All have hardness 5, need a pickaxe, sound like stone and give no light. Blast resistance is 0.6 on today's scale, against 0.4 for netherrack and 6 for stone.

| Ore | Name in game | Pickaxe | Smelts into | Macerates into |
|---|---|---|---|---|
| Coal | Nether Coal | Stone | 1 coal | 2 coal |
| Diamond | Nether Diamond | Iron | 1 diamond | 2 diamond |
| Gold | Nether Gold Ore | Iron | 1 gold ore | 4 gold dust |
| Iron | Nether Iron Ore | Stone | 1 iron ore | 4 iron dust |
| Lapis | Nether Lapis Lazuli | Iron | 8 lapis lazuli | 8 lapis lazuli |
| Redstone | Nether Redstone Ore | Iron | 6 redstone | 6 redstone |
| Copper | Nether Copper Ore | Stone | 1 copper ore | 2 copper ore |
| Tin | Nether Tin Ore | Stone | 1 tin ore | 2 tin ore |

- Mining drops the block itself, always one. Fortune does nothing. No experience from mining or smelting.
- Smelting takes the normal 10 seconds.
- Copper and tin only smelted, macerated and generated if another mod supplied that ore. The blocks always existed.
- Each ore had its own ore dictionary name (`oreNetherIron`), so machines did not treat it as the ordinary ore.

## Danger

**Angry pigmen.** When a player mines an ore and it drops, every zombie pigman in a box reaching 32 blocks from the ore in each direction is hit by that player for 0 damage: it flinches, is knocked back and becomes angry. Each of them also angers pigmen within 32 blocks of itself, without hitting them. Mining in creative mode, or with the wrong tool, angers nobody.

**Arming.** Whenever an ore is removed, for any reason, it looks for another ore to arm:

1. It makes up to 3 tries. Each picks one of the 27 positions in the 3×3×3 cube around it, at random.
2. Only the 8 corners count. The other 19 positions waste the try.
3. The first try that finds a nether ore of any kind arms it, plays the fuse sound where the removed ore was, and stops.

So one removed ore arms at most one other. With ores at all 8 corners the chance is 65%, and with one ore at one corner it is 11%. The original comments say "adjacent" and "will not stop at arming only one". The code did neither.

**Exploding.** An armed ore gives off smoke from its open faces, except the bottom one. After 75 ticks (3.75 seconds) it explodes with power 2, starting fires. A creeper is 3 and TNT is 4. Blocks broken by the blast have a 30% chance to drop.

- Ores destroyed by a blast can arm others, so explosions chain.
- Mining an armed ore in time stops it exploding and drops the normal ore. That removal can arm another ore.
- Any pickaxe could probably mine an armed ore, because pickaxe levels were only set for unarmed ones. This comes from memory of how Forge worked then, not from its source.
- An armed ore stays armed when the world is saved and loaded.

## Generation

In every Nether chunk, replacing only netherrack. Vein shape is the ordinary Minecraft ore vein.

| Ore | Veins per chunk | Vein size | Height |
|---|---|---|---|
| Coal | 24 | 12 | 0 to 127 |
| Diamond | 3 | 8 | 0 to 31 |
| Gold | 4 | 10 | 0 to 95 |
| Iron | 8 | 14 | 0 to 95 |
| Lapis | 6 | 3 | 0 to 127 |
| Redstone | 8 | 9 | 0 to 95 |
| Copper | 8 | 14 | 0 to 95 |
| Tin | 8 | 14 | 0 to 95 |

Height is where a vein starts, spread evenly. Its blocks can land a few above or below.

Lapis is much rarer than its numbers suggest. A vein this small usually misses every block, so six veins give fewer than three ores.

## Settings

| Setting | Default |
|---|---|
| Explosion power | 2 |
| Explosion chances (the number of tries) | 3 |
| Standard furnace recipes | on |
| Macerator recipes | on |

## What we change

| Then | Now | Why |
|---|---|---|
| One block with 8 variants | 7 blocks | Minecraft no longer has numbered variants |
| Nether Gold Ore | Left out | Minecraft has its own nether gold ore. That one is not dangerous and drops nuggets |
| Copper needs another mod | Copper always works | Minecraft has copper now |
| Tin smelts into the first tin ore registered | Any item in `c:ores/tin`: the shortest name, then the first in the alphabet | The order mods load in can change. This picks `tin_ore`, not `deepslate_tin_ore` |
| Explosion settings in a config file | Game rules `netherores:explosion_power` (1 to 10) and `netherores:arming_tries` (0 to 100, 0 for no explosions) | They are saved with the world and can be changed while playing |
| Blocks broken by the blast drop 30% of the time | 50% at power 2, less at higher power | Today's rule for every explosion |
| An armed ore moved by a piston probably never exploded | Its fuse starts again | It would smoke for ever |
| Hitting a pigman never brought more | On Hard, about 1 in 20 pigmen can call another when hit, also by mining | That is how any hit works today |
| All of the Nether was netherrack | Far fewer ores in basalt deltas, a few less in soul sand valleys | Those have less netherrack to replace |
| Veins had up to 7% more blocks | Today's vein shape, same size numbers | Minecraft's own formula changed slightly |
| Veins could not be changed | Data files | Packs can change or remove them |
| Recipe settings | Recipe data files | Packs can switch them off without our code |
| Textures | Made from today's overworld ores | They look like part of the game. With a resource pack that repaints ores, stone may show. See [SOURCE.md](SOURCE.md) |
| With furnace recipes off, tin still smelted but lost its pickaxe level | Tin works like the others | Two lines were swapped in the original |
| Armed ores could probably be mined with any pickaxe | Same level as unarmed | A slip in the original |
| Own ore dictionary names, such as `oreNetherIron` | None yet | No current mod looks for them. The ores also stay out of the ordinary ore tags |
