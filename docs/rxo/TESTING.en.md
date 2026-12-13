# RTX Remix for RXO: Reviewer Test Guide (rxo.3)

This guide is for **reviewers** with access to the private repository `RetireX-Online/rtx-remix-minecraft-rxo`. It explains how to download the released build, join the RXO server (`cybox.kr`) on your own PC, and report the results in Issues.

For the installation itself, follow [INSTALL.en.md](INSTALL.en.md). This guide only adds what to check while testing. The Korean file [TESTING.ko.md](TESTING.ko.md) is the main version.

## What Changed In This Build (rxo.3)

rxo.3 is rxo.2 plus a **field of view limit of 80**. With Java's field of view at its widest (110) the kart and the rider looked half the size the Bedrock client shows them; Java's "Normal" (70) is about the same size as Bedrock's default. The cloud distance limit (32 chunks), which had no effect, is gone. The changes of rxo.2 follow.

On 12/13, rxo.1 was very choppy on the operator's PC (RTX 3070 8 GB, FHD fullscreen). Eleven seconds after entering the New Amsterdam track it showed "RTX Remix Runtime has encountered a GPU Crash" and closed. The logs point to the video memory (VRAM) running out.

| Change | Details |
|---|---|
| Option limits | Render and simulation distance 12 chunks, entity distance 100%, field of view 80 (rxo.3), anisotropic filtering off. Applied when the game starts and on every server join. Lower values are kept. |
| Texture atlas savings | With anisotropic filtering off, the item atlas shrinks from 16384×16384 to 16384×8192 and the block atlas to 1/8. For the server pack's large atlas, roughness and metallic layers that hold one value become constants, and the emissive layer is uploaded at half size. |
| NVIDIA diagnostics off by default | On the first launch, the NVIDIA runtime's crash reporting and usage tracking permissions are saved as **off**. A choice you already made is not changed. |

## 1. Download

1. Open the latest `v0.1.1-rxo.3` under the repository's **Releases**.
   - https://github.com/RetireX-Online/rtx-remix-minecraft-rxo/releases
2. Download two files from Assets.
   - `rxo-rtx-remix-0.1.1-rxo.3-mc26.3-fabric-win64.jar`
   - `SHA256SUMS.txt`
3. Check that the jar is complete. In PowerShell:

   ```powershell
   Get-FileHash "$env:USERPROFILE\Downloads\rxo-rtx-remix-0.1.1-rxo.3-mc26.3-fabric-win64.jar" -Algorithm SHA256
   ```

   The value must match the one in `SHA256SUMS.txt`.
4. With the GitHub CLI you can also run:

   ```powershell
   gh release download v0.1.1-rxo.3 -R RetireX-Online/rtx-remix-minecraft-rxo
   ```

5. Get the other files (the NVIDIA official file, the Fabric installer, Fabric API) from their official sites as listed under "Files To Download" in [INSTALL.en.md](INSTALL.en.md). RXO does not distribute NVIDIA files.

## 2. Install

Follow Steps 1 to 5 of [INSTALL.en.md](INSTALL.en.md). For testing we suggest:

- Set a separate **Game directory** in the launcher profile (for example `%APPDATA%\.minecraft-rxo-rtx`). Your usual Minecraft settings stay separate, and you can delete the folder after testing.
- Keep the JVM arguments at `-Xmx6G`.
- Test at **FHD (1920×1080)**. 4K is optional, after you have reported the FHD result.
- Keep the **game window in front** while testing. When you look at another window, the mod limits the game to 10 fps and it looks choppy.
- Close programs that use video memory, such as the NVIDIA overlay, OBS, or browsers with hardware acceleration.
- If the folder had an earlier build (rxo.1 or rxo.2), take that jar out of `mods` and put the rxo.3 jar in. The NVIDIA runtime is not copied again.

## 3. Check Right After Starting

Look for these lines in `logs\latest.log` in the game folder.

