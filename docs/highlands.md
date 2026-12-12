# Experimental highlands

Run `make realm-client` with the same Java 17 and local EULA setup as the QA client. This opens a separate creative save under `run/client/saves/`. Double-tap Space to fly. The Bear Guard stations remain in `make qa-client`.

Use `/highlands trail` for the central path, `/highlands ridge` for the mountains, `/highlands falls` for the east spillway and `/highlands islands` for an aerial view. The last three enable flight. Commands require operator permission, the preview launcher and the named integrated save. The dimension itself is registered by the mod.

Run `make realm-client REALM_MODE=capture` for a four-stop tour ending back at the trail. Keep the game focused for about a minute. Frames go to `run/client/screenshots/highlands-*.png`. Check for missing chunks or menus before judging the view.

## Generation

The dimension JSON selects an overworld sky and build height, a fixed biome and a registered Forge chunk generator codec. Change `landscape_seed` in `data/grizzleheim/dimension/highlands.json` to vary landforms independently of the save seed. Adjust the sky, water, grass and fog palette in `worldgen/biome/pine_heights.json`.

A custom generator lets the path, mountain ridge, stream, cliff lip and floating underside share one coordinate function. Vanilla noise presets would require coordinating those landmarks across density functions, surface rules and feature placement. This prototype uses one vertical interval per column, so there are no caves or arches.

- `Highlands.sample` defines island spacing, local relief, the river channel and smaller outlying rocks. Each region reuses the main valley layout with different noise. The center is reserved for arrival.
- `HighlandGenerator` fills terrain and implements matching base queries before vegetation. Waterfalls are prefilled falling water. No vanilla structures, carvers or biome decorations are needed for the preview.
- `Pines` derives anchors from a world-space grid. Each chunk reconstructs nearby crowns and clips writes to its own bounds. Tune spacing, density and trunk height here. Keep the neighboring search margin at least as large as the widest crown.
- `RealmPreview` owns the development views. Increment its save suffix when changing generation to keep old chunks intact and avoid seams. Keep preview saves and captures out of Git.

Run `make validate test` for compilation, asset checks, the dimension arrival test and Bear Guard regressions. Visual review still requires the client.

## Nordic landmarks

The exploration client defaults to seed 42. Choose another signed integer with `make realm-client SEED=87` or `make realm-client SEED=-505`. A new seed gets its own save. Close the active preview before launching again. The landscape seed still controls terrain, so comparison runs show how site selection changes against the same hills.

| Command | Result |
| --- | --- |
| `/highlands find cabin` | Print the nearest planned center and floor elevation |
| `/highlands visit tower` | Stand on the southern approach |
| `/highlands air bridge` | Fly above the site |
| `/highlands inside hall` | Inspect the interior |
| `/highlands visit ruin` | Face the monument |

Each action accepts `cabin`, `tower`, `bridge`, `ruin` and `hall`. The inside view for the tower is its observation deck. The bridge and ruin have open centers. Search uses horizontal distance, checks up to four surrounding region rings and does not load every candidate chunk. Commands only locate or teleport. They never build, repair or erase a site.

Run `make realm-client REALM_MODE=structures` to visit all five types and capture ground, aerial and three interior views. Look under `run/client/screenshots/highlands-{visit,air,inside}-*.png`. Each tour reuses its filenames. Check door clearance, ladder access, roof seams, shoreline connections, foundations and surrounding canopy. The camera returns to a cabin. Use a new seed to explore a fresh save without deleting old previews. All saves remain under ignored `run/`.

### Placement rules

`Landmarks` plans in the same 640-block regions as the terrain. A bounded cache stores immutable plans keyed by world seed and region center. The generator samples candidates before growing pines, reserves clearings and builds through the Forge chunk generator's biome decoration stage. `NordicWorks` contains local-coordinate templates and clips every write to the current chunk. Each chunk reconstructs the same site independently, including cross-chunk roofs and bridge approaches. This custom placement approach supports variable spans and direct terrain queries. It uses the Highlands commands instead of vanilla structure registry entries or `/locate structure`.

Each region attempts a river crossing, a lookout, two lodge sizes and a shrine. A great hall is attempted in one region out of four and in the starting region. All attempts can be rejected. The planner checks dry footprints, height variation, arrival space, a 52-block center separation and a reserve around spawn. Bridges check both banks and cross the river away from its eastern waterfall. Adjust candidate counts, scores and size limits in `Landmarks`. Keep footprint margins in sync with eaves and stairs.

Only newly generated chunks receive landmarks. Existing chunks are never retrofitted. A planned site spanning an old chunk boundary can be incomplete. Prefer a fresh save for each generation revision. The GameTests compare independent plans across seeds and inspect real generated blocks, including walkable bridge decks.

GameTest runs use new seed-42 worlds under `build/gametest/<run-id>/`. This prevents stale test chunks from bypassing generation. The ordinary Gradle clean task reclaims those transient runs. The earlier `run/gametest` directory and the QA and terrain client saves are left alone.
