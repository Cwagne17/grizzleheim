# Blockbench modeling and MCP

The local workstation has Blockbench Desktop 5.2.4 and GeckoLib Models and Animations 4.2.5. The Blockbench plugin controls authoring and export. The Minecraft mod uses GeckoLib Forge 4.8.6 at runtime.

## Recommended setup

Use Jason Gardner's Blockbench MCP desktop plugin, pinned to [v1.10.1](https://github.com/jasonjgardner/blockbench-mcp-plugin/releases/tag/v1.10.1). Its native GeckoLib tools cover format inspection, validation, keyframe easing, and exports. The upstream reference labels the GeckoLib tools experimental. Blockbench 5.2 support and GeckoLib tools were introduced in v1.8.0. The workstation meets the documented desktop requirement. A live export round trip with GeckoLib 4.2.5 still needs verification. [GeckoLib tools](https://jasonjgardner.github.io/blockbench-mcp-plugin/) · [Blockbench compatibility release](https://github.com/jasonjgardner/blockbench-mcp-plugin/releases/tag/v1.8.0)

1. Download `mcp.js` from the pinned release. In Blockbench Desktop, open **File → Plugins → Load Plugin from File** and select the release asset.
2. Keep the MCP listener on loopback and keep Blockbench Desktop open. The default endpoint is `http://localhost:3000/bb-mcp`. The bridge has no authentication. [Upstream setup and security](https://github.com/jasonjgardner/blockbench-mcp-plugin#security)
3. In a local Codex session, register the bridge with `codex mcp add blockbench --url http://localhost:3000/bb-mcp`. Restart the session and verify the connection with `/mcp`. Start with `get_capabilities` and `geckolib_get_format_info`. [Codex MCP setup](https://learn.chatgpt.com/docs/extend/mcp?surface=cli)
4. Use a scratch GeckoLib Animated Model project with mod ID `grizzleheim`. Create one UV-mapped cube with a bone and one keyframe animation. Validate it, save a scratch `.bbmodel`, export geometry and animations, and reopen the project to verify that the rig, texture, and animation survive the round trip. Inspect an in-game render when the project has a corresponding renderer.

The same upstream offers a headless stdio server for file-level operations on `.bbmodel` files. It is a candidate for future batch validation and should be pinned to a release before use in CI. The desktop workflow is the recommendation for GeckoLib format and exporter validation. [Headless server documentation](https://github.com/jasonjgardner/blockbench-mcp-plugin/tree/main/headless)

## Asset paths

| Asset | Path |
| --- | --- |
| Editable Blockbench model and source textures | `art/blockbench/` |
| Runtime geometry | `src/main/resources/assets/grizzleheim/geo/<id>.geo.json` |
| Runtime animation | `src/main/resources/assets/grizzleheim/animations/<id>.animation.json` |
| Runtime entity texture | `src/main/resources/assets/grizzleheim/textures/entity/<id>.png` |

Use original art and textures. Save the editable source before exporting and review the runtime assets alongside it. Keep the namespaces and filenames consistent with the consuming Java resource locations.
