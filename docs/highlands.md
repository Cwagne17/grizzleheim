# Grizzleheim and Northguard

Use Java 17, the local EULA setup described in README and `make realm-client`. This opens a creative save in `run/client/saves/` named after the generation revision and seed. The default seed is 42. Use `make realm-client SEED=87` for another save. Double-tap Space to fly. Close the current preview before launching another. `make qa-client` still owns the separate combat world.

The registered dimension remains `grizzleheim:highlands`. Old chunks are never migrated. New chunks in older worlds will have severe seams or void where repeating islands used to be. Keep old previews on their original revision. Increment RealmPreview.SAVE for changes to generation.

## Exploring

The integrated preview registers operator commands only for its own named save. Use `/highlands northguard` to enter or return. Append any of these names to `/highlands`.

| Views | Subject |
| --- | --- |
| northguard, aerial, trail | Gate, town overview and main street |
| great_hall, interior, plaza | Royal lodge, feasting benches and fire monument |
| market, homes, guards, waterfront | West stalls and homes, east training yard and southern piers |
| gateway, regions | Active arch and aerial test island |
| meadow, river, falls, pines, trails, ridge, islands | Outskirts, channel, east spillway, canopy, east road, mountains and rim |

Use `/highlands visit cabin`, `find tower`, `air bridge` or `inside hall`. Each verb accepts cabin, tower, bridge, ruin or hall. These target wilderness plans, including the longhouse west of town. They don't restore modified blocks.

Run `make realm-client REALM_MODE=capture` for the town and landscape tour or `REALM_MODE=structures` for wilderness checks. Keep the window focused until it starts. Inspect ignored `run/client/screenshots/highlands-*.png` for missing chunks and obstructed views. Capture filenames are reused. The tour temporarily hides clouds and the HUD, then restores both settings.

Use `make realm-client REALM_MODE=crossing` for the shorter live gateway check. This mode enables a local `/highlands step` command that places the player on the current trigger. The normal tick handler must perform both trips. Check the client log for outbound (4096,141,5) and return (56,113,-25) arrivals. The tour ends at the main gate.

## Regional model

The Forge generator codec keeps one landscape seed (719) and a common fixed pine_heights biome. A global column sampler keeps base height, fill, foundations and vegetation in agreement. Regions lists stable IDs with bounded envelopes in block coordinates. Northguard at (0,0) has a nominal 610-block radius. Waystone at (4096,0) is a travel test only. Five reservations have no terrain, travel, or chunk tickets. Outside active envelopes sampling exits immediately. Distant chunks generate on demand.

To add a region, assign a unique ID and disjoint envelope with room for satellites, choose elevation and forest density, and add terrain and landmark rules scoped to that ID. Extend ACTIVE and test both routes before exposing a gateway. The current single exit per region can become a list of named arches when adding branches. The biome JSON controls water, foliage, sky and fog for both islands. A regional BiomeSource and separate biome spawn tables are future work. There are no custom shaders.

The server checks players standing on the lodestone under an active arch. Walk to (56,-30) in town, then step back onto the matching island lodestone to return. Gateways.unlocked is the progression hook. Destination chunks are requested synchronously and three stone pads checked for headroom and players. Blocked pads cancel travel. An offset landing and vanilla player portal cooldown prevent loops.

## Terrain and construction

Highlands blends low meadow relief into a northern ridge and irregular rim. Each column has one solid interval, so true caves and stacked overhangs are unsupported. A continuous channel runs between the two lips at water Y 110. Signed distance from a variable-width curve sets graded depth, shoreline material and bank height. Falling water columns occur only at the ends. Pines reconstructs crowns from neighboring grid cells and clips writes to the current chunk. The fat trunk stops below the central leader. Keep crown radius within the search margin.

Northguard defines a single town plan. The southern bridge leads through twin towers to the central plaza. The hall is north, with shops and homes west and training and travel east. Landmarks caches bounded hinterland plans by save seed. The plan uses predetermined graded corridors with a small seed offset on selected sites. Northguard.road measures distance to the road network before terrain fill. Trees respect its clearance. This design avoids pathfinding per chunk. It does not route arbitrary sites or switchback up steep peaks.

To add buildings, reserve a Site with half-width and half-depth, south-facing entrance and floor Y. Allow extra room for gables, steps, gardens and trees. Implement details in NordicWorks using local coordinates and clipped put calls. Check both the approach and all columns in the footprint. Increase chunk selection margins for longer projections. Keep posts clear of doors. Guard markers use the generator's one-time SPAWN stage on their owning chunk. Guards persist, can wander or die, and do not replenish on reload.

Run `make qa` for asset validation, build, GameTests and packaged Docker smoke. The gateway test uses a simulated player with a local movement override. Test simultaneous clients and modified pads separately.
