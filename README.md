# Grizzleheim

Grizzleheim is a standalone, Nordic-inspired Minecraft adventure mod. The [Bear Guard and creative QA world](docs/character-pipeline.md) demonstrate the playable character pipeline.

## Setup

1. Install a Java 17 JDK, Docker Desktop or Docker Engine with Compose v2.24+, GNU Make, and OpenSSL. Start Docker. On macOS, select Java 17 with `export JAVA_HOME="$(/usr/libexec/java_home -v 17)"`.
2. From the repository root, run `make validate`. The first build downloads Forge, Minecraft development dependencies, and assets as required. The checked-in Gradle Wrapper supplies Gradle.
3. Review the [Minecraft EULA](https://www.minecraft.net/en-us/eula). If you accept, copy `.env.example` to `.env` and set `GRIZZLEHEIM_ACCEPT_EULA=true`. An explicit environment variable of the same name also works. When invoking `./gradlew runGameTestServer` directly, export the variable first.
4. Run `make qa` for GameTests and the dedicated-server RCON smoke check. Use `make stop` when finished.

| Command | What it does |
| --- | --- |
| `make build` | Builds the reobfuscated distribution JAR in `build/libs/`. |
| `make qa-client` | Opens the local creative test world. Use `/grizzleheim qa combat` to fight the Bear Guard. |
| `make test` | Runs the Forge GameTest server and exits with the test result. |
| `make validate` | Validates Compose, builds the mod, and compiles the GameTests. |
| `make server` | Builds and stages both mod JARs, creates a local RCON secret on first use, and starts or recreates the server. Waits for its health check. |
| `make stop` | Stops the server and preserves its world volume. |
| `make logs` | Follows the dedicated server logs. |
| `make smoke` | Checks status and a real Bear Guard spawn via internal RCON. |
| `make qa` | Runs validation, GameTests, server startup, and RCON smoke in order. Leaves the server running. |
| `make client` | Launches the Forge development client with GeckoLib. |

The game port defaults to `127.0.0.1:25565`. Change `GRIZZLEHEIM_GAME_PORT` in `.env` if the host port is busy. RCON has no host port mapping. For an interactive local console, run `docker compose exec minecraft rcon-cli`. For a first start on a slow connection, increase `SERVER_WAIT_SECONDS` and inspect `make logs` for progress.

For a standalone client installation, use Minecraft 1.20.1 with Forge 47.4.28 and place both the Grizzleheim distribution JAR and [GeckoLib 4.8.6 for Forge](https://modrinth.com/mod/geckolib/version/l8N3pwg6) in the instance's `mods/` directory.

## GitHub Actions

The workflow validates and builds on push and pull request. After the repository owner accepts the Minecraft EULA for CI, they can set the repository Actions variable `GRIZZLEHEIM_ACCEPT_EULA` to `true` in **Settings → Secrets and variables → Actions → Variables**. The workflow then runs the compiled GameTests and fails on test failures. Until that opt-in is configured, the workflow reports the skipped runtime tests. Local acceptance and credentials stay in ignored files.

See the [development architecture](docs/development.md), [Blockbench workflow](docs/blockbench.md), and [project conventions](AGENTS.md).

## Experimental realm

Launch `make realm-client` for the separate [highlands exploration save and viewpoint commands](docs/highlands.md).

## RPG development

Use `make rpg-client` for the optional [character showcase and Northguard campaign](docs/species.md). The standalone profile remains independent of FTB Quests.

See [architecture](docs/architecture.md), [roadmap](docs/roadmap.md), [validation boundaries](docs/known-limitations.md) and [changelog](CHANGELOG.md).
