/*
 * RetireX Online (RXO) addition, 2026-12-13. Apache-2.0, like the rest of this mod's code.
 *
 * RXO builds start with NVIDIA's crash reporting and usage tracking OFF.
 *
 * The NVIDIA runtime keeps both permissions in %LOCALAPPDATA%/NVIDIA/RTXRemix/user_settings/<hash>.conf, where
 * <hash> is XXH3_64bits of the UTF-8 canonical game root path, which for Minecraft is the folder of the java(w).exe
 * that loads d3d9.dll (dxvk-remix src/util/util_local_data.cpp, util_per_game_config.h, src/d3d9/d3d9_main.cpp).
 * With a key missing, the runtime treats the permission as not granted, but its First Use Guide shows both
 * checkboxes ticked and saves them as True when it closes (src/dxvk/imgui/dxvk_imgui_first_use_guide.cpp).
 * Writing both keys as False before the runtime starts makes the guide show them unticked, so nothing is uploaded
 * unless the player turns a permission on. A key the file already has is never changed: that is the player's choice.
 */
package com.nvidia.rtxremix.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class RemixDiagnosticsDefaults {
    private RemixDiagnosticsDefaults() {}

    public static final String CRASH_KEY = "allowCrashReporting";
    public static final String USAGE_KEY = "allowUsageTracking";

    public enum Outcome { SEEDED, KEPT, SKIPPED }

    public record Result(Outcome outcome, Path file, String detail) {}

    /** The settings file name the runtime derives from a canonical game root path. */
    public static String fileNameFor(String canonicalRoot) {
        return Xxh3.hex(Xxh3.hash64(canonicalRoot.getBytes(StandardCharsets.UTF_8))) + ".conf";
    }

    /** The game root the runtime uses for this process: the folder of the running java(w).exe. */
    public static Path currentGameRoot() {
        Path exe = ProcessHandle.current().info().command().map(Path::of).orElse(null);
        if (exe == null) {
            exe = Path.of(System.getProperty("java.home"), "bin", "javaw.exe");
        }
        return exe.getParent();
    }

    /** Canonical form of a root, as std::filesystem::weakly_canonical gives it for an existing folder. */
    static String canonical(Path root) {
        try {
            return root.toRealPath().toString();
        } catch (IOException | RuntimeException e) {
            return root.toAbsolutePath().normalize().toString();
        }
    }

    /**
     * Writes allowCrashReporting = False and allowUsageTracking = False into this game's settings file when they are
     * missing. Never touches a key that is already there.
     */
    public static Result apply(Path localAppData, Path gameRoot) {
        if (localAppData == null || gameRoot == null) {
            return new Result(Outcome.SKIPPED, null, "LOCALAPPDATA or the game root is unknown");
        }
        Path dir = localAppData.resolve("NVIDIA").resolve("RTXRemix").resolve("user_settings");
        Path file = dir.resolve(fileNameFor(canonical(gameRoot)));
        try {
            String text = Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
            String newline = text.contains("\r\n") || text.isEmpty() ? "\r\n" : "\n";
            List<String> missing = new ArrayList<>();
            for (String key : new String[] {CRASH_KEY, USAGE_KEY}) {
                if (!Pattern.compile("(?m)^\\s*" + key + "\\s*=").matcher(text).find()) {
                    missing.add(key);
                }
            }
            if (missing.isEmpty()) {
                return new Result(Outcome.KEPT, file, "both permissions already set by the player");
            }
            StringBuilder out = new StringBuilder(text);
            if (!text.isEmpty() && !text.endsWith("\n")) {
                out.append(newline);
            }
            for (String key : missing) {
                out.append(key).append(" = False").append(newline);
            }
            Files.createDirectories(dir);
            Path tmp = dir.resolve(file.getFileName() + ".rxo-tmp");
            Files.writeString(tmp, out.toString(), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            return new Result(Outcome.SEEDED, file, "set to False: " + String.join(", ", missing));
        } catch (IOException | RuntimeException e) {
            return new Result(Outcome.SKIPPED, file, "could not write: " + e);
        }
    }
}
