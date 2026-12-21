#!/usr/bin/env python3
"""Verify the built BlogChatFix remapped JAR against project metadata."""

from __future__ import annotations

import json
import sys
from pathlib import Path
from zipfile import BadZipFile, ZipFile

ROOT = Path(__file__).resolve().parents[1]


def read_gradle_properties(path: Path) -> dict[str, str]:
    properties: dict[str, str] = {}
    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith(("#", "!")) or "=" not in line:
            continue
        key, value = line.split("=", 1)
        properties[key.strip()] = value.strip()
    return properties


def fail(message: str) -> None:
    print(f"Artifact verification failed: {message}", file=sys.stderr)
    raise SystemExit(1)


def main() -> int:
    properties = read_gradle_properties(ROOT / "gradle.properties")
    expected_version = properties.get("mod_version")
    expected_minecraft = properties.get("minecraft_version")

    if not expected_version or not expected_minecraft:
        fail("mod_version or minecraft_version is missing from gradle.properties")

    libs_dir = ROOT / "build" / "libs"
    jars = [
        path
        for path in libs_dir.glob("BlogChatFix-*.jar")
        if not path.name.endswith(("-sources.jar", "-dev.jar"))
    ]
    if len(jars) != 1:
        fail(f"expected exactly one remapped JAR in {libs_dir}, found {len(jars)}")

    jar_path = jars[0]
    try:
        with ZipFile(jar_path) as archive:
            try:
                metadata = json.loads(archive.read("fabric.mod.json"))
            except KeyError:
                fail("fabric.mod.json is missing from the JAR")
    except (BadZipFile, OSError) as exc:
        fail(f"cannot read {jar_path.name}: {exc}")

    unresolved_markers = tuple("$" + "{" + key + "}" for key in (
        "version", "minecraft_version", "loader_version"
    ))
    serialized_metadata = json.dumps(metadata)

    checks = {
        "mod id": metadata.get("id") == "blogchatfix",
        "version": metadata.get("version") == expected_version,
        "client-only environment": metadata.get("environment") == "client",
        "Minecraft version": metadata.get("depends", {}).get("minecraft") == expected_minecraft,
        "Java 21 requirement": metadata.get("depends", {}).get("java") == ">=21",
        "client entrypoint": bool(metadata.get("entrypoints", {}).get("client")),
        "client mixin config": "blogchatfix.client.mixins.json" in metadata.get("mixins", []),
        "no unresolved Gradle placeholders": not any(
            marker in serialized_metadata for marker in unresolved_markers
        ),
    }

    failed = [name for name, passed in checks.items() if not passed]
    for name, passed in checks.items():
        print(f"[{'PASS' if passed else 'FAIL'}] {name}")

    if failed:
        fail("checks did not pass: " + ", ".join(failed))

    print(f"Verified {jar_path.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
