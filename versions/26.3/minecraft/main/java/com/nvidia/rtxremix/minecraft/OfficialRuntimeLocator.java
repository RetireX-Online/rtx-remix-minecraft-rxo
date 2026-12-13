/*
 * SPDX-FileCopyrightText: Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Added for the RetireX Online (RXO) 26.3 build of RTX Remix for Minecraft (not part of NVIDIA's release).
 */
package com.nvidia.rtxremix.minecraft;

import com.nvidia.rtxremix.core.ThinRuntimeInstaller;
import com.nvidia.rtxremix.core.ThinRuntimeSource;
import com.sun.jna.Native;
import com.sun.jna.platform.win32.KnownFolders;
import com.sun.jna.platform.win32.Shell32;
import com.sun.jna.platform.win32.Shell32Util;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.win32.W32APIOptions;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Finds NVIDIA's official release file for an RXO thin jar, and asks the player for it.
 *
 * <p>Looked for, in order: the {@code rxo.rtx.officialJar} system property (or the
 * {@code RXO_RTX_OFFICIAL_JAR} environment variable), then the folders {@code
 * <game>/rtx-remix-official}, {@code <game>}, the player's Downloads folder and the Desktop.
 * A file qualifies when it is a {@code .jar} of exactly the official size; the installer then
 * checks every runtime file in it against the list.
 *
 * <p>When nothing is found, a Windows message box offers to start NVIDIA's own download in
 * the browser and then waits for the player to press Retry. Nothing is downloaded by the mod.
 * {@code -Drxo.rtx.noDialogs=true} turns every box off (unattended runs then just skip RTX).
 */
final class OfficialRuntimeLocator implements ThinRuntimeInstaller.ArchiveLocator {
    private static final Logger LOGGER = LoggerFactory.getLogger(OfficialRuntimeLocator.class);
    static final String OFFICIAL_DIR = "rtx-remix-official";
    private static final String TITLE = "RTX Remix - RetireX 비공식 빌드 (unofficial build)";

    private static volatile boolean used;

    private final Path gameDir;
    private final boolean dialogs;
    /** Files already refused this launch, with the size and time they had then. */
    private final Map<Path, String> rejected = new HashMap<>();

    OfficialRuntimeLocator(Path gameDir) {
        this.gameDir = gameDir;
        this.dialogs = !Boolean.getBoolean("rxo.rtx.noDialogs")
                && System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
        used = true;
    }

    @Override
    public Path locate(ThinRuntimeSource source) {
        Path found = search(source);
        if (found != null || !dialogs) {
            return found;
        }
        int answer = Dialogs.show(
                "RTX 경로 추적을 켜려면 NVIDIA 공식 'RTX Remix for Minecraft' v0.1.1 파일이 한 번 필요합니다.\n"
                        + "파일: " + source.officialFile() + " (약 1GB)\n\n"
                        + "이 파일은 NVIDIA GitHub에서 직접 받습니다. RetireX는 NVIDIA 파일을 배포하지 않습니다.\n\n"
                        + "[예] NVIDIA 공식 다운로드를 시작합니다.\n"
                        + "[아니요] 이번에는 RTX 없이 실행합니다.\n\n"
                        + "RTX path tracing needs NVIDIA's official RTX Remix for Minecraft v0.1.1 file once. "
                        + "Yes: start the download from NVIDIA's GitHub. No: play without RTX this time.",
                Dialogs.MB_YESNO | Dialogs.MB_ICONINFORMATION);
        if (answer != Dialogs.IDYES) {
            return null;
        }
        Dialogs.open(source.officialUrl());
        Path dropFolder = gameDir.resolve(OFFICIAL_DIR);
        try {
            Files.createDirectories(dropFolder);
        } catch (IOException e) {
            LOGGER.warn("Could not create {}", dropFolder, e);
        }
        while (true) {
            int retry = Dialogs.show(
                    "브라우저에서 NVIDIA 공식 파일 다운로드가 끝나면 [다시 시도]를 누르세요.\n\n"
                            + "'다운로드' 폴더, 바탕 화면, 또는 아래 폴더에 있으면 찾습니다.\n"
                            + dropFolder.toAbsolutePath() + "\n\n"
                            + "주의: 이 파일을 mods 폴더에 넣지 마세요. 1.21.1용이라 게임이 켜지지 않습니다.\n\n"
                            + "[취소] 이번에는 RTX 없이 실행합니다.\n\n"
                            + "When the download has finished, press Retry. The file is found in Downloads, "
                            + "on the Desktop or in the folder above. Do not put it in the mods folder.",
                    Dialogs.MB_RETRYCANCEL | Dialogs.MB_ICONINFORMATION);
            if (retry != Dialogs.IDRETRY) {
                return null;
            }
            found = search(source);
            if (found != null) {
                return found;
            }
        }
    }

    @Override
    public boolean retryAfterRejection(ThinRuntimeSource source, Path archive, String reason) {
        rejected.put(archive.toAbsolutePath().normalize(), stamp(archive));
        if (!dialogs) {
            return false;
        }
        int answer = Dialogs.show(
                "이 파일은 NVIDIA 공식 v0.1.1 파일과 내용이 다릅니다(손상되었거나 다른 판입니다).\n"
                        + archive.toAbsolutePath() + "\n이유: " + reason + "\n\n"
                        + "이 파일을 지우고 NVIDIA에서 다시 받은 뒤 [다시 시도]를 누르세요.\n"
                        + "[취소] 이번에는 RTX 없이 실행합니다.\n\n"
                        + "This file is not NVIDIA's official v0.1.1 file (damaged or a different release). "
                        + "Delete it, download it again from NVIDIA, then press Retry.",
                Dialogs.MB_RETRYCANCEL | Dialogs.MB_ICONWARNING);
        return answer == Dialogs.IDRETRY;
    }

