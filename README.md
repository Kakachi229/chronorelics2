# Chrono Relics (Forge 1.20.1)

Items: Chrono Core, Pocket Sundial, Rewind Watch. modid `chronorelics`.

## Build the jar
- Locally (Java 17): `./gradlew build` -> `build/libs/chronorelics-1.0.0.jar`
- Without installing anything: push this folder to a GitHub repo. The workflow in `.github/workflows/build.yml`
  builds it; download the jar from the run's "Artifacts" section.

Put the jar in the `mods` folder of a Minecraft **Java Edition** 1.20.1 instance running Forge 47.x.

## Recipes
- Chrono Core: Clock + Echo Shard + 2 Amethyst Shards (shapeless)
- Pocket Sundial: Chrono Core in the centre, Gold Ingots above/below, Lapis Lazuli left/right
- Rewind Watch: Chrono Core in the centre, Ender Pearls above/below, Gold Ingots left/right

## Tuning
- `PocketSundialItem`: RADIUS, FREEZE_TICKS, COOLDOWN_TICKS
- `RewindWatchItem`: ANCHOR_WINDOW_TICKS, COOLDOWN_TICKS
