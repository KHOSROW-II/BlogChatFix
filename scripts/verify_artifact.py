#!/usr/bin/env python3
"""Verify the built BlogChatFix client JAR against project metadata."""

from __future__ import annotations

import json
import sys
from pathlib import Path
from zipfile import BadZipFile, ZipFile

ROOT = Path(__file__).resolve().parents[1]
REQUIRED_ENTRIES = {
    "dev/vitorpaulo/chatfix/client/BlogChatFixClient.class",
    "dev/vitorpaulo/chatfix/client/data/ChatDelayData.class",
    "dev/vitorpaulo/chatfix/client/data/InputTransitionData.class",
    "dev/vitorpaulo/chatfix/client/mixin/ChatScreenMixin.class",
    "dev/vitorpaulo/chatfix/client/mixin/KeyboardMixin.class",
    "dev/vitorpaulo/chatfix/client/mixin/MinecraftClientMixin.class",
    "dev/vitorpaulo/chatfix/client/mixin/TextFieldWidgetMixin.class",
    "blogchatfix.client.mixins.json",
    "fabric.mod.json",
}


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

    if expected_version != "1.2.0" or expected_minecraft != "1.21.11":
        fail("gradle.properties does not target the expected BlogChatFix 1.2.0 / Minecraft 1.21.11 build")

    libs_dir = ROOT / "build" / "libs"
    jars = [
        path
        for path in libs_dir.glob("BlogChatFix-*.jar")
        if not path.name.endswith("-sources.jar")
    ]
    if len(jars) != 1:
        fail(f"expected exactly one client JAR in {libs_dir}, found {len(jars)}")

    jar_path = jars[0]
    try:
        with ZipFile(jar_path) as archive:
            entries = set(archive.namelist())
            missing_entries = REQUIRED_ENTRIES - entries
            if missing_entries:
                fail("missing JAR entries: " + ", ".join(sorted(missing_entries)))

            if "dev/vitorpaulo/chatfix/client/mixin/EditBoxMixin.class" in entries:
                fail("obsolete Minecraft 26.x EditBoxMixin class is still packaged")

            metadata = json.loads(archive.read("fabric.mod.json"))
            mixin_config = json.loads(archive.read("blogchatfix.client.mixins.json"))
    except (BadZipFile, OSError, KeyError, json.JSONDecodeError) as exc:
        fail(f"cannot validate {jar_path.name}: {exc}")

    dependencies = metadata.get("depends", {})
    serialized_metadata = json.dumps(metadata)
    checks = {
        "mod id": metadata.get("id") == "blogchatfix",
        "version": metadata.get("version") == expected_version,
        "client-only environment": metadata.get("environment") == "client",
        "Minecraft version": dependencies.get("minecraft") == expected_minecraft,
        "Fabric Loader minimum": dependencies.get("fabricloader") == ">=0.19.4",
        "Java 21 requirement": dependencies.get("java") == ">=21",
        "client entrypoint": metadata.get("entrypoints", {}).get("client")
        == ["dev.vitorpaulo.chatfix.client.BlogChatFixClient"],
        "client mixin registration": any(
            item == {
                "config": "blogchatfix.client.mixins.json",
                "environment": "client",
            }
            for item in metadata.get("mixins", [])
            if isinstance(item, dict)
        ),
        "mixin compatibility": mixin_config.get("compatibilityLevel") == "JAVA_21",
        "all input mixins registered": mixin_config.get("client")
        == [
            "ChatScreenMixin",
            "KeyboardMixin",
            "MinecraftClientMixin",
            "TextFieldWidgetMixin",
        ],
        "no unresolved metadata placeholders": "${" not in serialized_metadata,
    }

    failed = [name for name, passed in checks.items() if not passed]
    for name, passed in checks.items():
        print(f"[{'PASS' if passed else 'FAIL'}] {name}")

    if failed:
        fail("checks did not pass: " + ", ".join(failed))

    print(f"Verified client artifact: {jar_path.relative_to(ROOT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
