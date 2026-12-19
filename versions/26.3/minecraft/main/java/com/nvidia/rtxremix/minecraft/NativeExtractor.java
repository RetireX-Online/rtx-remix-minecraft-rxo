/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 NVIDIA CORPORATION & AFFILIATES. All rights reserved.
 * SPDX-License-Identifier: Apache-2.0
 *
 * Modified for the RetireX Online (RXO) 26.3 build: an RXO thin jar (no NVIDIA binaries)
 * installs the runtime from NVIDIA's official release file through ThinRuntimeInstaller, and NVIDIA's crash
 * reporting and usage tracking are disabled at launch. The first-use overlay is suppressed separately.
 */
package com.nvidia.rtxremix.minecraft;

import com.nvidia.rtxremix.core.DirectoryRuntimePayload;
import com.nvidia.rtxremix.core.RemixDiagnosticsDefaults;
import com.nvidia.rtxremix.core.ShippedPayloadHistory;
import com.nvidia.rtxremix.core.ThinRuntimeInstaller;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adapts the active loader's mod archive and game directory to the canonical runtime
 * payload installer.
 */
public final class NativeExtractor {
    private static final Logger LOGGER = LoggerFactory.getLogger(NativeExtractor.class);
    private static final String JAR_NATIVE_ROOT = "native";
    private static final DirectoryRuntimePayload.Reporter REPORTER =
            new DirectoryRuntimePayload.Reporter() {
                @Override
                public void info(String message) {
                    LOGGER.info(message);
                }

                @Override
                public void warn(String message) {
                    LOGGER.warn(message);
                }

                @Override
                public void error(String message) {
                    LOGGER.error(message);
                }
            };

    private NativeExtractor() {}

    /** Run before loading an installed DLL, including an upgrade with an existing SDK. */
    static boolean prepareDiagnostics() {
        try {
            if ("1".equals(System.getenv("RTX_AUTOMATION_DISABLE_BLOCKING_DIALOG_BOXES"))) {
                LOGGER.warn("RXO: refusing automatic crash-report consent. Remove RTX_AUTOMATION_DISABLE_BLOCKING_DIALOG_BOXES.");
                return false;
            }
            String local = System.getenv("LOCALAPPDATA");
            var result = RemixDiagnosticsDefaults.apply(local == null || local.isBlank() ? null : Path.of(local),
                    RemixDiagnosticsDefaults.currentGameRoot());
            LOGGER.info("RXO: diagnostics policy {} ({})", result.outcome(), result.detail());
            return result.outcome() != RemixDiagnosticsDefaults.Outcome.SKIPPED;
        } catch (RuntimeException e) {
            LOGGER.warn("RXO: could not set diagnostics policy", e);
            return false;
        }
    }

    /**
     * @return false when extraction failed this launch, so bootstrap can
     *         distinguish that failure from a runtime that was simply absent
     */
    public static boolean extractIfNeeded() {
        try {
            MinecraftPlatform.Services platform = MinecraftPlatform.services();
            Path nativeRoot = platform.modRoot().resolve(JAR_NATIVE_ROOT);
            String archDir = DirectoryRuntimePayload.detectPlatformSdkDir(System.getProperty("os.arch"));
            if (ThinRuntimeInstaller.isThin(nativeRoot)) {
                // RXO thin jar: the NVIDIA runtime comes from the player's own download.
                ThinRuntimeInstaller.Outcome outcome = ThinRuntimeInstaller.install(
                        nativeRoot,
                        platform.gameDirectory(),
                        platform.modVersion(),
                        archDir,
                        ShippedPayloadHistory.loadBundled(),
                        REPORTER,
                        new OfficialRuntimeLocator(platform.gameDirectory()));
                LOGGER.info("RXO thin runtime: {}", outcome);
                return outcome != ThinRuntimeInstaller.Outcome.REJECTED_ARCHIVE;
            }
            DirectoryRuntimePayload.install(
                    nativeRoot,
                    platform.gameDirectory(),
                    platform.modVersion(),
                    archDir,
                    ShippedPayloadHistory.loadBundled(),
                    REPORTER);
            return true;
        } catch (Exception e) {
            LOGGER.error("Native extraction failed; the mod may not function correctly. "
                    + "Relaunch to retry the staged payload update.", e);
            OfficialRuntimeLocator.reportInstallFailure(e);
            return false;
        }
    }
}
