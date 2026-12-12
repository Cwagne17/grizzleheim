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
