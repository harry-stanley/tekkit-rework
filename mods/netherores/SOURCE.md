# NetherOres: where it came from

**Decision: port.** Checked 2026-12-26.

| | |
|---|---|
| Source | https://github.com/balr0g/NetherOres, commit `22c5e6f` (2012-03-20) |
| Version | 1.2.0 for Minecraft 1.2.3 |
| Authors | armed_troop, TehKrush and the Technic team, according to its README. The code is in a `powercrystals` package |
| Licence | MIT. The README says "NetherOres is licensed under the MIT license". There is no licence file or copyright line, so the one in [LICENSE](LICENSE) is ours, built from the README |

## What may be used

- **Code: yes**, under MIT.
- **Textures: no.** They are not the authors' to license. The background is Mojang's 1.2.5 netherrack, pixel for pixel, and most of the ore shapes follow Mojang's ore textures. We use none of them, and no copies of Mojang's either. The game builds our textures from its own when it starts: it takes today's ore textures, makes the stone see-through, and lays them over its own netherrack. This mod holds only the lists of colours to change, in `textures/palettes`. Tin has no texture in Minecraft, so it is the gold ore in silver.

## Existing modern versions

Several current mods add ores to the Nether, for example Skniro's Nether and End Ores (MIT, Fabric). None of the descriptions we read mention exploding ores or angry pigmen, which are the point of this mod. So we port it.

## Not known

Which NetherOres version Tekkit Classic 3.1.2 shipped. The pack runs on Minecraft 1.2.5 and this source is for 1.2.3. The Technic and Tekkit wiki pages could not be reached. If a later version turns out to differ, the spec changes first.
