# 4. Tin

Tin generates and smelts only when another mod supplies tin ore.

- Look for any item in `c:ores/tin`. If there is one, add tin to the Nether and smelt it into that ore.
- If several mods supply tin, always choose the same one.

Item tags are ready before a world is, so they can decide what generates. They are not ready while recipes load, so the recipe looks up its result when it is used. After `/reload`, smelting follows the tag at once and generation follows at the next start.

**Server tests:** a test-only data pack calls iron ore tin ore. Tin generates in the amounts of the spec and smelts. One ore is chosen from several, never our own.

**Client tests:** without that pack, no tin generates and it does not smelt.

It was also tried once with Tech Reborn 6.3.0 in place of the test pack: tin generated and smelted into its tin ore.

**Not tested:** `/reload`, a separate client on a dedicated server, and recipe viewers.

**Known limit:** if `c:ores/tin` exists only as a Fabric tag alias, tin generates but does not smelt. The alias is applied after recipes load.
