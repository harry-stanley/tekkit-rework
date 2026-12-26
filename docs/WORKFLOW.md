# Workflow

## Never commit

This repository is public, and Git history keeps mistakes.

- No code, assets or decompiled source from IndustrialCraft 2, Railcraft, RedPower 2 or Equivalent Exchange 2.
- Nothing from any other mod until its licence has been read and recorded in that mod's `SOURCE.md`.
- No original jars.

## Porting a mod

1. **Intake.** Find the source and licence, and check for an existing modern version. Decide: port, reimplement, depend on, or skip.
2. **Spec.** Write `SPEC.md`: every block, item, recipe, energy value, tick rate and screen, as it was in Tekkit Classic. Tests are written from this.
3. **Slices.** Split the spec into playable features with their dependencies, one short file each in `slices/`.
4. **Build**, one branch and one pull request per slice:
   1. Write the tests from the spec.
   2. Implement it.
   3. Server game tests check the logic.
   4. Client game tests place it, open it, click it and take screenshots.
   5. Someone who didn't write it reviews the change against the spec and looks at the screenshots.
5. **Integrate.** `pack/` runs all the mods together.
6. **Playtest** what tests can't judge: feel, sound and look.

**A slice is done when** `tools/verify all` passes, the screenshots have been looked at, and anything left out is written down in the slice.

## Rules

- Minecraft ships unobfuscated, so use Mojang's names. Check the real 26.4.1 class or the Fabric API source before using an API: much changed in 26.3 and 26.4.
- Versions live only in `gradle.properties`. Moving to a new Minecraft version is its own task.
- A feature owns its package, registration class and data files. Don't add to shared lists, and don't commit generated files.
- Mods depend on `core`, never on each other. `core` never depends on a mod. Read [TECH-CORE.md](TECH-CORE.md) before changing it.
- Only one open pull request changes `core` at a time.
- Commit messages are short and plain, with no co-author, session or "generated with" lines. Commits use a GitHub noreply address. CI checks both.
- Nobody merges their own pull request without the maintainer's approval.