    /** Shown when a thin install failed for another reason (disk space, a locked file). */
    static void reportInstallFailure(Exception failure) {
        if (!used || Boolean.getBoolean("rxo.rtx.noDialogs")) {
            return;
        }
        try {
            Dialogs.show(
                    "RTX Remix 런타임을 설치하지 못했습니다. 이번에는 RTX 없이 실행합니다.\n"
                            + "이유: " + failure.getMessage() + "\n\n"
                            + "디스크 공간이 모자라거나 백신이 파일을 잡고 있을 수 있습니다. 게임을 다시 켜면 다시 시도합니다.\n\n"
                            + "Installing the RTX Remix runtime failed; the game runs without RTX. "
                            + "Relaunch to try again.",
                    Dialogs.MB_OK | Dialogs.MB_ICONWARNING);
        } catch (Throwable t) {
            LOGGER.warn("Could not show the install failure box", t);
        }
    }

    Path search(ThinRuntimeSource source) {
        List<Path> candidates = new ArrayList<>();
        String explicit = System.getProperty("rxo.rtx.officialJar");
        if (explicit == null || explicit.isBlank()) {
            explicit = System.getenv("RXO_RTX_OFFICIAL_JAR");
        }
        if (explicit != null && !explicit.isBlank()) {
            candidates.add(Paths.get(explicit.trim()));
        }
        Set<Path> folders = new LinkedHashSet<>();
        folders.add(gameDir.resolve(OFFICIAL_DIR));
        folders.add(gameDir);
        knownFolder(true).ifPresent(folders::add);
        knownFolder(false).ifPresent(folders::add);
        String home = System.getProperty("user.home");
        if (home != null) {
            folders.add(Paths.get(home, "Downloads"));
            folders.add(Paths.get(home, "Desktop"));
        }
        for (Path folder : folders) {
            if (!Files.isDirectory(folder)) {
                continue;
            }
            try (Stream<Path> files = Files.list(folder)) {
                List<Path> sorted = files
                        .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                        .sorted((a, b) -> Boolean.compare(
                                !a.getFileName().toString().equals(source.officialFile()),
                                !b.getFileName().toString().equals(source.officialFile())))
                        .toList();
                candidates.addAll(sorted);
            } catch (IOException e) {
                LOGGER.debug("Could not list {}", folder, e);
            }
        }
        for (Path candidate : candidates) {
            try {
                Path normalized = candidate.toAbsolutePath().normalize();
                if (!Files.isRegularFile(normalized) || Files.size(normalized) != source.officialSize()) {
                    continue;
                }
                String previous = rejected.get(normalized);
                if (previous != null && previous.equals(stamp(normalized))) {
                    continue;
                }
                LOGGER.info("Found NVIDIA's official release file at {}", normalized);
                return normalized;
            } catch (IOException e) {
                LOGGER.debug("Could not read {}", candidate, e);
            }
        }
        return null;
    }

    private static String stamp(Path file) {
        try {
            return Files.size(file) + "@" + Files.getLastModifiedTime(file).toMillis();
        } catch (IOException e) {
            return "?";
        }
    }

    private static java.util.Optional<Path> knownFolder(boolean downloads) {
        try {
            String path = Shell32Util.getKnownFolderPath(
                    downloads ? KnownFolders.FOLDERID_Downloads : KnownFolders.FOLDERID_Desktop);
            return path == null || path.isBlank() ? java.util.Optional.empty()
                    : java.util.Optional.of(Paths.get(path));
        } catch (Throwable t) {
            return java.util.Optional.empty();
        }
    }

    /** Win32 message boxes and the shell, through the JNA that ships with Minecraft. */
    static final class Dialogs {
        static final int MB_OK = 0x00000000;
        static final int MB_YESNO = 0x00000004;
        static final int MB_RETRYCANCEL = 0x00000005;
        static final int MB_ICONWARNING = 0x00000030;
        static final int MB_ICONINFORMATION = 0x00000040;
        static final int MB_SETFOREGROUND = 0x00010000;
        static final int MB_TOPMOST = 0x00040000;
        static final int IDYES = 6;
        static final int IDRETRY = 4;
        private static final int SW_SHOWNORMAL = 1;

        private interface User32Box extends StdCallLibrary {
            User32Box INSTANCE = Native.load("user32", User32Box.class, W32APIOptions.DEFAULT_OPTIONS);

            int MessageBox(WinDef.HWND owner, String text, String caption, int type);
        }

        private Dialogs() {}

        static int show(String text, int type) {
            try {
                return User32Box.INSTANCE.MessageBox(null, text, TITLE, type | MB_SETFOREGROUND | MB_TOPMOST);
            } catch (Throwable t) {
                LOGGER.warn("Could not show a message box: {}", text, t);
                return 0;
            }
        }

        static void open(String url) {
            try {
                Shell32.INSTANCE.ShellExecute(null, "open", url, null, null, SW_SHOWNORMAL);
            } catch (Throwable t) {
                LOGGER.warn("Could not open {}", url, t);
            }
        }
    }
}
