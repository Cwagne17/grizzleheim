# Grizzleheim development conventions

- Target Minecraft 1.20.1, Forge 47, Java 17, and GeckoLib 4. Keep exact build versions in `gradle.properties` and update the Compose Minecraft and Forge pins together with their Gradle counterparts.
- Put shared lifecycle, registry, and gameplay code under `io.github.cwagne17.grizzleheim`. Keep dedicated-server concerns in `server` and future rendering, models, and screens in `client`. Register client-only events with `Dist.CLIENT` and keep client classes out of common class-loading paths.
- Put runtime assets in `src/main/resources/assets/grizzleheim` and runtime data in `src/main/resources/data/grizzleheim`. Use lowercase snake_case resource identifiers. Put GameTests and fixtures in `src/gameTest`. Keep transient output in `build/` or `run/`.
- Keep editable `.bbmodel` files and original texture sources in `art/blockbench/`. Review model, animation, and texture exports alongside the source asset. Use original content and document third-party provenance where applicable.
- Use Make for repeatable checks. Run `make validate` after changes, `make test` for runtime behavior, and `make qa` for packaged server or asset integration changes. Record skipped or failed checks and their cause.
- Keep credentials, acceptance files, worlds, IDE settings, logs, and build output out of Git. Keep RCON inside Docker. Ask before accepting legal terms or making destructive changes.
- Keep the Phase 1 scope focused on development infrastructure. Build dimensions, creatures, or progression in their own milestones.

- Inspect the local art references for visual direction. Keep proprietary reference images ignored and create original distributed assets.
- Run `make assets` after editing character assets. Open saved models in a fresh Blockbench project for round-trip checks. Review viewport screenshots and animation playback, then obtain visual approval before creating variants.
- Keep combat thresholds, impact ticks, cooldowns, and damage in `BearAttack`. Use `make qa` for server and Docker verification and `make qa-client` for in-game visual and combat review. Keep the generated QA save under `run/`.
- Keep terrain sampling deterministic across chunk boundaries. Use a fresh preview save suffix for terrain changes. Verify arrival with GameTests and inspect ground and aerial views with `make realm-client REALM_MODE=capture`. See docs/highlands.md.
- Keep Northguard unique. Scope new destinations to disjoint Regions envelopes and guard placement to the owning chunk during initial generation. See docs/highlands.md for travel and capture checks.

- Keep new species in the Kind catalog and family generator. Preserve BearAttack for the original guard. Check editor and runtime rotations and review rigs in fresh Blockbench tabs. See docs/species.md.
- Keep FTB dependencies optional and checksum-pinned. Use stable quest IDs and server-awarded criteria. Keep automated campaign checks in separate review saves.

## Mainline workflow

Work on main tracking origin/main. Fetch and check ancestry first. Preserve unrelated edits and never force-push. Reserve temporary branches for isolated high-risk experiments. Check staged paths and diffs, run relevant Make checks, update CHANGELOG.md under Unreleased and push coherent Conventional Commits throughout development. Monitor Actions for the pushed SHA and investigate failures. Use annotated milestone tags after validation. Only record personal approval when the owner grants it. Verify merged ancestry on origin/main before pruning obsolete branches.

Maintain docs/architecture.md, docs/roadmap.md and docs/known-limitations.md. Keep reference images, review outputs and private audio packs local. Distinguish staged checks, survival playthroughs and simultaneous multiplayer evidence.
