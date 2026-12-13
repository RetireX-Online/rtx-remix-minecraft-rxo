<!--
Editor notes (remove before release)
- Status: draft, 2026-12-13. The Korean file INSTALL.ko.md is the main version.
- Not decided yet: [RXO download link], [RXO contact], [RXO source repository link].
- [needs check]: written from general knowledge; confirm before release.
- Memory: the 12/13 lab ran the thin jar with -Xmx6G through a drive on the RXO server. The whole game process then used about 9.7 GB (4K window, 6 GB heap + renderer). The lower limit on a 16 GB PC is not measured yet.
-->

# RTX Remix for RXO: Install Guide (Unofficial)

Minecraft Java Edition 26.3 · Fabric · 64-bit Windows

## Read This First

- This mod is an **unofficial** build. RetireX Online (RXO) made it.
- It is **not** made, endorsed, or supported by NVIDIA, Mojang, or Microsoft.
- NVIDIA's official "RTX Remix for Minecraft" v0.1.1 supports Minecraft 1.21.1 only.
- This build is based on the public 26.3 port (pull request #79 on NVIDIAGameWorks/rtx-remix-minecraft), with fixes by RXO.
- The RXO download does **not** contain the NVIDIA runtime. It holds only the mod code (Apache-2.0), the `remixbridge.dll` bridge that RXO rebuilt, and config files.
- Each player downloads the NVIDIA runtime (about 900 MB) from NVIDIA's official GitHub. NVIDIA's own license terms apply to it.
- If something goes wrong, report it to **RXO**, not to NVIDIA: [RXO contact]

## Requirements

| Item | Requirement |
|---|---|
| Operating system | Windows 10 or 11, 64-bit (x64). ARM64 PCs are not supported by this build. [needs check] |
| Graphics card | NVIDIA GeForce RTX 30 series or newer |
| Graphics driver | NVIDIA driver 616.92 or newer |
| System memory (RAM) | 16 GB recommended |
| Minecraft | Java Edition on a Microsoft account that owns the game, version 26.3 |
| Java | Java 25. The official Minecraft Launcher uses the right Java for you. |
| Fabric Loader | 0.20.1 or newer |
| Fabric API | The 26.3 build, 0.165.0+26.3 or newer |
| Disk space | 4 GB free or more recommended (official file about 1 GB + copied runtime about 0.9 GB + the game and the RXO resource pack) [needs check] |
| Internet | To download the files and to join the server |

## Files To Download

1. **RXO mod**: `rxo-rtx-remix-0.1.1-rxo.1-mc26.3-fabric-win64.jar`
   - Download: [RXO download link]
2. **NVIDIA official file**: `rtx-remix-renderer-0.1.1-202611060211-7d2ba9f.jar`
   - Download: https://github.com/NVIDIAGameWorks/rtx-remix-minecraft/releases/tag/v0.1.1
   - Size: 1,035,282,184 bytes (about 1 GB)
   - SHA-256: `13e1c2ea214b4156e91afb8d6034bf76f1a14a117cd59ec166e53c3840c5bd30`
   - The release page lists several files. Download **only the file with exactly this name**.
   - You do not need NVIDIA's installer (the zip with `install.bat`), the Materials pack, or the Showcase World. They are for 1.21.1.
   - **Do not put this file in the `mods` folder.** It is for 1.21.1, and Fabric will refuse to start the game.
   - **Leave it in your Downloads folder.** The mod finds it on the first launch.
3. **Fabric installer**: https://fabricmc.net/use/installer/
4. **Fabric API** (the 26.3 file), from one of the official pages:
   - Modrinth: https://modrinth.com/mod/fabric-api
   - CurseForge: https://www.curseforge.com/minecraft/mc-mods/fabric-api
   - Pick a file whose name ends in `+26.3`, such as `fabric-api-0.165.0+26.3.jar`.

## Installation

### Step 1: Prepare

1. Update your graphics driver to 616.92 or newer, from the NVIDIA app or https://www.nvidia.com/drivers .
2. In the official Minecraft Launcher, start 26.3 (latest release) once, then quit. This prepares the game files.

### Step 2: Install Fabric

1. Run the Fabric installer you downloaded (the Windows `.exe` or the `.jar`). [needs check: whether the `.exe` opens without a separate Java install]
2. Choose the **Client** tab.
3. Set **Minecraft Version** to `26.3`.
4. Set **Loader Version** to `0.20.1` or newer. (The RXO lab tested 0.20.1.)
5. Leave **Launch Location** at its default.
6. Tick **Create Profile** and press **Install**.
7. The Minecraft Launcher now has an installation named like `fabric-loader-26.3`.

### Step 3: Add The Mods

1. Press `Win + R`, type `%APPDATA%\.minecraft`, and press OK. This folder is your **game folder**.
2. Open the `mods` folder inside it. Create it if it does not exist.
3. Put two files in `mods`:
   - Fabric API (`fabric-api-…+26.3.jar`)
   - The RXO mod (`rxo-rtx-remix-0.1.1-rxo.1-mc26.3-fabric-win64.jar`)
4. Do **not** put the NVIDIA official file (`rtx-remix-renderer-0.1.1-…jar`) there.
5. Remove other mods that change rendering or chunk loading (for example Sodium or Iris). They are likely to conflict.

To keep this apart from other modded setups, you can give the installation its own **Game directory** in Step 4. That folder is then your game folder, and `mods` goes inside it.

### Step 4: Set The Memory

1. In the Minecraft Launcher, open the **Installations** tab.
2. On the `fabric-loader-26.3` installation, press `…` and then **Edit**.
3. Open **More Options**.
4. In **JVM Arguments**, change the leading `-Xmx2G` to `-Xmx6G`. Leave the rest as it is.
5. Press **Save**.

Why 6 GB?

- The RXO resource pack is heavy. Its item atlas is 16384×8192 pixels. That one image is about 512 MB uncompressed.
- The launcher default of 2 GB is what NVIDIA recommends for vanilla 1.21.1. It may not be enough for RXO.
- The RXO lab (12/11) ran without problems at 6 GB.
- Even with 32 GB of RAM or more, there is no need to go above 8 GB. Giving Java too much leaves less memory for textures, the NVIDIA runtime, and Windows.
- PCs with less than 16 GB of RAM are not recommended.

### Step 5: First Launch (Copying The NVIDIA Runtime)

1. Check that the NVIDIA official file is in your **Downloads** folder.
2. In the launcher, pick the `fabric-loader-26.3` installation and press **Play**.
3. The RXO mod looks for the official file in these places:
   - your Downloads folder
   - your Desktop
   - the game folder (`.minecraft`)
   - a folder named `rtx-remix-official` inside the game folder
4. When it finds the file, it checks every runtime file against SHA-256 hashes. Then it copies the unmodified NVIDIA runtime (about 900 MB, 190 files) into `remix-sdk\` and `textures\` in the game folder.
5. Copying takes a while. If the window is slow to appear or looks frozen, **wait. Do not close it.** It takes longer on a hard disk drive (HDD).
6. If the mod cannot find the file, a window titled "RTX Remix - RetireX 비공식 빌드 (unofficial build)" opens.
   - **Yes**: your browser starts the download from NVIDIA's GitHub. When it has finished, press **Retry** in the next window. The mod looks again and copies the runtime.
   - **No** or **Cancel**: the game starts without RTX this time. It asks again on the next launch.
   - If the mod finds a file whose contents differ from the official file (an incomplete download or another release), a warning opens. Delete that file, download it again, then press **Retry**.
7. After the copy finishes, you can delete the official file from your Downloads folder.
8. When you later update the RXO mod to a new version, you do not need the official file again. But if you delete the `remix-sdk\` folder in the game folder, you will need it again.

If you moved your Downloads folder to another location, the mod may not find the file. In that case, move the official file into the `rtx-remix-official` folder inside the game folder (the window shows its path) and press **Retry**.

### Step 6: NVIDIA First Use Guide (Turn Diagnostic Data Off)

The NVIDIA runtime shows its **First Use Guide** inside the game.

1. Both diagnostic data checkboxes start **on** (per NVIDIA's documentation). Turn **both off**. Without consent the runtime keeps crash information on your PC only and does not send it to NVIDIA.
   - Basic session and system information
   - Technical crash information
2. To stop the guide from appearing again, choose **Never Show This Again**.
3. While the guide is open, the game ignores your keyboard and mouse. Use the guide's close button or press `Alt + X`.

Why turn them off? This is an unofficial build. NVIDIA does not support it. Report problems to [RXO contact], not to NVIDIA.

- To change these later: Options, RTX Remix settings, **RTX Remix Graphics Settings**, **Permissions** tab.
- With crash information off, if the game crashes, the next launch asks whether to send the report. Choose **not** to send it.

### Step 7: Join The RXO Server

1. Choose **Multiplayer**, then **Add Server**.
2. Enter `cybox.kr` as the server address. The port is the default (25565), so you do not need to type it.
3. If the game asks about the server resource pack, choose **Yes**. If the server's **Server Resource Packs** setting is "Disabled", change it to "Prompt" or "Enabled".
4. On your first join, the game may pause while it downloads the pack and builds the large atlas. Please wait.
5. The RXO server automatically sends RTX players a suitable (CPU) rendering path. You do not need to set anything.
6. Type `/rtx status` in chat to see the renderer state. `Renderer Initialized: true` means it is working.

## Known Limitations

- The background plate behind name tags is not drawn yet.
- Animated item textures appear as still images.
- The RXO server automatically sends RTX players a different (CPU) rendering path.
- When you first enter a world, the scene may look dark or half-drawn for a moment while shaders compile.
- Other mods that change rendering or chunk loading may conflict.

## Troubleshooting

**Where the logs are** (inside the game folder; the official launcher's default is `%APPDATA%\.minecraft`)

- Game log: `logs\latest.log`
- NVIDIA runtime logs: the `rtx-remix\logs\` folder (`remix-dxvk.log`)

| Symptom | What to do |
|---|---|
| `latest.log` has a line `RTX Remix SDK not found at …` | The NVIDIA runtime (`remix-sdk\d3d9.dll`) is missing from the game folder. The mod did not find the official file, or the copy failed. The game then starts with normal graphics and no path tracing. Check that the official file is in your Downloads folder with the right name and size (1,035,282,184 bytes), then start the game again. Also read the error just above that line. |
| You picked the official file but the mod rejects it | The download is incomplete or a different version. In PowerShell, run `Get-FileHash "$env:USERPROFILE\Downloads\rtx-remix-renderer-0.1.1-202611060211-7d2ba9f.jar" -Algorithm SHA256` and compare the result with the SHA-256 above. If it differs, download it again. |
| The game does not start and Fabric shows a mod error | Check whether you put the NVIDIA official file in `mods`, and remove it. Check that Fabric API is the 26.3 build and Fabric Loader is 0.20.1 or newer. |
| The copy fails (antivirus) | Antivirus software may lock new DLL and EXE files while it scans them, and the copy can fail. Wait until the scan ends, then start the game again. If your antivirus says it quarantined a file, tell [RXO contact] and attach the logs. A `remix-sdk.old-…` folder is an earlier runtime that was locked; the mod deletes it on a later launch. |
| Not enough memory (the game closes while starting or joining; the log shows `OutOfMemoryError`) | Check that `-Xmx6G` from Step 4 is set. Close other programs such as web browsers. With less than 16 GB of RAM it may not work well. |
| The game closes while starting, and `latest.log` says `NVIDIA driver is below the minimum supported by RTX Remix; closing Minecraft` | Your driver is too old. Update it to 616.92 or newer. |
| The first launch looks frozen | The runtime is being copied. Please wait. |
| On a laptop, the game looks like normal Minecraft or is very slow | The built-in graphics chip is drawing the screen. In Windows Settings, Display, Graphics, add `javaw.exe`, set it to **High performance**, and start the game again. |
| Very choppy at a high render distance | Lower Minecraft's render distance, or pick a lower quality tier in RTX Remix Graphics Settings. |

**When you report a problem, please include**

- The RXO mod file name in your `mods` folder
- Your graphics card and driver version
- `logs\latest.log` and `rtx-remix\logs\remix-dxvk.log` (attach the files as they are)
- The output of `/rtx status` in chat
- After a crash: the `crash-reports\` folder and `crash\crash_report_*.txt`

Do **not** send the `.dmp` files in the `crash\` folder. They may contain your Minecraft sign-in information.

## Uninstall

1. Quit the game.
2. In the game folder's `mods` folder, delete `rxo-rtx-remix-0.1.1-rxo.1-mc26.3-fabric-win64.jar`. You can also delete Fabric API if no other mod uses it.
3. In the game folder, delete these files and folders that the mod created:
   - `remix-sdk\` (the NVIDIA runtime, about 900 MB)
   - `rtx.conf`
   - `rtx-remix\` (lighting profiles, captures, and the logs in `rtx-remix\logs\`)
   - `textures\overcast_thunderstorm_bc6u.dds` (if the `textures` folder held only this file, you can delete the folder)
   - `.rtx-remix-version`, `.rxo-runtime-source`
   - `crash\`
4. Delete these only if they exist:
   - `remix-sdk.old-…\` (an earlier runtime left behind because it was locked)
   - `rtx-remix-official\` (the folder you put the official file in, if any)
   - `config\rtxremix.json` (values you changed in the mod's settings screen)
   - `camera-paths\`, `benchmark\`
   - `user.conf`, `imgui.ini`, `javaw.dxvk-cache` [needs check: where and under which names these appear with the official launcher]
5. If the NVIDIA official file is still in your Downloads folder, delete it.
6. If you no longer need the Fabric installation, delete it in the launcher's **Installations** tab.

Do not touch `saves\` (your worlds), `options.txt`, or other mods' files.

## License And Credits

- **Mod code**: Apache License 2.0. It is based on NVIDIA's RTX Remix for Minecraft (https://github.com/NVIDIAGameWorks/rtx-remix-minecraft). The 26.3 port is based on public pull request #79. NVIDIA's copyright notice, the `NOTICE` file, and a list of RXO's changes are inside the mod file.
- **RXO modified source**: [RXO source repository link]
- **NVIDIA RTX Remix runtime** (the files in `remix-sdk\` and `textures\overcast_thunderstorm_bc6u.dds`): covered by NVIDIA's own license terms. RXO does not distribute these files. Each player gets them directly from NVIDIA's official download, and the mod only copies them, unmodified. Follow the terms that come with NVIDIA's official file and NVIDIA's repository.
- This mod is an unofficial build, not affiliated with NVIDIA, Mojang, or Microsoft.
- NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT. Minecraft is a trademark of Mojang Synergies AB.
- NVIDIA, GeForce, and RTX are trademarks and/or registered trademarks of NVIDIA Corporation in the U.S. and other countries.
