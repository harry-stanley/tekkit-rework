# 4. Tin

Tin generates and smelts only when another mod supplies tin ore.

- Look for any item in `c:ores/tin`. If there is one, add tin to the Nether and smelt it into that ore.
- If several mods supply tin, always choose the same one.

**Server tests:** without tin, none generates and it does not smelt. With a test-only tin ore, both work.

**To settle:** how to decide this from data files. The tag may load too late to control generation.