| Line | Meaning |
|---|---|
| `RXO: NVIDIA crash reporting / usage tracking defaults: SEEDED` | On this PC's first launch, the diagnostics permissions were saved as off. |
| `… defaults: KEPT` | A choice was already saved and was left alone. Use section 5 to check that it is off. |
| `RXO option limits (start): …` | Settings above the limits were lowered; the changes follow on the line. No line means they were already within the limits. |

When NVIDIA's **First Use Guide** appears, check that both diagnostic checkboxes are **off**. If one is on, turn it off and mention it in your report.

## 4. Test Flow

1. Join `cybox.kr` from **Multiplayer** and accept the server resource pack.
2. After the pack loads, look for a line like this in `latest.log`:

   ```
   Created entity atlas textures for minecraft:textures/atlas/items.png (16384x8192, … LabPBR=true, roughness=constant …, metallic=constant …, emissive=1/2 size)
   ```

   If it says `16384x16384`, anisotropic filtering is still on. Please include that in your report.
3. Walk around the lobby for about a minute.
4. Ride a kart and race. Please finish at least one race on the **New Amsterdam track** (where rxo.1 crashed).
5. If you can, play three races.

While testing, watch:

- **GPU crash**: whether a "GPU Crash" window appears. If it does, choose **not** to send the report.
- **Video memory**: Task Manager, Performance, GPU, the peak of **Dedicated GPU memory**. On an 8 GB card the goal is below 7 GB.
- **Stutter**: how it feels in the lobby and while driving. The fps number at the top left of the `F3` screen helps.
- **Picture**: whether kart lamps still glow (the emissive layer is now half size), whether clouds show, and any odd colors or flicker.

## 5. Check That Diagnostic Data Is Off

In PowerShell:

```powershell
Select-String -Path "$env:LOCALAPPDATA\NVIDIA\RTXRemix\user_settings\*.conf" -Pattern "allow"
```

`allowCrashReporting = False` and `allowUsageTracking = False` mean both are off. On a PC that runs other RTX Remix games there may be several files.

## 6. Report

Open a new issue under the repository's **Issues**: https://github.com/RetireX-Online/rtx-remix-minecraft-rxo/issues

Please fill in:

```
Build: rxo-rtx-remix-0.1.1-rxo.3 (first 8 characters of SHA-256: ________)
Graphics card / VRAM / driver: ________
Resolution / fullscreen: ________
RAM / -Xmx: ________
GPU Crash window: none / yes (when: ________)
Peak dedicated GPU memory: ________
fps as felt (lobby / driving): ________ / ________
First Use Guide diagnostics checkboxes: off / were on
Item atlas size (from the log): ________
Picture problems: ________
```

Attach:

- `logs\latest.log`
- `rtx-remix\logs\remix-dxvk.log`
- If the game crashed, the report in `crash-reports\`

Please note:

- **Do not upload** the `.dmp` files in `crash\`. They may contain login data.
- The `Setting user:` line near the top of `latest.log` holds your Minecraft name. Even though the repository is private, delete that line before uploading if you prefer.

## 7. Build From Source (Optional)

- Requires JDK 25.
- Build: `gradlew rxoThin -PmcVersion=26.3 -Ploader=fabric -Parch=win64`
  - Output: `versions/26.3/fabric/build/rxo-thin/rxo-rtx-remix-<version>-mc26.3-fabric-win64.jar`
  - The build fails if an NVIDIA file gets into the jar (`verifyRxoThinWin64`).
- Tests: `gradlew :versions:26.3:fabric:test -PmcVersion=26.3 -Ploader=fabric -Parch=win64`
- Tests for this change: `RemixDiagnosticsDefaultsTest`, `RxoOptionLimitsTest`, `AtlasLayerBudgetTest`
- Full list of changed files: [RXO-MODIFICATIONS.txt](../../versions/26.3/fabric/src/main/resources/RXO-MODIFICATIONS.txt)

## 8. After Testing

- Follow "Uninstall" in [INSTALL.en.md](INSTALL.en.md). If you used a separate game directory, deleting that folder and its launcher profile is enough.
- This is an unofficial build. Do not report its problems to NVIDIA.
