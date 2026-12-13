# Architecture

The Forge entry point wires deferred registries and common server events. Renderers and automated camera tours are isolated in client. See [species](species.md) for the catalog and optional pack, [Highlands](highlands.md) for chunk ownership and [development](development.md) for packaging.

The registered highlands dimension uses bounded world-space samples. Generate terrain before vegetation, clip structure writes to the owning chunk and create permanent residents only during initial population. Keep player eligibility on the server. FTB owns its team journal and reward history. Never grant personal access from a teammate's journal alone.

## Chronicles of Grizzleheim

Append chapters in progression order. The ordinal identifies the seal position, champion role and preceding report, so reordering needs a save migration. Each Chapter has a world origin, bounds, foliage density, visual materials, cast and clue. Check for overlap including the 640-block lookup margin. Regions.at resolves the envelope. Highlands.province samples height, river, ravine and trail in local coordinates. LairWorks clips every placement to the writing chunk. Use NordicWorks for smaller timber buildings. Extend the route tests whenever changing grades, wall cutouts or arena entrances.

| Seal | Center X, Z | Lair | Champion |
|---|---|---|---|
| NW | -4096, 0 | Bloodtusk Encampment | Skarn |
| N | 0, -4096 | Stonefang Stronghold | Korr |
| NE | 0, 4096 | Fanghold Citadel | Veyr |
| SW | -4096, 4096 | Forgotten Sanctuary | Orun |
| S | -4096, -4096 | Obsidian Spire | Vaela |
| SE | 4096, -4096 | Frozen Throne | Hrim |

Campaign uses server events for arrival, investigation, speaking, combat, discovery and reporting. Register hidden witness advancements under data/grizzleheim/advancements/northguard/<region>. Mirror the IDs in pack/quests/chapters using unique hexadecimal quest, task and reward IDs. Connect the first arrival to the previous report. Check with make assets. The optional FTB team journal can advance ahead of individual players. Personal advancements alone control gates, encounter eligibility and reports. Every member must do the investigation, speak to the guide, defeat a sentry, discover the lair and report individually. In Nidavellir touch the copper shrine in the west gallery. Return via the lodestone at the landing.

Folk roles override allegiance and synchronize boss size. Use negative two for residents and negative one for sentries. Positive roles select Champion. The renderer exposes hand attachments, hiding the baked weapon when a main-hand item is present. Other garments remain authored geometry. Council validates range and visibility on the server. Add dialogue options in Council.open and corresponding transactions in clickMenuButton, with progression in Stories or Campaign.

Population keys each dimension's posts by packed position and reserves the slot until death. One second polls only consider ticking chunks near players. Enemies require eight blocks of separation. Delay values in Campaign.populate are ticks. Champions reset after six seconds without eligible participants or on leaving the arena. The server credits living contributors within 28 blocks. Victory records a personal advancement and a persisted seal payment flag, then awards currency, two marks and rolls for enchanted vanilla gear and a trophy. Add rewards in Rewards, models and translations in assets, and gift loot tables under loot_tables/champions. Carry four marks to Fen for a guaranteed exchange.
