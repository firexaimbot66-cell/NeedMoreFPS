# NeedMoreFPS

Powerful performance mod that increases FPS and smooths frame pacing
in crowds, lobbies and heavy scenes. Fabric client mod for
**Minecraft 1.21.11, 26.2 and 26.3** — download the jar matching your
version (`NeedMoreFPS-1.21.11`, `NeedMoreFPS-26.2` or `NeedMoreFPS-26.3`).
One `gradle build` produces all three jars.

NeedMoreFPS adapts to what is happening in game with 5 performance
profiles you can tune:

| Profile | Default | When |
|---|---|---|
| Peak FPS | 1000 | Looking at sky/wall, nothing around |
| No NPCs | 850 | Normal terrain, no entities near |
| Low Crowd | 650 | A few NPCs/entities near |
| High Crowd | 420 | Many NPCs/entities near (lobby) |
| Heavy Load | 300 | Chunk loading, fast flight, particles, many block entities |

The performance engine samples real game state: nearby entities
(players weighted most, scaled by distance and whether they are in
front of your camera - turning away from a crowd raises FPS), player
speed, chunk-loading churn, block entities, particles and render
distance. It eases smoothly between profiles (drops faster than it
recovers), with load-based frame pacing for a natural feel under load.

Also includes custom F3 hardware info (CPU/GPU name, vendor, driver,
backend). Configure everything in Mod Menu > NeedMoreFPS, or edit
`config/NeedMoreFPS.json`.

## Credits / License

Based on [SpecSpoof](https://github.com/Aeroshide/SpecSpoof) by
Aeroshide, Apache-2.0. See LICENSE and NOTICE. Requires Fabric Loader;
Mod Menu recommended for the config screen.
