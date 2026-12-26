# tekkit-rework

Bringing the Tekkit Classic mods to modern Minecraft (26.4.1, Fabric, Java 25), on top of **Trunnion**, a general library for tech mods.

An unofficial fan project, not affiliated with Technic, Mojang or the original mod authors. Early days: so far there are the ores of [NetherOres](mods/netherores/SPEC.md), which generate in the Nether and explode, and a test block that proves the build and test setup.

- [docs/PLAN.md](docs/PLAN.md): the mods, the order and the phases
- [docs/WORKFLOW.md](docs/WORKFLOW.md): how a mod gets ported, and the rules for changes
- [docs/TECH-CORE.md](docs/TECH-CORE.md): the design of Trunnion
- [docs/PAPER-TESTS.md](docs/PAPER-TESTS.md): how that design was tested before writing code

```
tools/setup-ubuntu.sh   install what is needed (Ubuntu 24.04, as root)
tools/doctor            check that this machine can build and run the game
tools/verify server     build and run the server tests
tools/verify client     run the real client without a screen and take screenshots
```

Code here is MIT licensed unless a mod's own folder has a different `LICENSE`.
