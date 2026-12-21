# BlogChatFix

[![CI](https://img.shields.io/github/actions/workflow/status/KHOSROW-II/BlogChatFix/ci.yml?branch=main&label=CI)](https://github.com/KHOSROW-II/BlogChatFix/actions/workflows/ci.yml)
[![CodeQL](https://img.shields.io/github/actions/workflow/status/KHOSROW-II/BlogChatFix/codeql.yml?branch=main&label=CodeQL)](https://github.com/KHOSROW-II/BlogChatFix/actions/workflows/codeql.yml)
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/blogchatfix?logo=modrinth)](https://modrinth.com/mod/blogchatfix)

BlogChatFix is a small **client-side Fabric mod** for the Linux chat-input issue tracked as [MC-122477](https://bugs.mojang.com/browse/MC-122477). It prevents a stale character event from being inserted into chat immediately after the chat screen opens.

## Compatibility

- Minecraft Java Edition **26.4.1**
- Fabric Loader **0.20.1 or newer**
- Java **25 or newer**
- Fabric API is not required
- Client-side only; do not install it on a dedicated server

Minecraft 26.1 and newer use unobfuscated game classes. This project therefore uses the current Fabric Loom plugin and Mojang's class names; Yarn mappings are not used.

## What the fix does

When the chat screen initializes, BlogChatFix tracks its actual `EditBox` instance and guards that widget for **50 milliseconds**. Stale character events are consumed during that short window. The guard is cleared when the chat screen is removed.

The guard is tied to the chat screen's own input widget, so unrelated search boxes, inventory fields, signs, and other UI text fields are not suppressed. It does not change Linux desktop key-repeat settings.

## Installation

1. Install Fabric Loader for Minecraft 26.4.1.
2. Download the BlogChatFix JAR from [GitHub Releases](https://github.com/KHOSROW-II/BlogChatFix/releases). Before a release is published, download the JAR artifact from the latest successful [CI run](https://github.com/KHOSROW-II/BlogChatFix/actions/workflows/ci.yml).
3. Put the JAR in the client instance's `mods` directory.
4. Launch the Fabric profile.

## Build and test

Requirements: JDK 25 and network access to Gradle and Fabric Maven.

```bash
./gradlew clean build
```

The client mod JAR is written to `build/libs/`. The build also runs deterministic unit tests for the input-guard timing and validates the packaged Fabric metadata.

## Automation and security

GitHub Actions provides:

- Linux, Windows, and macOS build verification on pushes and pull requests.
- Unit tests and packaged-JAR metadata checks.
- Scheduled nightly client builds.
- CodeQL analysis for Java.
- Dependency review for pull requests.
- Gradle dependency graph submission when the repository's Dependency Graph feature is enabled.
- Release asset publishing for an existing GitHub Release.
- Weekly Dependabot updates for Gradle and GitHub Actions.

For dependency submission, enable **Dependency graph** in the repository's Settings → Code security and analysis.

## Credits and license

This is a continuation of the original project by [VitorBlog](https://github.com/VitorBlog/BlogChatFix). Original attribution is retained.

BlogChatFix is distributed under **Creative Commons Attribution-NonCommercial 4.0 International (CC BY-NC 4.0)**. See [LICENSE.txt](LICENSE.txt). Preserve attribution and the non-commercial restriction when redistributing modified versions.
