# 2. Danger

Mining an ore can anger pigmen and set off explosions.

- Pigman anger, arming, the fuse sound, smoke, the explosion and its fire, as in the spec.
- Settings for power and tries. Proposed: two game rules, so there is no config file to build.

**Server tests:**
- Pigmen: angry inside the range, calm outside it, calm in creative mode or with the wrong tool. Only those in range are knocked back.
- Arming: corners only, one at most, and the 65% and 11% chances over many tries with a fixed seed.
- Arming an ore is not mistaken for removing it.
- The explosion comes at 75 ticks, not before. Mining an armed ore stops it, and needs the same pickaxe. A blast can arm another ore.

**Client tests:** an armed ore smoking; the crater and fire afterwards.

**Playtest:** the sound, and whether there is time to run.

**To settle:** blocks broken by the blast dropped 30% of the time. Today's rule depends on the power, which gives 50% at power 2. Slice 1 uses today's rule for the ores. Proposed: keep it.
