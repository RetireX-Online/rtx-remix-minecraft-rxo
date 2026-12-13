/*
 * SPDX-FileCopyrightText: Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Added for the RetireX Online (RXO) 26.3 build of RTX Remix for Minecraft (not part of NVIDIA's release).
 */
package com.nvidia.rtxremix.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Installs the runtime for an RXO thin jar, which carries no NVIDIA binary.
 *
 * <p>The thin jar's {@code native/} holds only what RXO may distribute: the JNI bridge built
 * from this repository ({@code native/<arch>/remixbridge.dll}), {@code rtx.conf}, the
 * {@code rtx-remix/} conf payload, and {@link ThinRuntimeSource#SOURCE_FILE}, the list of the
 * NVIDIA runtime files with their sizes and SHA-256 hashes. The NVIDIA files come from the
 * official release archive the player downloaded from NVIDIA themselves: on the player's PC,
 * this copies exactly the listed files out of it, unmodified, and checks every byte.
 *
 * <p>The live layout is the one {@link DirectoryRuntimePayload} produces, so the rest of the
 * mod finds the runtime where it always does: {@code remix-sdk/}, {@code rtx.conf},
 * {@code rtx-remix/}, {@code textures/} and the {@code .rtx-remix-version} marker. One more
 * marker, {@code .rxo-runtime-source}, names the verified file list; while it matches and the
 * files are all there at their listed sizes, a new thin jar only replaces its own files and
 * never asks for the archive again.
 *
 * <p>An archive whose files do not all match is rejected before the live runtime changes:
 * the SDK is assembled and verified in {@code remix-sdk.staging/} and swapped in the same way
 * {@link DirectoryRuntimePayload} does it.
 */
public final class ThinRuntimeInstaller {
    /** The file list inside the thin jar's {@code native/}. */
    public static final String SOURCE_FILE = "rxo-runtime-source.txt";
    static final String RUNTIME_MARKER = ".rxo-runtime-source";
    static final String VERSION_MARKER = ".rtx-remix-version";
    static final String SDK_DIR = "remix-sdk";
    static final String RTX_CONF = "rtx.conf";
    static final String TEXTURES_DIR = "textures";

    /** Headroom on top of the runtime's own size before an install starts. */
    static final long FREE_SPACE_MARGIN = 256L * 1024 * 1024;

    private ThinRuntimeInstaller() {}

    public enum Outcome {
        /** Runtime and this jar's own files were already in place. */
        CURRENT,
        /** The verified runtime was kept; this jar's own files were updated. */
        REFRESHED,
        /** The runtime was copied out of the official archive and verified. */
        INSTALLED,
        /** No official archive was available this launch; nothing changed. */
        NO_OFFICIAL_ARCHIVE,
        /** The archive offered did not match the list; nothing live changed. */
        REJECTED_ARCHIVE
    }

    /** Finds the official archive; may ask the player. */
    public interface ArchiveLocator {
        /** @return the archive to read, or null when there is none this launch */
        Path locate(ThinRuntimeSource source) throws IOException;

        /**
         * Told that {@code archive} did not match. Return true to have {@link #locate} asked
         * again (for example after the player replaced the file); the same path may come back.
         */
        default boolean retryAfterRejection(ThinRuntimeSource source, Path archive, String reason) {
            return false;
        }
    }

    /** Thrown when an archive is not the official one the list describes. */
    static final class ArchiveMismatchException extends IOException {
        ArchiveMismatchException(String message) {
            super(message);
        }
    }

    /** @return true when {@code nativeRoot} is an RXO thin jar's payload */
    public static boolean isThin(Path nativeRoot) {
        return Files.isRegularFile(nativeRoot.resolve(SOURCE_FILE));
    }

    public static Outcome install(
            Path nativeRoot,
            Path gameDir,
            String modVersion,
            String archDir,
            ShippedPayloadHistory history,
            DirectoryRuntimePayload.Reporter reporter,
            ArchiveLocator locator) throws IOException {
        return install(nativeRoot, gameDir, modVersion, archDir, history, reporter, locator,
                DirectoryRuntimePayload.RETIRED_SDK_CLEANUP);
    }

    static Outcome install(
            Path nativeRoot,
            Path gameDir,
            String modVersion,
            String archDir,
            ShippedPayloadHistory history,
            DirectoryRuntimePayload.Reporter reporter,
            ArchiveLocator locator,
            Executor retiredSdkCleanup) throws IOException {
        DirectoryRuntimePayload.cleanupRetiredSdkDirs(gameDir);
        ThinRuntimeSource source = ThinRuntimeSource.read(nativeRoot.resolve(SOURCE_FILE));
        if (!source.arch().equals(archDir)) {
            throw new IOException("This RXO build carries the runtime list for " + source.arch()
                    + ", but this machine needs " + archDir + ". Install the matching build.");
        }
        Path bridge = nativeRoot.resolve(archDir).resolve(ThinRuntimeSource.BRIDGE);
        Path bundledConf = nativeRoot.resolve(RTX_CONF);
        if (!Files.isRegularFile(bridge) || !Files.isRegularFile(bundledConf)) {
            throw new IOException("The RXO thin jar is incomplete: it needs " + archDir + "/"
                    + ThinRuntimeSource.BRIDGE + " and " + RTX_CONF + " under native/");
        }
        String expectedMarker = DirectoryRuntimePayload.buildMarker(modVersion, archDir);
        Path versionFile = gameDir.resolve(VERSION_MARKER);
        Path sdkDir = gameDir.resolve(SDK_DIR);
        DirectoryRuntimePayload.cleanupObsoleteRuntimeTextures(gameDir, reporter);

        AtomicInteger fileCount = new AtomicInteger();
        AtomicLong totalBytes = new AtomicLong();
        AtomicInteger keptCount = new AtomicInteger();

        if (liveRuntimeMatches(gameDir, source)) {
            boolean current = DirectoryRuntimePayload.markerMatches(readMarker(versionFile), expectedMarker);
            Path liveBridge = sdkDir.resolve(ThinRuntimeSource.BRIDGE);
            if (!sameBytes(bridge, liveBridge)) {
                DirectoryRuntimePayload.writeThroughStaging(bridge, liveBridge, Files::newInputStream,
                        Thread::sleep, reporter);
                fileCount.incrementAndGet();
            }
            if (current) {
                if (DirectoryRuntimePayload.restoreMissingRtxConf(
                        nativeRoot, gameDir, Files::newInputStream, Thread::sleep, reporter)) {
                    fileCount.incrementAndGet();
                }
            } else {
                // rtx.conf is mod-owned: a new build replaces it, as a full extraction does.
                DirectoryRuntimePayload.writeThroughStaging(bundledConf, gameDir.resolve(RTX_CONF),
                        Files::newInputStream, Thread::sleep, reporter);
                fileCount.incrementAndGet();
            }
            DirectoryRuntimePayload.extractAuthorPayload(
                    nativeRoot, gameDir, history, reporter, fileCount, totalBytes, keptCount);
            for (ThinRuntimeSource.Entry texture : source.textureEntries()) {
                if (!Files.isRegularFile(gameDir.resolve(TEXTURES_DIR).resolve(texture.path()))) {
                    reporter.warn("Runtime texture " + texture.path() + " is missing; it comes back "
                            + "the next time the runtime is installed from NVIDIA's release");
                }
            }
            if (!current) {
                Files.write(versionFile, expectedMarker.getBytes(StandardCharsets.UTF_8));
            }
            reporter.info("RXO thin runtime " + source.runtime() + " already verified in "
                    + gameDir.toAbsolutePath() + "; " + (current ? "restored " : "updated ")
                    + fileCount.get() + " RXO file(s)"
                    + (keptCount.get() > 0 ? " (kept " + keptCount.get() + " edited file(s))" : ""));
            return current ? Outcome.CURRENT : Outcome.REFRESHED;
        }

        reporter.info("RXO thin jar: the NVIDIA runtime " + source.runtime() + " is not installed in "
                + gameDir.toAbsolutePath() + "; looking for NVIDIA's official release file "
                + source.officialFile());
        while (true) {
            Path archive = locator.locate(source);
            if (archive == null) {
                reporter.warn("NVIDIA's official release file " + source.officialFile()
                        + " was not found, so RTX Remix stays off this launch. Download it from "
                        + source.officialPage() + " and launch again.");
                return Outcome.NO_OFFICIAL_ARCHIVE;
            }
            try {
                installFrom(archive, nativeRoot, gameDir, source, bridge, bundledConf, history,
                        reporter, retiredSdkCleanup, fileCount, totalBytes, keptCount);
            } catch (ArchiveMismatchException e) {
                reporter.error("Refused " + archive + ": " + e.getMessage()
                        + ". The live runtime was not changed.");
                if (locator.retryAfterRejection(source, archive, e.getMessage())) {
                    continue;
                }
                return Outcome.REJECTED_ARCHIVE;
            }
            Files.write(gameDir.resolve(RUNTIME_MARKER), source.id().getBytes(StandardCharsets.UTF_8));
            Files.write(versionFile, expectedMarker.getBytes(StandardCharsets.UTF_8));
            reporter.info("Installed the NVIDIA runtime " + source.runtime() + " from " + archive
                    + ": " + fileCount.get() + " files (" + totalBytes.get() / (1024 * 1024)
                    + " MB) verified and copied to " + gameDir.toAbsolutePath()
                    + ". The downloaded release file is no longer needed.");
            return Outcome.INSTALLED;
        }
    }

    /**
     * True when the marker names this exact file list and every listed file is present at its
     * listed size. Hashes were checked when the files were copied; re-hashing about 1 GB on
     * every launch would cost seconds for nothing.
     */
    static boolean liveRuntimeMatches(Path gameDir, ThinRuntimeSource source) throws IOException {
        if (!source.id().equals(readMarker(gameDir.resolve(RUNTIME_MARKER)))) {
            return false;
        }
        Path sdkDir = gameDir.resolve(SDK_DIR);
        for (ThinRuntimeSource.Entry entry : source.sdkEntries()) {
            Path live = sdkDir.resolve(entry.path());
            if (!Files.isRegularFile(live) || Files.size(live) != entry.size()) {
                return false;
            }
        }
        return Files.isRegularFile(sdkDir.resolve(ThinRuntimeSource.BRIDGE));
    }

    private static void installFrom(
            Path archive,
            Path nativeRoot,
            Path gameDir,
            ThinRuntimeSource source,
            Path bridge,
            Path bundledConf,
            ShippedPayloadHistory history,
            DirectoryRuntimePayload.Reporter reporter,
            Executor retiredSdkCleanup,
            AtomicInteger fileCount,
            AtomicLong totalBytes,
            AtomicInteger keptCount) throws IOException {
        long usable = Files.getFileStore(gameDir).getUsableSpace();
        long needed = source.totalBytes() + FREE_SPACE_MARGIN;
        if (usable < needed) {
            throw new IOException("Not enough free disk space in " + gameDir.toAbsolutePath() + ": "
                    + usable / (1024 * 1024) + " MB free, about " + needed / (1024 * 1024)
                    + " MB needed for the RTX Remix runtime");
        }
        Path sdkDir = gameDir.resolve(SDK_DIR);
        Path sdkStaging = gameDir.resolve(SDK_DIR + ".staging");
        Path confStaging = gameDir.resolve(RTX_CONF + ".staging");
        // An unfinished install must never look verified.
        Files.deleteIfExists(gameDir.resolve(RUNTIME_MARKER));

        ZipFile zip;
        try {
            zip = new ZipFile(archive.toFile());
        } catch (ZipException e) {
            throw new ArchiveMismatchException("it is not a readable jar (" + e.getMessage() + ")");
        }
        try (zip) {
            if (Files.exists(sdkStaging)) {
                DirectoryRuntimePayload.deleteRecursively(sdkStaging);
            }
            Files.deleteIfExists(confStaging);
            Files.createDirectories(sdkStaging);
            try {
                String prefix = "native/" + source.arch() + "/";
                for (ThinRuntimeSource.Entry entry : source.sdkEntries()) {
                    Path target = sdkStaging.resolve(entry.path());
                    copyVerified(zip, prefix + entry.path(), entry, target);
                    fileCount.incrementAndGet();
                    totalBytes.addAndGet(entry.size());
                }
                Files.copy(bridge, sdkStaging.resolve(ThinRuntimeSource.BRIDGE),
                        StandardCopyOption.REPLACE_EXISTING);
                fileCount.incrementAndGet();
                totalBytes.addAndGet(Files.size(bridge));

                // Verify the textures beside their live paths before any of them moves in.
                Path texturesDir = gameDir.resolve(TEXTURES_DIR);
                Path[] staged = new Path[source.textureEntries().size()];
                for (int i = 0; i < staged.length; i++) {
                    ThinRuntimeSource.Entry entry = source.textureEntries().get(i);
                    staged[i] = texturesDir.resolve(entry.path() + ".staging");
                    copyVerified(zip, "native/" + TEXTURES_DIR + "/" + entry.path(), entry, staged[i]);
                }
                for (int i = 0; i < staged.length; i++) {
                    ThinRuntimeSource.Entry entry = source.textureEntries().get(i);
                    Path from = staged[i];
                    Path to = texturesDir.resolve(entry.path());
                    DirectoryRuntimePayload.retrying("Moving " + from + " to " + to,
                            () -> DirectoryRuntimePayload.moveReplacing(from, to),
                            Thread::sleep, DirectoryRuntimePayload.RENAME_RETRY_DELAYS_MS, reporter);
                    fileCount.incrementAndGet();
                    totalBytes.addAndGet(entry.size());
                }
            } catch (IOException | RuntimeException e) {
                deleteQuietly(sdkStaging);
                for (ThinRuntimeSource.Entry entry : source.textureEntries()) {
                    Files.deleteIfExists(gameDir.resolve(TEXTURES_DIR).resolve(entry.path() + ".staging"));
                }
                throw e;
            }
        }

        Files.copy(bundledConf, confStaging, StandardCopyOption.REPLACE_EXISTING);
        fileCount.incrementAndGet();
        totalBytes.addAndGet(Files.size(bundledConf));
        DirectoryRuntimePayload.extractAuthorPayload(
                nativeRoot, gameDir, history, reporter, fileCount, totalBytes, keptCount);
        DirectoryRuntimePayload.retireAndSwap(sdkDir, sdkStaging, retiredSdkCleanup, reporter);
        DirectoryRuntimePayload.retrying("Moving " + confStaging + " to " + gameDir.resolve(RTX_CONF),
                () -> DirectoryRuntimePayload.moveReplacing(confStaging, gameDir.resolve(RTX_CONF)),
                Thread::sleep, DirectoryRuntimePayload.RENAME_RETRY_DELAYS_MS, reporter);
    }

    /** Copies one archive entry to {@code target}, refusing it unless its size and hash match. */
    static void copyVerified(ZipFile zip, String name, ThinRuntimeSource.Entry entry, Path target)
            throws IOException {
        ZipEntry zipEntry = zip.getEntry(name);
        if (zipEntry == null || zipEntry.isDirectory()) {
            throw new ArchiveMismatchException("it has no " + name);
        }
        if (zipEntry.getSize() >= 0 && zipEntry.getSize() != entry.size()) {
            throw new ArchiveMismatchException(name + " is " + zipEntry.getSize()
                    + " bytes, the official file is " + entry.size());
        }
        Files.createDirectories(target.getParent());
        MessageDigest digest = sha256();
        long copied = 0;
        try (InputStream in = new DigestInputStream(zip.getInputStream(zipEntry), digest);
             OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE,
                     StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            byte[] chunk = new byte[1 << 16];
            for (int read = in.read(chunk); read != -1; read = in.read(chunk)) {
                copied += read;
                if (copied > entry.size()) {
                    break;
                }
                out.write(chunk, 0, read);
            }
        } catch (ZipException e) {
            Files.deleteIfExists(target);
            throw new ArchiveMismatchException(name + " cannot be read (" + e.getMessage() + ")");
        }
        String actual = HexFormat.of().formatHex(digest.digest());
        if (copied != entry.size() || !actual.equals(entry.sha256())) {
            Files.deleteIfExists(target);
            throw new ArchiveMismatchException(name + " differs from NVIDIA's official file"
                    + (copied != entry.size() ? " (size " + copied + ", expected " + entry.size() + ")" : ""));
        }
    }

    static boolean sameBytes(Path a, Path b) throws IOException {
        if (!Files.isRegularFile(b) || Files.size(a) != Files.size(b)) {
            return false;
        }
        return Arrays.equals(digest(a), digest(b));
    }

    private static byte[] digest(Path file) throws IOException {
        MessageDigest digest = sha256();
        try (InputStream in = new DigestInputStream(Files.newInputStream(file), digest)) {
            in.transferTo(OutputStream.nullOutputStream());
        }
        return digest.digest();
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String readMarker(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8).trim();
    }

    private static void deleteQuietly(Path root) {
        try {
            DirectoryRuntimePayload.deleteRecursively(root);
        } catch (IOException | RuntimeException ignored) {
            // A locked leftover is removed by the next install's staging cleanup.
        }
    }
}
