# SA3 Recompiled

An unofficial, work-in-progress Android port of *Sonic Advance 3*.

> **Current status: experimental.** The engine is included in the APK, but the game is still being brought up and has no touch controls.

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
| Landscape launcher (Play, Mods, Multiplayer tabs) | Available |
| ROM import with checksum verification | Available |
| Mod import, drag-and-drop enable and ordering | Interface only |
| Game engine on Android | Experimental |
| Touch controls | Planned |
| Ghost Sync (see other players as ghosts, no collision) | Planned (settings screen only) |

## Requirements
- Android 7.0 or newer. The engine is being built for 64-bit ARM (arm64-v8a) on Android 8.0 or newer.
- Your own dump of the **European** version of the game.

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
1. Download `SA3-Recompiled-vX.Y.apk` from **Releases**.
2. Allow installation from your browser or file manager, then install.
3. Open the app, go to **Play** and choose **Select ROM**.
4. Press **PLAY**. The first launch extracts data from the ROM and can take a while.

If Android refuses to install an update, uninstall the old version first (this deletes the imported ROM and mods).

## Mods
In the **Mods** tab, tap **Import mod (.zip)**. The zip must contain a folder with the mod files. Long-press a mod and drag it between the inactive and active columns. Higher entries have priority.

The engine this port is based on has its own Lua mod format (`mod.json` plus `main.lua`). Support for it in the launcher is still to be done.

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
