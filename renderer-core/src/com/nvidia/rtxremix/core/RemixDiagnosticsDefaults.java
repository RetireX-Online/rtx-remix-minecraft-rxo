/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright (c) 2026 RetireX Online (RXO)
 * RetireX Online (RXO) addition, 2026-12-13. Apache-2.0, like the rest of this mod's code.
 *
 * RXO builds start with NVIDIA's crash reporting and usage tracking OFF.
 *
 * The NVIDIA runtime keeps both permissions in %LOCALAPPDATA%/NVIDIA/RTXRemix/user_settings/<hash>.conf, where
 * <hash> is XXH3_64bits of the UTF-8 canonical game root path, which for Minecraft is the folder of the java(w).exe
 * that loads d3d9.dll (dxvk-remix src/util/util_local_data.cpp, util_per_game_config.h, src/d3d9/d3d9_main.cpp).
 * RXO applies the three preferences before loading the native library on each launch.
 * Never use RTX_AUTOMATION_DISABLE_BLOCKING_DIALOG_BOXES to hide the guide: the native
 * runtime treats that environment variable as automatic consent to send crash reports.
 */
package com.nvidia.rtxremix.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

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

    public static final String GUIDE_KEY = "neverShowFirstUseGuide";
    private static final Pattern PREF = Pattern.compile("(?im)^[ \\t]*(" + CRASH_KEY + "|" + USAGE_KEY
            + "|" + GUIDE_KEY + ")[ \\t]*=[^\\r\\n]*");

    static String enforce(String input) {
        String text = input.startsWith("\ufeff") ? input.substring(1) : input;
        String nl = text.contains("\r\n") || text.isEmpty() ? "\r\n" : "\n";
        String[] keys = { CRASH_KEY, USAGE_KEY, GUIDE_KEY };
        boolean[] found = new boolean[keys.length];
        StringBuilder out = new StringBuilder();
        Matcher m = PREF.matcher(text);
        while (m.find()) {
            // Rewrite every occurrence: a later duplicate must not re-enable reporting.
            for (int i = 0; i < keys.length; i++) {
                if (keys[i].equalsIgnoreCase(m.group(1))) {
                    found[i] = true;
                    m.appendReplacement(out, keys[i] + (i == 2 ? " = True" : " = False"));
                    break;
                }
            }
        }
        m.appendTail(out);
        for (int i = 0; i < keys.length; i++) {
            if (found[i]) continue;
            if (!out.isEmpty() && out.charAt(out.length() - 1) != '\n') out.append(nl);
            out.append(keys[i]).append(i == 2 ? " = True" : " = False").append(nl);
        }
        return out.toString();
    }

    public static Result apply(Path localAppData, Path gameRoot) {
        if (localAppData == null || gameRoot == null) {
            return new Result(Outcome.SKIPPED, null, "LOCALAPPDATA or the game root is unknown");
        }
        Path dir = localAppData.resolve("NVIDIA").resolve("RTXRemix").resolve("user_settings");
        Path file = dir.resolve(fileNameFor(canonical(gameRoot)));
        try {
            Files.createDirectories(dir);
            if (Files.isSymbolicLink(file)) return new Result(Outcome.SKIPPED, file, "linked preferences");
            String old = Files.notExists(file) ? "" : Files.readString(file, StandardCharsets.UTF_8);
            String next = enforce(old);
            if (old.equals(next)) return new Result(Outcome.KEPT, file, "already off, guide hidden");
            Path tmp = Files.createTempFile(dir, "rxo-", ".tmp");
            try {
                Files.writeString(tmp, next, StandardCharsets.UTF_8);
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(tmp);
            }
            if (!Files.readString(file, StandardCharsets.UTF_8).equals(next))
                return new Result(Outcome.SKIPPED, file, "preferences changed during startup");
            return new Result(Outcome.SEEDED, file, "reports and tracking off, guide hidden");
        } catch (IOException | RuntimeException e) {
            return new Result(Outcome.SKIPPED, file, "could not verify local preferences: " + e.getClass().getSimpleName());
        }
    }
}
