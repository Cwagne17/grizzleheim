# Architecture

The Forge entry point wires deferred registries and common server events. Renderers and automated camera tours are isolated in client. See [species](species.md) for the catalog and optional pack, [Highlands](highlands.md) for chunk ownership and [development](development.md) for packaging.

The registered highlands dimension uses bounded world-space samples. Generate terrain before vegetation, clip structure writes to the owning chunk and create permanent residents only during initial population. Keep player eligibility on the server. FTB owns its team journal and reward history. Never grant personal access from a teammate's journal alone.
