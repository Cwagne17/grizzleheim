#!/usr/bin/env python3
"""Validate the Bear Guard's editable source and GeckoLib exports."""
import base64
import json
import re
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/grizzleheim"
SOURCE = ROOT / "art/blockbench/bear_guard/bear_guard.bbmodel"
GEO = ASSETS / "geo/bear_guard.geo.json"
ANIM = ASSETS / "animations/bear_guard.animation.json"
TEXTURE = ASSETS / "textures/entity/bear_guard.png"

def fail(message):
    raise ValueError(message)

def main():
    source = json.loads(SOURCE.read_text())
    geometry_file = json.loads(GEO.read_text())
    animations = json.loads(ANIM.read_text())["animations"]
    geometry = geometry_file["minecraft:geometry"][0]
    description = geometry["description"]
    image = TEXTURE.read_bytes()
    if image[:8] != b"\x89PNG\r\n\x1a\n" or image[12:16] != b"IHDR":
        fail("Texture is not a PNG")
    width, height = struct.unpack(">II", image[16:24])
    if (width, height) != (description["texture_width"], description["texture_height"]):
        fail("Texture dimensions do not match geometry")
    if source["resolution"] != {"width": width, "height": height}:
        fail("Blockbench UV resolution does not match texture")
    embedded = source["textures"][0]["source"].split(",", 1)[1]
    if base64.b64decode(embedded) != image:
        fail("Embedded texture differs from runtime texture")
    if description["identifier"] != "geometry.bear_guard":
        fail("Unexpected geometry identifier")
    bones = geometry["bones"]
    names = [bone["name"] for bone in bones]
    if len(set(names)) != len(names) or any(not re.fullmatch(r"[a-z][a-z0-9_]*", name) for name in names):
        fail("Bone names must be unique lowercase resource names")
    by_name = {bone["name"]: bone for bone in bones}
    if by_name.get("weapon", {}).get("parent") != "right_hand" or by_name.get("right_hand", {}).get("parent") != "right_arm":
        fail("Weapon attachment must descend from the right hand and arm")
    for bone in bones:
        seen = set()
        current = bone
        while "parent" in current:
            parent = current["parent"]
            if parent not in by_name or parent in seen:
                fail(f"Invalid bone hierarchy at {bone['name']}")
            seen.add(parent)
            current = by_name[parent]
        for cube in bone.get("cubes", []):
            uv = cube["uv"]
            if isinstance(uv, dict):
                for face in uv.values():
                    u, v = face["uv"]
                    du, dv = face["uv_size"]
                    if min(u, u + du) < 0 or max(u, u + du) > width or min(v, v + dv) < 0 or max(v, v + dv) > height:
                        fail(f"UV outside texture in {bone['name']}")
            else:
                fail("Expected per-face UV coordinates")
    expected = {f"animation.bear_guard.{name}" for name in (
        "idle", "walk", "attack_overhead", "attack_bash", "hurt", "death"
    )}
    if set(animations) != expected:
        fail("Missing or unexpected animations")
    for name, animation in animations.items():
        missing = set(animation.get("bones", {})) - set(names)
        if missing:
            fail(f"{name} references missing bones {missing}")
    source_bones = {group["name"] for group in source["groups"]}
    if source_bones != set(names):
        fail("Editable and exported bone hierarchies differ")
    if len(source["elements"]) != sum(len(b.get("cubes", [])) for b in bones):
        fail("Editable and exported cube counts differ")
    if {a["name"] for a in source["animations"]} != expected | {"animation.bear_guard.attack_sweep"}:
        fail("Editable and exported animation sets differ")
    print(f"Bear Guard assets valid: {len(names)} bones, {len(source['elements'])} cubes, {len(animations)} animations, {width}x{height} texture")

if __name__ == "__main__":
    try:
        main()
    except (ValueError, KeyError, OSError, json.JSONDecodeError) as exc:
        print(f"Asset validation failed: {exc}", file=sys.stderr)
        sys.exit(1)
