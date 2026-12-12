# Grizzleheim development conventions

- Target Minecraft 1.20.1, Forge 47, Java 17, and GeckoLib 4. Keep exact build versions in `gradle.properties` and update the Compose Minecraft and Forge pins together with their Gradle counterparts.
- Put shared lifecycle, registry, and gameplay code under `io.github.cwagne17.grizzleheim`. Keep dedicated-server concerns in `server` and future rendering, models, and screens in `client`. Register client-only events with `Dist.CLIENT` and keep client classes out of common class-loading paths.
- Put runtime assets in `src/main/resources/assets/grizzleheim` and runtime data in `src/main/resources/data/grizzleheim`. Use lowercase snake_case resource identifiers. Put GameTests and fixtures in `src/gameTest`. Keep transient output in `build/` or `run/`.
- Keep editable `.bbmodel` files and original texture sources in `art/blockbench/`. Review model, animation, and texture exports alongside the source asset. Use original content and document third-party provenance where applicable.
- Use Make for repeatable checks. Run `make validate` after changes, `make test` for runtime behavior, and `make qa` for packaged server or asset integration changes. Record skipped or failed checks and their cause.
- Keep credentials, acceptance files, worlds, IDE settings, logs, and build output out of Git. Keep RCON inside Docker. Ask before accepting legal terms or making destructive changes.
- Keep the Phase 1 scope focused on development infrastructure. Build dimensions, creatures, or progression in their own milestones.
