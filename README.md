# NeedMoreFPS

Fabric client mod (Minecraft 26.3) for private use.

Shows a **realistic** FPS number instead of a constant fake one: you set
5 condition values and the displayed FPS moves between them based on
what is actually happening in game.

| Condition | Default | When |
|---|---|---|
| Peak FPS | 1000 | Looking at sky/wall, nothing around |
| No NPCs | 850 | Normal terrain, no entities near |
| Low Crowd | 650 | A few NPCs/entities near |
| High Crowd | 420 | Many NPCs/entities near (lobby) |
| Heavy Load | 300 | Chunk loading, fast flight, particles, many block entities |

The model samples real game state: nearby entities (players weighted
most, scaled by distance and whether they are in front of your camera -
turning away from a crowd raises FPS), player speed, chunk-loading
churn, block entities, particles, render distance, and your real FPS
(if the real FPS tanks, the displayed one drops too). It eases smoothly
between conditions (drops faster than it recovers), has load-based
noise, and occasional short stutter dips under load.

Also keeps SpecSpoof's custom F3 hardware strings (CPU/GPU name,
vendor, driver, backend). Configure everything in Mod Menu >
NeedMoreFPS, or edit `config/NeedMoreFPS.json`.

**Honest note:** this only changes the displayed number. It does not
increase your real FPS.

## Credits / License

Based on [SpecSpoof](https://github.com/Aeroshide/SpecSpoof) by
Aeroshide, Apache-2.0. See LICENSE and NOTICE. Requires Fabric Loader
and rose_bush; Mod Menu recommended for the config screen.
