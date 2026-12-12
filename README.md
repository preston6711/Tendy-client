# Tendy Client (Fabric, Minecraft 1.21.11)

HUD, camera, quality of life and practice tools with a click menu.

## Get the jar

**Without installing anything:** create a GitHub repository, push or upload this folder to it
(keep the hidden `.github` folder), open the **Actions** tab, and download the `tendy-client`
file from the finished run.

**On your own computer:** install JDK 21, then in this folder run `gradlew.bat build`
(Windows) or `./gradlew build` (Mac/Linux). The jar appears in `build/libs/`.

## Install

1. Install Fabric Loader for 1.21.11 from https://fabricmc.net/use/
2. Put Fabric API for 1.21.11 and the Tendy Client jar in your `mods` folder.

## Controls

- **Right Shift**: open the menu
- **C** (hold): zoom, when the Zoom module is on
- Right-click a module to give it a keybind (Esc clears it)
- Both main keys can be changed under Options > Controls

## Spotify lyrics

Turn on **HUD > Spotify Lyrics** and play a song in the Spotify desktop app. No login is needed.

- Windows: reads Windows' media controls through a small PowerShell script
  (written to `config/tendy-spotify.ps1`).
- macOS: asks Spotify through AppleScript; allow the permission prompt if one appears.
- Linux: needs `playerctl`.

Lyrics come from https://lrclib.net, so the song title and artist are sent there.
Not every song has timed lyrics.

## Sky and time

**World > Colour & Time** sets the sky colour and time of day. Both change only what you see.
The colour applies in the Overworld. Shader packs may override it.

The menu colour is `accent` (ARGB hex) in `config/tendy-client.json`.
Combo Counter only counts in single-player. Check a server's rules before using any client mod there.

## Popular mods installer

`modpack/get_mods.py` downloads the most downloaded Fabric 1.21.11 client mods from Modrinth,
plus the libraries they need (Fabric API included). It needs Python 3.

- Windows: double-click `modpack/get-mods.bat`
- Mac/Linux: `python3 get_mods.py --limit 150` inside `modpack`

Copy the jars from `tendy-mods` into your `mods` folder along with Tendy Client. Use a separate
game profile. Try 30 first: large sets can clash in ways that mods do not declare.
Server rules apply to these mods too (minimaps are often restricted).
