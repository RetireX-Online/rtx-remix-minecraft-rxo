/*
 * SPDX-FileCopyrightText: Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Added for the RetireX Online (RXO) 26.3 build of RTX Remix for Minecraft (not part of NVIDIA's release).
 */
package com.nvidia.rtxremix.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThinRuntimeInstallerTest {
    private static final Executor INLINE_CLEANUP = Runnable::run;
    private static final String ARCH = "remix-sdk-win64";
    private static final byte[] D3D9 = "official d3d9 bytes".getBytes(StandardCharsets.UTF_8);
    private static final byte[] NESTED = "official usd plugin".getBytes(StandardCharsets.UTF_8);
    private static final byte[] TEXTURE = "official sky texture".getBytes(StandardCharsets.UTF_8);
    private static final byte[] BRIDGE_V1 = "rxo bridge v1".getBytes(StandardCharsets.UTF_8);
    private static final byte[] BRIDGE_V2 = "rxo bridge v2".getBytes(StandardCharsets.UTF_8);
    private static final byte[] CONF = "rtx.someOption = True\n".getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path tmp;

    /** Hands out archives in order and records how often it was asked. */
    private static final class Locator implements ThinRuntimeInstaller.ArchiveLocator {
        final Deque<Path> archives = new ArrayDeque<>();
        final List<String> rejections = new ArrayList<>();
        int asked;
        boolean retry;

        Locator(Path... archives) {
            this.archives.addAll(List.of(archives));
        }

        @Override
        public Path locate(ThinRuntimeSource source) {
            asked++;
            return archives.poll();
        }

        @Override
        public boolean retryAfterRejection(ThinRuntimeSource source, Path archive, String reason) {
            rejections.add(reason);
            return retry;
        }
    }

    private static final ThinRuntimeInstaller.ArchiveLocator NEVER = source -> {
        throw new AssertionError("the official archive must not be needed");
    };

    @Test
    void installsTheVerifiedRuntimeFromTheOfficialArchive() throws IOException {
        Path nativeRoot = thinJar(BRIDGE_V1);
        Path game = Files.createDirectories(tmp.resolve("game"));
        Locator locator = new Locator(officialArchive(Map.of()));

        ThinRuntimeInstaller.Outcome outcome = install(nativeRoot, game, "1", locator);

        assertEquals(ThinRuntimeInstaller.Outcome.INSTALLED, outcome);
        assertArrayEquals(D3D9, Files.readAllBytes(game.resolve("remix-sdk/d3d9.dll")));
        assertArrayEquals(NESTED, Files.readAllBytes(game.resolve("remix-sdk/usd/plugInfo.json")));
        assertArrayEquals(BRIDGE_V1, Files.readAllBytes(game.resolve("remix-sdk/remixbridge.dll")));
        assertArrayEquals(TEXTURE, Files.readAllBytes(game.resolve("textures/sky.dds")));
        assertArrayEquals(CONF, Files.readAllBytes(game.resolve("rtx.conf")));
        assertTrue(Files.isRegularFile(game.resolve("rtx-remix/mods/minecraft-logic/confs/water.conf")));
        assertEquals("1|" + ARCH, Files.readString(game.resolve(".rtx-remix-version")));
        assertTrue(Files.isRegularFile(game.resolve(".rxo-runtime-source")));
        assertFalse(Files.exists(game.resolve("remix-sdk.staging")));
        assertFalse(Files.exists(game.resolve("rtx.conf.staging")));
        assertFalse(Files.exists(game.resolve("remix-sdk/unlisted.dll")),
                "only the listed files come out of the archive");
        assertFalse(Files.exists(game.resolve("remix-sdk/remixbridge.pdb")));
    }

    @Test
    void aLaterLaunchNeedsNoArchive() throws IOException {
        Path nativeRoot = thinJar(BRIDGE_V1);
        Path game = Files.createDirectories(tmp.resolve("game"));
        install(nativeRoot, game, "1", new Locator(officialArchive(Map.of())));

        assertEquals(ThinRuntimeInstaller.Outcome.CURRENT, install(nativeRoot, game, "1", NEVER));
    }

    @Test
    void aNewThinJarKeepsTheRuntimeAndReplacesItsOwnFiles() throws IOException {
        Path game = Files.createDirectories(tmp.resolve("game"));
        install(thinJar(BRIDGE_V1), game, "1", new Locator(officialArchive(Map.of())));
        Files.writeString(game.resolve("rtx.conf"), "edited by hand\n");

        Path newer = thinJar(BRIDGE_V2);
        assertEquals(ThinRuntimeInstaller.Outcome.REFRESHED, install(newer, game, "2", NEVER));

        assertArrayEquals(BRIDGE_V2, Files.readAllBytes(game.resolve("remix-sdk/remixbridge.dll")));
        assertArrayEquals(CONF, Files.readAllBytes(game.resolve("rtx.conf")), "rtx.conf is mod-owned");
        assertArrayEquals(D3D9, Files.readAllBytes(game.resolve("remix-sdk/d3d9.dll")));
        assertEquals("2|" + ARCH, Files.readString(game.resolve(".rtx-remix-version")));
    }

    @Test
    void aTamperedArchiveIsRefusedAndNothingLiveChanges() throws IOException {
        Path nativeRoot = thinJar(BRIDGE_V1);
        Path game = Files.createDirectories(tmp.resolve("game"));
        Path tampered = officialArchive(Map.of("native/" + ARCH + "/usd/plugInfo.json",
                "patched usd plugin!".getBytes(StandardCharsets.UTF_8)));
        Locator locator = new Locator(tampered);

        assertEquals(ThinRuntimeInstaller.Outcome.REJECTED_ARCHIVE, install(nativeRoot, game, "1", locator));

        assertEquals(1, locator.rejections.size());
        assertTrue(locator.rejections.get(0).contains("usd/plugInfo.json"), locator.rejections.get(0));
        assertFalse(Files.exists(game.resolve("remix-sdk")));
        assertFalse(Files.exists(game.resolve("remix-sdk.staging")));
        assertFalse(Files.exists(game.resolve(".rxo-runtime-source")));
        assertFalse(Files.exists(game.resolve(".rtx-remix-version")));
        assertFalse(Files.exists(game.resolve("textures/sky.dds")));
    }

    @Test
    void aTamperedTextureIsRefusedBeforeAnyTextureMovesIn() throws IOException {
        Path game = Files.createDirectories(tmp.resolve("game"));
        Files.createDirectories(game.resolve("textures"));
        Files.writeString(game.resolve("textures/sky.dds"), "a texture the player already had");
        Locator locator = new Locator(officialArchive(Map.of("native/textures/sky.dds",
                "other sky texture!!!".getBytes(StandardCharsets.UTF_8))));

        assertEquals(ThinRuntimeInstaller.Outcome.REJECTED_ARCHIVE,
                install(thinJar(BRIDGE_V1), game, "1", locator));

        assertEquals("a texture the player already had", Files.readString(game.resolve("textures/sky.dds")));
        assertFalse(Files.exists(game.resolve("textures/sky.dds.staging")));
    }

    @Test
    void anArchiveMissingAFileIsRefused() throws IOException {
        Path game = Files.createDirectories(tmp.resolve("game"));
        Map<String, byte[]> without = new LinkedHashMap<>();
        without.put("native/" + ARCH + "/d3d9.dll", null);
        Locator locator = new Locator(officialArchive(without));

        assertEquals(ThinRuntimeInstaller.Outcome.REJECTED_ARCHIVE,
                install(thinJar(BRIDGE_V1), game, "1", locator));
        assertTrue(locator.rejections.get(0).contains("d3d9.dll"));
    }

    @Test
    void aFileThatIsNotAJarIsRefused() throws IOException {
        Path game = Files.createDirectories(tmp.resolve("game"));
        Path notAJar = Files.writeString(tmp.resolve("rtx-remix-renderer-0.1.1.jar"), "not a zip");
        Locator locator = new Locator(notAJar);

        assertEquals(ThinRuntimeInstaller.Outcome.REJECTED_ARCHIVE,
                install(thinJar(BRIDGE_V1), game, "1", locator));
        assertFalse(Files.exists(game.resolve("remix-sdk")));
    }

    @Test
    void aRefusalCanBeFollowedByTheRightFile() throws IOException {
        Path game = Files.createDirectories(tmp.resolve("game"));
        Path tampered = officialArchive(Map.of("native/" + ARCH + "/d3d9.dll",
                "tampered d3d9 bytes".getBytes(StandardCharsets.UTF_8)));
        Path good = officialArchive(Map.of());
        Locator locator = new Locator(tampered, good);
        locator.retry = true;

        assertEquals(ThinRuntimeInstaller.Outcome.INSTALLED, install(thinJar(BRIDGE_V1), game, "1", locator));
        assertEquals(2, locator.asked);
        assertArrayEquals(D3D9, Files.readAllBytes(game.resolve("remix-sdk/d3d9.dll")));
    }

    @Test
    void withoutTheArchiveNothingChanges() throws IOException {
        Path game = Files.createDirectories(tmp.resolve("game"));
        Locator locator = new Locator();

        assertEquals(ThinRuntimeInstaller.Outcome.NO_OFFICIAL_ARCHIVE,
                install(thinJar(BRIDGE_V1), game, "1", locator));
        assertEquals(1, locator.asked);
        try (Stream<Path> left = Files.list(game)) {
            assertEquals(List.of(), left.toList());
        }
    }

    @Test
    void aMissingRuntimeFileNeedsTheArchiveAgain() throws IOException {
        Path nativeRoot = thinJar(BRIDGE_V1);
        Path game = Files.createDirectories(tmp.resolve("game"));
        install(nativeRoot, game, "1", new Locator(officialArchive(Map.of())));
        Files.delete(game.resolve("remix-sdk/usd/plugInfo.json"));
        Locator locator = new Locator(officialArchive(Map.of()));

        assertEquals(ThinRuntimeInstaller.Outcome.INSTALLED, install(nativeRoot, game, "1", locator));
        assertEquals(1, locator.asked);
        assertArrayEquals(NESTED, Files.readAllBytes(game.resolve("remix-sdk/usd/plugInfo.json")));
    }

    @Test
    void aChangedFileListNeedsTheArchiveAgain() throws IOException {
        Path game = Files.createDirectories(tmp.resolve("game"));
        install(thinJar(BRIDGE_V1), game, "1", new Locator(officialArchive(Map.of())));

        Path otherList = thinJar(BRIDGE_V1, "other-runtime-release");
        Locator locator = new Locator();
        assertEquals(ThinRuntimeInstaller.Outcome.NO_OFFICIAL_ARCHIVE, install(otherList, game, "1", locator));
        assertEquals(1, locator.asked);
        assertArrayEquals(D3D9, Files.readAllBytes(game.resolve("remix-sdk/d3d9.dll")),
                "a launch that finds no archive leaves the earlier runtime alone");
    }

    @Test
    void anOlderFullInstallIsReplacedThroughStaging() throws IOException {
        Path game = Files.createDirectories(tmp.resolve("game"));
        Files.createDirectories(game.resolve("remix-sdk"));
        Files.writeString(game.resolve("remix-sdk/d3d9.dll"), "some other runtime");
        Files.writeString(game.resolve("remix-sdk/leftover.dll"), "from the full jar");

        assertEquals(ThinRuntimeInstaller.Outcome.INSTALLED,
                install(thinJar(BRIDGE_V1), game, "1", new Locator(officialArchive(Map.of()))));

        assertArrayEquals(D3D9, Files.readAllBytes(game.resolve("remix-sdk/d3d9.dll")));
        assertFalse(Files.exists(game.resolve("remix-sdk/leftover.dll")));
        try (Stream<Path> left = Files.list(game)) {
            assertTrue(left.noneMatch(p -> p.getFileName().toString().startsWith("remix-sdk.old-")));
        }
    }

    @Test
    void aListForAnotherArchitectureFailsLoudly() throws IOException {
        Path game = Files.createDirectories(tmp.resolve("game"));
        IOException e = assertThrows(IOException.class, () -> ThinRuntimeInstaller.install(
                thinJar(BRIDGE_V1), game, "1", "remix-sdk-arm64", history(), DirectoryRuntimePayload.Reporter.NONE,
                NEVER, INLINE_CLEANUP));
        assertTrue(e.getMessage().contains("remix-sdk-arm64"));
    }

    @Test
    void theListRefusesPathsThatLeaveTheirFolder() {
        for (String bad : List.of("../d3d9.dll", "usd/../../x.dll", "C:/x.dll", "usd\\x.dll", "/abs.dll", "a//b")) {
            IOException e = assertThrows(IOException.class,
                    () -> ThinRuntimeSource.parse(sourceText("rt", Map.of(bad, D3D9, "d3d9.dll", D3D9), Map.of()), "test"),
                    bad);
            assertTrue(e.getMessage().contains("test:"), e.getMessage());
        }
    }

    @Test
    void theListRefusesTheBridgeAndBadRecords() {
        assertThrows(IOException.class, () -> ThinRuntimeSource.parse(
                sourceText("rt", Map.of("d3d9.dll", D3D9, "remixbridge.dll", BRIDGE_V1), Map.of()), "test"));
        assertThrows(IOException.class, () -> ThinRuntimeSource.parse(
                sourceText("rt", Map.of("other.dll", D3D9), Map.of()), "test"), "d3d9.dll is required");
        String good = sourceText("rt", Map.of("d3d9.dll", D3D9), Map.of());
        assertThrows(IOException.class, () -> ThinRuntimeSource.parse(
                good.replace("format=1", "format=2"), "test"));
        assertThrows(IOException.class, () -> ThinRuntimeSource.parse(
                good.replace("official.url=", "official.nothing="), "test"));
        assertThrows(IOException.class, () -> ThinRuntimeSource.parse(
                good + "sdk\tABC\t1\tx.dll\n", "test"));
        assertThrows(IOException.class, () -> ThinRuntimeSource.parse(
                good + "texture\t" + sha256(TEXTURE) + "\t1\tsub/x.dds\n", "test"));
    }

    @Test
    void theListIdFollowsTheFilesNotTheComments() throws IOException {
        String text = sourceText("rt", Map.of("d3d9.dll", D3D9), Map.of());
        String id = ThinRuntimeSource.parse(text, "a").id();
        assertEquals(id, ThinRuntimeSource.parse("# a comment\n" + text.replace("\n", "\r\n"), "b").id());
        String changed = sourceText("rt", Map.of("d3d9.dll", NESTED), Map.of());
        assertFalse(id.equals(ThinRuntimeSource.parse(changed, "c").id()));
    }

    // ---- fixtures ----

    private ThinRuntimeInstaller.Outcome install(
            Path nativeRoot, Path game, String version, ThinRuntimeInstaller.ArchiveLocator locator)
            throws IOException {
        return ThinRuntimeInstaller.install(nativeRoot, game, version, ARCH, history(),
                DirectoryRuntimePayload.Reporter.NONE, locator, INLINE_CLEANUP);
    }

    private Path thinJar(byte[] bridge) throws IOException {
        return thinJar(bridge, "minecraft-rtx2-test-win64-release");
    }

    /** A thin jar's native/ folder: our bridge, conf, conf payload and the runtime list. */
    private Path thinJar(byte[] bridge, String runtime) throws IOException {
        Path root = Files.createDirectories(tmp.resolve("thin-" + System.nanoTime()).resolve("native"));
        Files.createDirectories(root.resolve(ARCH));
        Files.write(root.resolve(ARCH).resolve("remixbridge.dll"), bridge);
        Files.write(root.resolve("rtx.conf"), CONF);
        Path water = root.resolve("rtx-remix/mods/minecraft-logic/confs/water.conf");
        Files.createDirectories(water.getParent());
        Files.writeString(water, "water = 1\n");
        Map<String, byte[]> sdk = new LinkedHashMap<>();
        sdk.put("d3d9.dll", D3D9);
        sdk.put("usd/plugInfo.json", NESTED);
        Files.writeString(root.resolve(ThinRuntimeInstaller.SOURCE_FILE),
                sourceText(runtime, sdk, Map.of("sky.dds", TEXTURE)));
        return root;
    }

    /**
     * NVIDIA's release as the tests see it: the listed files, plus an unlisted DLL and their own
     * bridge build, which must not be copied. {@code overrides} replaces an entry's bytes, or
     * drops it when the value is null.
     */
    private Path officialArchive(Map<String, byte[]> overrides) throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("native/" + ARCH + "/d3d9.dll", D3D9);
        entries.put("native/" + ARCH + "/usd/plugInfo.json", NESTED);
        entries.put("native/" + ARCH + "/unlisted.dll", "not in the list".getBytes(StandardCharsets.UTF_8));
        entries.put("native/" + ARCH + "/remixbridge.dll", "nvidia's own bridge build".getBytes(StandardCharsets.UTF_8));
        entries.put("native/" + ARCH + "/remixbridge.pdb", "symbols".getBytes(StandardCharsets.UTF_8));
        entries.put("native/textures/sky.dds", TEXTURE);
        entries.put("fabric.mod.json", "{}".getBytes(StandardCharsets.UTF_8));
        for (Map.Entry<String, byte[]> o : overrides.entrySet()) {
            if (o.getValue() == null) {
                entries.remove(o.getKey());
            } else {
                entries.put(o.getKey(), o.getValue());
            }
        }
        Path jar = tmp.resolve("official-" + System.nanoTime() + ".jar");
        try (OutputStream file = Files.newOutputStream(jar); ZipOutputStream zip = new ZipOutputStream(file)) {
            for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(e.getKey()));
                zip.write(e.getValue());
                zip.closeEntry();
            }
        }
        return jar;
    }

    private static String sourceText(String runtime, Map<String, byte[]> sdk, Map<String, byte[]> textures) {
        StringBuilder text = new StringBuilder()
                .append("format=1\n")
                .append("runtime=").append(runtime).append('\n')
                .append("arch=").append(ARCH).append('\n')
                .append("official.file=rtx-remix-renderer-test.jar\n")
                .append("official.size=123\n")
                .append("official.sha256=").append("0".repeat(64)).append('\n')
                .append("official.url=https://example.invalid/official.jar\n")
                .append("official.page=https://example.invalid/release\n");
        sdk.forEach((path, bytes) -> text.append("sdk\t").append(sha256(bytes)).append('\t')
                .append(bytes.length).append('\t').append(path).append('\n'));
        textures.forEach((path, bytes) -> text.append("texture\t").append(sha256(bytes)).append('\t')
                .append(bytes.length).append('\t').append(path).append('\n'));
        return text.toString();
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static ShippedPayloadHistory history() {
        try {
            return ShippedPayloadHistory.parse(List.of());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
