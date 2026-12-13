# Species, showcase and campaign

## Explore

Use Java 17 with the project's existing EULA setup. `make rpg-client` creates the Forge + FTB profile under `run/rpg`. The default seed is 42. A different `SEED` selects another save. The original Bear Guard, Highlands and approved Northguard previews remain separate. Existing chunks are never populated retroactively.

The creative gallery starts at the approved guard. Walk east along the timber deck. All display actors are labelled, persistent, invulnerable and passive. Use the following operator commands only in this integrated preview.

| Command | Result |
|---|---|
| `/cast guard` | Leave combat and return to the safe starting point |
| `/cast view wolf_hunter` | Inspect a display actor. Tab completion lists all IDs |
| `/cast pose raven_sorcerer` | Preview the synchronized action without damage |
| `/cast fight boar_berserker` | Enter the walled survival arena with a fresh opponent. Repeating replaces the previous arena actor |
| `/cast town` | Enter Northguard in creative mode |
| `/highlands northguard` | Return to the main gate |
| `/ftbquests open_book` | Open the journal without carrying a book |

Walk into the Great Hall, speak to Yrsa at the far end, cross the plaza and speak to Fen at the red stall. Right-click with an empty hand. Claim the sword from the journal. Follow the road east to X 210, defeat two marked raiders, and report back to Yrsa. Creative mode lets you observe without drawing hostility. Use `/gamemode survival` for a live fight. A merchant takes one emerald for three loaves or accepts four spruce logs for pier repairs. Visit the east tower for the second optional objective. The Savarstaad road is a story lead only.

## Authoring

- Each Kind row is one registered entity type. It supplies faction, combat style, attributes and uniform scale. Use `/summon grizzleheim:wolf_hunter` in an operator world. No spawn eggs are needed. ModEntities and the client renderer iterate the same catalog. Minecraft saves the type, custom name and tags. Folk persists a home restriction separately.
- Town and pack are allied. Raiders, outcasts and brood target players. Wild treants retaliate. PEACE has no attack goal. The chieftain and polar warrior defend the town. Existing Bear Guards retain their original enemy targeting. Hostile populations are limited to the named east road encounter and explicit spawns.
- To add a named resident, add a Resident row in Northguard with an existing Kind, name, title and checked ground coordinate. Verify the floor at Y 112, opening height and routes. Generate a new preview suffix. Use a separate tag and a Stories branch for a new narrative role. Localize the response in en_us.json. NPC options use the held item. Dialogue is vanilla chat, not a separate quest tracker.
- For a new variant add a Kind, palette in scripts/species.py, localized entity name and loot table. Use Kind.geometry for a shared mesh, as with the spiders. The generator shares limb construction, equipment and motion recipes, baking per-role exports so each editable project stands alone. Use a distinct style for a new attack schedule. Keep impact ticks aligned with the generator's impact function. Folk locks the victim, checks line of sight and range again at impact, then applies melee or releases an arrow or Wisp. Only the server applies damage.
- A new species needs an original silhouette, attachment pivots and motion tracks for its own hierarchy. The bear proportions and right-hand attachment follow the [guard conventions](character-pipeline.md). The editor and exported rotation conventions invert X and Y. Check the bow, staff, hand and equipment together. For a future boss first reuse a rig with a new palette, scale, health, style and loot, then add any encounter-specific phase logic alongside its region.
- `python3 scripts/species.py` rewrites all generated family projects and exports. Keep manual changes in the generator or preserve them before regeneration. The embedded PNG in each .bbmodel is the editable texture source. No reference imagery is embedded. `make assets` validates sources, exports, loot and campaign links. Keep the approved guard separate.
- With [Blockbench MCP](blockbench.md) on loopback, run `python3 scripts/blockbench-review.py wolf_hunter` or omit the ID for all families. Use trusted local models only. This opens new desktop tabs and uses the project codec and GeckoLib validator. It writes five PNGs per actor to ignored build/review. Close scratch tabs after review.
- Run `make rpg-client REALM_MODE=review SEED=43` with an unused seed. Wait for the tour to return to the guard. The isolated review save stages NPC interactions, player-attributed lethal damage, a delivery and a lookout visit. It checks FTB team completion and attempts the final reward twice. See the Campaign lines in run/rpg/logs/latest.log. This is a test harness, not a survival playthrough. Run `python3 -B scripts/gallery.py` to combine these images with the Blockbench captures in build/field-guide.html. Serve or move the gallery together with its relative image directories.

## Pack deployment and campaign content

The base JAR has no FTB dependency. `make qa` tests the standalone profile. `make rpg-server` starts the optional Compose project grizzleheim-rpg on localhost port 25566 with a separate data volume. Stop it with `docker compose -p grizzleheim-rpg -f compose.yaml -f pack/compose.yaml stop`. The gallery and test commands are integrated-only. For dedicated development, operators can use `/execute in grizzleheim:highlands run tp @s 0 113 72 180 0` in a fresh world.

pack/lock.txt contains publisher URLs and SHA-256 pins for FTB Quests Forge 2001.4.22, Library 2001.2.13, Teams 2001.3.2 and Architectury Forge 9.2.14. Item Filters is optional for this version. The local build repository provides ForgeGradle remapping only for -Prpg. The Docker profile stages the unmodified artifacts. Keep jars out of Git. See the [Forge release listing](https://www.curseforge.com/minecraft/mc-mods/ftb-quests-forge) and [FTB source](https://github.com/FTBTeam/FTB-Quests).

Keep chapter SNBT in pack/quests/chapters. The profile copies pack/quests to config/ftbquests/quests. Edit the tracked copy, not the launch output. Assign unique stable 16-digit hexadecimal IDs for each chapter, quest, task and reward. Each dependency references a quest ID. Preserve IDs across revisions so existing teams keep progress. An advancement task observes a hidden server-awarded criterion under data/grizzleheim/advancements/northguard. Stories translates verified interactions, discovery and attributed kills into those criteria. Use the same pattern for named boss and dungeon events. Prefer built-in FTB item or kill tasks for generic objectives. Use a server event for deliveries that consume goods. FTB owns team prerequisites, rewards and claim history. CampaignCheck is isolated verification code, not a production API dependency.

## Boundaries and regional direction

Dialogue flags belong to the individual player while FTB tasks belong to the team. Multiple teams can exhaust the four finite road raiders. There is no reset or respawn service yet. Residents can be killed. The family system uses a Java catalog and generated art, not live equipment swapping or a data pack AI editor. There is no general spell, boss or reputation system.

| Proposed region | Direction |
|---|---|
| Northguard | Friendly bear hub, provisioning and introductory routes |
| Savarstaad Pass | Forest camps, boars, spiders, treants and first Grendel encounters |
| Vigrid Roughland | Fortified hostile settlements and rival factions |
| Mirkholm Keep | Wolf strongholds and political conflict |
| Nidavellir | Ancient underground halls and dungeon encounters using living factions |
| Ravenscar | Raven scholars and advanced mountain magic |
| Wintertusk | Polar communities and late winter encounters |

Only Northguard and the previous Waystone test island are active. Nidavellir is a proposal without coordinates. Choose disjoint envelopes before registering a new region.
