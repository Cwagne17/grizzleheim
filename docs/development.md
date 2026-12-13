# Development architecture

| Component | Version or location |
| --- | --- |
| Minecraft and official mappings | 1.20.1 |
| Forge and ForgeGradle | 47.4.28 and 6.0.54 |
| Java toolchain | 17 |
| Gradle Wrapper | 8.8 with a distribution checksum |
| GeckoLib runtime | 4.8.6 for Minecraft 1.20.1 and Forge |
| Dedicated testing server | Multi-architecture Java 17 image pinned by manifest digest |
| Shared mod entry point | `src/main/java/io/github/cwagne17/grizzleheim/Grizzleheim.java` |
| Test code and fixtures | `src/gameTest/` |
| Editable art | `art/blockbench/` |

The Gradle configuration follows the Forge MDK's official mappings and jar reobfuscation workflow. Its primary GeckoLib dependency is deobfuscated for development. The integration staging task copies the reobfuscated Grizzleheim JAR and the upstream production GeckoLib JAR into `build/integration/mods/`. Compose synchronizes those two files into the server's mod directory at startup. Keeping the staged filenames stable lets rebuilds replace the earlier versions. Keep manually installed mods in a separate Minecraft instance. [Forge 1.20.1 MDK](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html) · [GeckoLib 4 Gradle setup](https://github.com/bernie-g/geckolib/wiki/Installation-%28Geckolib4%29) · [Docker mod mounts](https://docker-minecraft-server.readthedocs.io/en/latest/mods-and-plugins/)

ForgeGradle resolves GeckoLib's remapped artifact from a generated repository, so the GeckoLib Maven repository uses a nonexclusive content filter. For development launches, Mixin reads ForgeGradle's generated SRG-to-development mapping to resolve GeckoLib's published injection targets. Without it, the client can fail in `TextureManagerMixin` even when the dedicated server starts. [Mixin properties](https://github.com/SpongePowered/Mixin/wiki/Mixin-Java-System-Properties) · [GeckoLib issue #887](https://github.com/bernie-g/geckolib/issues/887)

The GameTest invokes the actual server command dispatcher and asserts that `grizzleheim status` succeeds with GeckoLib loaded. Its fixture is a one-block empty structure, shipped only in the GameTest run. The separate RCON smoke confirms the dedicated server loaded the distribution JARs and can execute the same command through the container's console. [Forge GameTest documentation](https://docs.minecraftforge.net/en/1.20.x/misc/gametest/)

The container keeps world state, properties, and logs in its named `server-data` volume. The local RCON password file is generated once with restricted permissions and mounted as a Compose secret. RCON travels within the container through `docker compose exec`. The development client and GameTest server use separate ignored directories under `run/`. [Docker RCON configuration](https://docker-minecraft-server.readthedocs.io/en/latest/configuration/server-properties/)

## Troubleshooting

- If Java is missing or Gradle picks the wrong runtime, verify `java -version` and `./gradlew --version` after setting `JAVA_HOME` to a Java 17 JDK.
- If Docker Compose validates but the server cannot start, check `docker info` for daemon access. In a sandboxed coding session, Docker socket access may require escalation.
- If the initial server readiness check times out while Forge is downloading or installing, check `make logs` and retry with a longer `SERVER_WAIT_SECONDS`.
- If Forge skips startup because of the EULA, verify the opt-in in `.env` or the exported environment. For CI, check the repository Actions variable.

Develop on main. See [workflow](../AGENTS.md) for checkpoint rules. Keep local audio packs in ignored run profiles.

## Campaign review

Use an unused SEED for every changed map. Run `make rpg-client SEED=540`, then `/cast town`. Speak to Yrsa, cross the plaza, visit Fen, defeat two road raiders and return. Follow the seal directions in the Great Hall. Use `/highlands gateway` for a development shortcut to the plaza. The center arch still visits Waystone. Operators can inspect their own `/saga status` or restart the six regions with `/saga reset confirm`. This preserves first-clear payments, East Watch and the team journal. Use a fresh save for full journal tests.

Run `make rpg-client REALM_MODE=review SEED=541` for staged evidence. Wait for the final return to the Bear Guard, then run `python3 scripts/gallery.py` and open build/field-guide.html. Preserve the previous screenshots under build/previous/screenshots before replacing them for comparisons. Keep run/rpg/screenshots and build/review available. Use `make realm-client REALM_MODE=trail SEED=542` for an experimental standalone survival input rehearsal with starter iron gear. This takes control of movement and stops on death or a waypoint timeout. It does not grant campaign progress. Use dedicated disposable seeds.

## Private soundtrack

Run `python3 scripts/music.py` and put authorized Ogg Vorbis files under run/rpg/resourcepacks/GrizzleheimLocal/assets/grizzleheim/sounds/music/. Convert locally with `ffmpeg -i input.wav -c:a libvorbis -q:a 5 northguard.ogg`. Use northguard, savarstaad_pass, vigrid_roughland, mirkholm_keep, nidavellir, ravenscar, wintertusk, lair, combat or boss as the stem. Add numbered alternatives such as boss_2.ogg. Rerun the script and enable GrizzleheimLocal in Resource Packs. The pack replaces only populated grizzleheim:music.<stem> events. Default aliases use vanilla music. Score runs only on the client and fades tracks on the music channel. Victory uses a vanilla challenge cue.
