# SA3 Recompiled

An unofficial, work-in-progress Android port of *Sonic Advance 3*.

> **Current status: experimental.** The Android version boots and is playable with touch controls. The PC versions are early test builds. Ghost Sync does not work yet.

## Screenshots
Captured from the Linux build.

| | |
|---|---|
| ![title](docs/screenshots/title.png) | ![character-select](docs/screenshots/character-select.png) |
| ![intro](docs/screenshots/intro.png) | ![menu](docs/screenshots/menu.png) |
| ![route99](docs/screenshots/route99.png) | ![hub](docs/screenshots/hub.png) |

## Features
| Feature | Status |
|---|---|
| Launcher (Play, Mods, Online tabs) on Android and PC | Available |
| ROM import with checksum verification | Available |
| Mod import, activate and reorder | Available |
| Export a mod template from your ROM data | Experimental |
| Game engine on Android | Experimental |
| Touch controls | Available |
| Ghost Sync (see other players as ghosts, no collision) | Planned (settings screen only) |

## Requirements
You need your own dump of the **European** version of the game on every platform (see [The ROM](#the-rom)).

| Platform | Needs | Tested |
|---|---|---|
| Android | Android 8.0 or newer, ARM 32-bit or 64-bit | 64-bit only |
| Windows | 64-bit (x86-64). Libraries are included in the zip | No |
| Linux | x86-64 with glibc 2.35 or newer, SDL2, libpng and libvorbis | Boots and plays in a virtual display |
| macOS | Apple Silicon (M1 or newer) with Homebrew libraries | No |

Linux (Debian/Ubuntu):

    sudo apt install libsdl2-2.0-0 libpng16-16 libvorbis0a libvorbisenc2

macOS:

    brew install sdl2 libpng libogg libvorbis

On PC, extract the archive and run **SA3Launcher**. Keyboard: WASD to move, J jump, K action, Q/E for L/R, Enter for Start.

## The ROM
**No ROM or game assets are included, and none will be provided.**

| | |
|---|---|
| Game | Sonic Advance 3 (Europe) (En,Ja,Fr,De,Es,It) |
| Format | `.gba`, or a `.zip` containing it |
| Size | 16 MiB (16,777,216 bytes) |
| SHA-1 | `685af3a2dc0f1b3f8922e73ec42c1dc92e210e39` |

The file name does not matter. The USA and Japanese versions are rejected.

## Install and run
**Android:** download `SA3-Recompiled-vX.Y.apk` from **Releases**, install it, open **Play**, choose **Select ROM** and press **PLAY**. Allow storage access to use the `SA3Recompiled` folder.

**PC:** download the archive for your system, extract it, run **SA3Launcher**, choose **Select ROM** and press **PLAY**.

The first launch extracts data from the ROM and can take a while.

## Mods
In the **Mods** tab, use **Import mod (.zip)**. Tap a mod to activate or deactivate it, and use **Change order** to move it. Mods load from top to bottom.

Mods use the engine's Lua format (`mod.json` plus `main.lua` and the replaced files). **Export mod template** copies the data extracted from your ROM as a starting point. Do not share that template: it contains SEGA's assets.

## Building
GitHub Actions does the work:
- **APK** builds the launcher and publishes it to Releases.
- **Motor** clones the engine and tries to compile it for Android (`engine/`).

To build the launcher locally you need JDK 17, the Android SDK and Gradle 8.9: `gradle assembleDebug`.

## Credits
- [sa3mac](https://github.com/SFRMacPorts/sa3mac): the engine this port is based on
- [SAT-R/sa3](https://github.com/SAT-R/sa3): Sonic Advance 3 decompilation research

Parts of this project were written with AI assistance. Please do not submit its code to projects that do not accept AI-generated contributions.

## Legal
Fan project, not affiliated with or endorsed by SEGA or Sonic Team. *Sonic the Hedgehog* and *Sonic Advance 3* belong to their owners.
