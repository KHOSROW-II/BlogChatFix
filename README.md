# BlogChatFix

[![CI](https://img.shields.io/github/actions/workflow/status/KHOSROW-II/BlogChatFix/ci.yml?branch=main&label=CI)](https://github.com/KHOSROW-II/BlogChatFix/actions/workflows/ci.yml)
[![CodeQL](https://img.shields.io/github/actions/workflow/status/KHOSROW-II/BlogChatFix/codeql.yml?branch=main&label=CodeQL)](https://github.com/KHOSROW-II/BlogChatFix/actions/workflows/codeql.yml)
[![Modrinth Downloads](https://img.shields.io/modrinth/dt/blogchatfix?logo=modrinth)](https://modrinth.com/mod/blogchatfix)

BlogChatFix is a small **client-side Fabric mod** for the Linux chat-input issue tracked as [MC-122477](https://bugs.mojang.com/browse/MC-122477). It briefly guards the chat text field after the chat screen opens so a stale key event from the key used to open chat is not inserted into the message.

## Compatibility

- Minecraft Java Edition **1.21.11**
- Fabric Loader **0.18.1 or newer**
- Java **21 or newer**
- Client-side only; do not install it on a dedicated server
- Fabric API is not required

## Installation

1. Install Fabric Loader for Minecraft 1.21.11.
2. Download a published JAR from [GitHub Releases](https://github.com/KHOSROW-II/BlogChatFix/releases). If no release is published yet, open the latest successful [CI run](https://github.com/KHOSROW-II/BlogChatFix/actions/workflows/ci.yml) and download its remapped JAR artifact.
3. Put the JAR in the client instance's `mods` directory.
4. Launch the Fabric profile.

The input guard is scoped to the active chat screen. It does not change Linux desktop key-repeat settings and does not suppress input in unrelated text fields. The guard window is 50 ms after the chat screen initializes.

## Build

Requirements: JDK 21 and network access to the Fabric Maven and Gradle distribution services.

```bash
./gradlew build
```

The remapped client mod JAR is written to `build/libs/`.

## Automation and security

The repository includes GitHub Actions workflows for:

- Linux and Windows build verification on pushes and pull requests.
- Artifact metadata validation before build artifacts are uploaded.
- Scheduled nightly builds.
- CodeQL analysis for Java.
- Gradle dependency graph submission and dependency review.
- Publishing the remapped JAR to an existing GitHub Release.
- Weekly Dependabot updates for Gradle and GitHub Actions.

The dependency-submission workflow needs **Dependency graph** and **Dependabot alerts** enabled in the repository's Security settings.

## Contributing

Bug reports and pull requests are welcome. This update is based on the original project by [VitorBlog](https://github.com/VitorBlog/BlogChatFix) and retains its attribution.

## License

This project is distributed under **Creative Commons Attribution-NonCommercial 4.0 International (CC BY-NC 4.0)**. See [LICENSE.txt](LICENSE.txt). Preserve attribution and the non-commercial restriction when redistributing modified versions.
