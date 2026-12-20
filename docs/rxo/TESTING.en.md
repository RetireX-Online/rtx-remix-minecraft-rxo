# Check RXO RTX rxo.7

[Install](INSTALL.en.md) · [Download](https://github.com/RetireX-Online/rtx-remix-minecraft-rxo/releases/tag/v0.1.1-rxo.7)

In rxo.7, try both short and regular boosts on Sirius. Check for a dark streak on the right and confirm that the centre ring and both rear beams remain visible. Compare frame pacing on the same track with the same kart count. The replacement JAR has the same filename. Check for the build suffix `3eaf41e` in the log.

1. Launch a separate 26.3 profile. In `logs/latest.log`, look for `rxo.7` and a line containing `RXO: diagnostics policy` and `reports and tracking off, guide hidden`. The first-use guide should stay hidden.
2. Join `cybox.kr` and accept the server packs. In the lobby, run `/rtx status`. `Renderer Initialized: true` confirms the renderer is running. The kart and animation paths are negotiated separately.
3. Check the kart in the lobby and in practice. Both rear wheels should remain visible and move. On Sirius, check that the boost trails and exhaust effects start at their respective positions.
4. Check that both options in Remix Permissions are off. There is no need to cause a crash.

[Report issues to RXO](https://github.com/RetireX-Online/rtx-remix-minecraft-rxo/issues) with the versions, GPU and driver, steps, expected result and actual result. Include only relevant error lines with usernames, paths, addresses and tokens removed. Keep complete logs and memory dumps private.
