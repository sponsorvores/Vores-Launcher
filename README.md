<h1 align="center">VoresLauncher</h1>

<img src="logo.png" align="left" width="130" height="130" alt="VoresLauncher logo">

# VoresLauncher

VoresLauncher is an Android launcher for Minecraft: Java Edition.

Amethyst ve PojavLauncher'a dayanır, LGPLv3.

VoresLauncher is a launcher that allows you to play Minecraft: Java Edition on your Android and iOS devices.

## Table of Contents

* [Introduction](#introduction)
* [Getting VoresLauncher](#getting-voreslauncher)
* [Building](#building)
    * [Quick Build (Recommended)](#quick-build-recommended)
    * [Detailed Build](#detailed-build)
* [Current Status](#current-status)
* [Known Issues](#known-issues)
* [FAQ](#faq)
* [Contributing](#contributing)
* [Support](#support)
* [License](#license)
* [Roadmap](#roadmap)

## Introduction

* VoresLauncher is a Minecraft: Java Edition launcher for Android.
* This launcher can launch almost all available Minecraft versions ranging from rd-132211 to 26.3-snapshot-1.
* Modding via Forge and Fabric are also supported.
* This repository contains source code for Android only.

## Getting VoresLauncher

You can get VoresLauncher via two methods:

1. **Releases:** Download the latest prebuilt app or select an older version from the automatic builds.
2. **Build from Source:** Follow the [building instructions](#building) below.

## Building

### Pre-requisites

<details>

<summary>Preparing your build environment</summary>

1. ⚠️ Because of an upstream issue with ndk-build, do not clone the repository into any directory whose absolute path contains spaces. Doing so will result in a build failure.

2. You must have a JDK installation (Temurin or OpenJDK are recommended) and a `JAVA_HOME` system environment variable configured for compiling your builds.

</details>

### Quick Build (Recommended)

The easiest way to build VoresLauncher is to use the pre-built JREs provided by CI.

1. Clone the repository: `git clone --recursive <repository-url>`
2. Build the launcher: `./gradlew :app_pojavlauncher:assembleDebug` (Use `gradlew.bat` on Windows)

The built APK will be located in `app_pojavlauncher/build/outputs/apk/debug/`.

### Detailed Build

If you need more control over the build process, follow these steps:

1. **Java Runtime Environment (JRE):** Download the `jre8-pojav` artifact from the CI auto builds, unzip and paste the contents of the downloaded zip into `app_pojavlauncher/src/main/assets/components/jre/`, create the folder if it does not exist. This package contains pre-built JREs for all supported architectures. If you need to build the JRE yourself, follow the instructions in the openjdk-build-multiarch repository.

2. **LWJGL:** Follow the build instructions of the custom LWJGL repository.

3. **Language List:** Because languages are auto-added by Crowdin, you need to run the language list generator before building. In the project directory, run:
   * Linux/macOS:
     ```bash
     chmod +x scripts/languagelist_updater.sh
     bash scripts/languagelist_updater.sh
     ```
   * Windows:
     ```batch
     scripts\languagelist_updater.bat
     ```

4. **Build GLFW stub:** `./gradlew :jre_lwjgl3glfw:build`

5. **Build the launcher:** `./gradlew :app_pojavlauncher:assembleDebug` (Replace `gradlew` with `gradlew.bat` on Windows).

## Current Status

* [x] OpenJDK 8 Mobile port: ARM32, ARM64, x86, x86_64
* [x] OpenJDK 17 Mobile port: ARM32, ARM64, x86, x86_64
* [x] OpenJDK 21 Mobile port: ARM32, ARM64, x86, x86_64
* [x] Headless mod installer
* [x] Mod installer with GUI
* [x] OpenGL in OpenJDK environment
* [x] OpenAL (works on most devices)
* [x] Support for Minecraft 1.12.2 and below
* [x] Support for Minecraft 1.13 and above
* [x] Support for Minecraft 1.17 (22w13a) and above
* [x] Game surface zooming
* [x] New input pipe rewritten to native code
* [x] Rewritten entire controls system
* [ ] More to come!

## Known Issues

See the issue tracker for a list of known issues and their current status.

## FAQ

See the wiki for more information.

## Contributing

Contributions are welcome! Any type of contribution is appreciated, not only code. For example, you can help improve the wiki, contribute to the translations, or submit bug reports and feature requests.

Any code change should be submitted as a pull request. The description should explain what the code does and give steps to execute it.

## Support

For support, please open an issue on GitHub.

## License

VoresLauncher is licensed under GNU LGPLv3.

## Roadmap

We are currently focusing on:

* Exploring new rendering technologies.

Future plans include:

* Improving stability and performance.
* Enhancing the mod installation experience.

We welcome community feedback and suggestions for our roadmap. Please feel free to open a feature request in the issue tracker.
