# Character pipeline experiment

The Bear Guard uses the approved Blockbench model in Minecraft. Its editable Blockbench project and a viewport capture are in `art/blockbench/bear_guard/`. The geometry, animation and texture exports are in the matching `assets/grizzleheim` directories. The source embeds the original generated texture.

Blockbench 5.2.4, GeckoLib Models and Animations 4.2.5 and Blockbench MCP 1.10.1 were used. With no project open, 18 tools were offered. Creating a GeckoLib project enabled 73 tools, including cube and group editing, UV assignment, animation creation, screenshot capture and GeckoLib exports. The server's tool list is context-sensitive.

A scratch project demonstrated group and cube creation, texture creation, UV assignment, animation and geometry/animation compilation. The initial 32×32 texture produced a validator warning because the project UV resolution was 16×16. Set both project resolution dimensions to the texture dimensions before creating assets. In the Bear Guard project, the GeckoLib validator reported zero errors and warnings. Exported project data reopened in a fresh GeckoLib project with eight bones, three animations and a 128×128 texture. Calling the project codec's parse operation on an already populated project appended content and produced duplicate bones. Open a fresh project for this check.

The experiment used MCP for editable geometry, animation, validation, exports and screenshots. A small program generated an original pixel texture and made repeatable MCP calls. Per-face UV regions were assigned by material. MCP reports the compile output and the agent writes it to the repository, avoiding Blockbench file permission prompts. This hybrid process needs a checked-in generator before it can be reproduced from a character description. The current texture uses shared material regions, so it has limited painted detail and pixel density varies across faces.

Run `make assets` to check texture dimensions, UV bounds, bone names and hierarchy, animation bone references, missing files, and selected source/export consistency. Run `make validate` for the asset check and Phase 1 build. These checks cannot establish visual quality, render correctness, or animation timing. Review the editable model from multiple angles in Blockbench, preview each animation, and inspect an in-game renderer when one exists. Keep gameplay server checks separate from visual checks.

The client registers a GeckoLib renderer and plays the same approved clips used for visual review. Headless tooling and AI image generation were outside this experiment.

## Bear family rig and attacks

The current skeleton uses `body` for torso motion, `head`, `left_arm`, `right_arm`, `left_leg`, and `right_leg`. The `right_hand` bone is parented to `right_arm`, and `weapon` is parented to `right_hand`. Place both attachment pivots at the center of the paw grip. In Blockbench editor coordinates, forward is negative Z, up is positive Y, and the resting handle runs along Z with its long end toward negative Z. The blade extends toward negative Y. The weapon bone has zero resting rotation. Build future equipment around that convention and verify the grip from the front, side and above. The arm's X rotation raises and lowers the weapon, and Y rotation sweeps it around the body. The current root and body are independent top-level bones, so animate both when whole-body movement requires it. Animation reuse requires matching bone names, pivots, proportions and coordinate conventions. Variants can replace the texture and armor cubes while preserving the rig and attachment.

Animation names use `animation.bear_guard.<action>`. The server schedules combat on the ticks below. Keep animation lengths and server timings aligned when adding clips.

| Animation | Duration | Intended impact |
| --- | ---: | ---: |
| attack_overhead | 1.20 s / 24 ticks | 0.72 s / about tick 14 |
| attack_bash | 0.70 s / 14 ticks | 0.40 s / tick 8 |

The baseline source, geometry, animation, texture and preview are preserved under `art/blockbench/bear_guard/baseline/`. The experimental sweep is kept in the editable source. The runtime files contain idle, walk, overhead, bash, hurt, and death.


## Combat and local QA

`BearAttack` defines priority, reach, attack duration, direction commitment, impact, cooldown, damage and knockback. Bash takes priority within 1.75 blocks and has a three-second cooldown from startup. Overhead covers up to 3.75 blocks, including close targets during the bash cooldown. Both distances use the same three-dimensional entity positions for eligibility and impact. The guard closes extra distance when the target is moving away, tracks during early windup, and locks its direction three ticks before impact. A wall, a late sidestep, or getting out of range can cause a miss. The guard pursues during recovery and stays planted during each attack animation.

Run `make qa-client` to open the dedicated local creative save. The world generator builds four stations on the first launch. Commands require operator permission and the QA launch flag in that integrated save.

- `/grizzleheim qa go showcase` displays a passive guard and a player-scale post.
- `/grizzleheim qa animate <clip>` previews `idle`, `walk`, `attack_overhead`, `attack_bash`, `hurt`, or `death`.
- `/grizzleheim qa combat` spawns a fresh guard, switches you to survival, and supplies a sword, shield, and healing. `/grizzleheim qa reset` replaces the arena guard and returns you to creative.
- `/grizzleheim qa hostile` opens the movement station with a guard and a hostile Husk. `/grizzleheim qa go movement` visits the obstacle course without respawning the test entities.

Use the station definitions and tagged entities in `QaWorld` to add future showcases. The generated save lives under `run/client/saves/`. `make qa` runs asset validation, server GameTests, and the Docker spawn probe. Use F2 in the client to capture an in-game screenshot under `run/client/screenshots/`.
