GRADLE ?= ./gradlew
SERVER_WAIT_SECONDS ?= 600

# An explicit environment setting takes precedence over the local Compose file.
export GRIZZLEHEIM_ACCEPT_EULA ?= $(shell if test -f .env && grep -Fxq 'GRIZZLEHEIM_ACCEPT_EULA=true' .env; then echo true; else echo false; fi)

.PHONY: build test validate assets server stop logs smoke qa client qa-client require-eula

build:
	$(GRADLE) build

test: require-eula
	$(GRADLE) runGameTestServer

validate:
	docker compose config --quiet
	$(MAKE) assets
	$(GRADLE) build gameTestClasses

assets:
	python3 scripts/validate-character.py
	python3 -B scripts/check-species.py

server: require-eula
	$(GRADLE) build stageIntegrationMods
	./scripts/init-rcon-secret.sh
	docker compose up -d --force-recreate --wait --wait-timeout $(SERVER_WAIT_SECONDS)

stop:
	docker compose stop

logs:
	docker compose logs --follow --tail=100 minecraft

smoke:
	./scripts/smoke.sh

qa: require-eula
	$(MAKE) validate
	$(MAKE) test
	$(MAKE) server
	$(MAKE) smoke

client: require-eula
	$(GRADLE) runClient

qa-client: require-eula
	$(GRADLE) runClient -PgrizzleheimQa=true

require-eula:
	@if [ "$$GRIZZLEHEIM_ACCEPT_EULA" != true ]; then \
		echo 'Read and accept the Minecraft EULA before launching Minecraft. See README.md.' >&2; \
		exit 1; \
	fi

.PHONY: realm-client
realm-client: require-eula
	$(GRADLE) runClient -Prealm=$(or $(REALM_MODE),explore) -PpreviewSeed=$(or $(SEED),42)

.PHONY: rpg-client rpg-server rpg-pack
rpg-pack:
	python3 scripts/pack.py
	mkdir -p run/rpg/config/ftbquests
	test -e run/rpg/options.txt || printf "onboardAccessibility:false\nrenderDistance:8\nsimulationDistance:6\nguiScale:2\n" > run/rpg/options.txt
	cp -R pack/quests run/rpg/config/ftbquests/

rpg-client: require-eula rpg-pack
	$(GRADLE) runClient -Prpg -Prealm=$(or $(REALM_MODE),showcase) -PpreviewSeed=$(or $(SEED),42)

rpg-server: require-eula rpg-pack
	$(GRADLE) build stageIntegrationMods
	./scripts/init-rcon-secret.sh
	mkdir -p build/rpg-server/mods
	cp build/integration/mods/*.jar build/rpg-server/mods/
	python3 scripts/pack.py server
	GRIZZLEHEIM_GAME_PORT=25566 docker compose -p grizzleheim-rpg -f compose.yaml -f pack/compose.yaml up -d --force-recreate --wait --wait-timeout $(SERVER_WAIT_SECONDS)
