# 2. Danger

Mining an ore can anger pigmen and set off explosions.

- Pigman anger, arming, the fuse sound, smoke, the explosion and its fire, as in the spec.
- Settings for power and tries, as two game rules.

**Server tests:**
- Pigmen: angry inside the range, calm outside it, calm in creative mode or with the wrong tool. Only those in range are knocked back.
- Arming: corners only, one at most, and the 65% and 11% chances over 3,000 tries.
- Arming an ore is not mistaken for removing it.
- The explosion comes at 75 ticks, not before. Mining an armed ore stops it, and needs the same pickaxe. A blast can arm another ore.

**Client tests:** an angry pigman; an armed ore smoking; the explosion, crater and fire. The world is saved and loaded with the fuse burning.

**Playtest:** the sound, and whether there is time to run.

**Not tested:** the fuse sound, because the test machine has no sound.
