# BlogChatFix

[![CI](https://img.shields.io/github/actions/workflow/status/KHOSROW-II/BlogChatFix/ci.yml?branch=main&label=CI)](https://github.com/KHOSROW-II/BlogChatFix/actions/workflows/ci.yml)
[![CodeQL](https://img.shields.io/github/actions/workflow/status/KHOSROW-II/BlogChatFix/codeql.yml?branch=main&label=CodeQL)](https://github.com/KHOSROW-II/BlogChatFix/actions/workflows/codeql.yml)
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/blogchatfix?logo=modrinth)](https://modrinth.com/mod/blogchatfix)

BlogChatFix is a **client-side Fabric mod** for Linux keyboard input issues in Minecraft, including the chat-input problem tracked as [MC-122477](https://bugs.mojang.com/browse/MC-122477).

## Compatibility

- Minecraft Java Edition **1.21.11**
- Fabric Loader **0.19.4 or newer**
- Java **21 or newer**
- Fabric API is not required
- Client-side only; do not install it on a dedicated server

## What the fix does

BlogChatFix now protects two points in Minecraft's input pipeline:

1. **The original chat-opening issue (MC-122477).** When chat initializes, the mod tracks the actual `ChatScreen.chatField` widget and guards it for **50 milliseconds** against a delayed character callback.
2. **Keys held while changing screens.** When Minecraft opens any screen, the mod snapshots the keys that were already held during gameplay or in the previous screen. Their subsequent GLFW press/repeat callbacks are prevented from reaching the new screen. Since GLFW character callbacks do not identify their source key, character input is also suppressed while any inherited non-modifier key remains held. A **50 ms drain window** after the final release discards late Linux/X11 character callbacks that were already queued. The same drain window is armed when a non-modifier key was released within 50 ms immediately before a screen transition.

The transition guard is attached to Minecraft's screen-switch lifecycle, so it applies to all screens without requiring screen-specific registration. Examples include chat, sign and book editors, creative inventory search, server-list search, and other text-entry screens. Fresh typing is accepted after inherited keys are released and the short drain window expires.

Modifier keys (Shift, Control, Alt and Super) are not treated as inherited text-producing keys. Focus loss explicitly clears tracked key state so a key cannot remain stuck in the guard.

The mod does **not** disable Linux desktop key repeat, change GLFW settings, or globally delay normal typing after every screen opens. The original 50 ms chat-field guard remains limited to the chat field; the new transition guard only applies when keys were held, or released immediately before, a screen change.

## Installation

1. Install Fabric Loader for Minecraft 1.21.11.
2. Download the BlogChatFix JAR from [GitHub Releases](https://github.com/KHOSROW-II/BlogChatFix/releases). Before a release is published, download the JAR artifact from the latest successful [CI run](https://github.com/KHOSROW-II/BlogChatFix/actions/workflows/ci.yml).
3. Put the JAR in the client instance's `mods` directory.
4. Launch the Fabric profile.

## Build and test

Requirements: JDK 21 and network access to Gradle and Fabric Maven.

```bash
./gradlew clean build
```

The remapped client mod JAR is written to `build/libs/`. The Gradle build runs deterministic unit tests for the chat guard and held-key transition state. GitHub Actions additionally validates the packaged JAR metadata and required classes.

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
