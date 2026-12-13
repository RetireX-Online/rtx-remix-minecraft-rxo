/*
 * SPDX-FileCopyrightText: Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Added for the RetireX Online (RXO) 26.3 build of RTX Remix for Minecraft (not part of NVIDIA's release).
 */
package com.nvidia.rtxremix.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * What an RXO thin jar needs from NVIDIA's official release, and how to recognise it.
 *
 * <p>The thin jar carries no NVIDIA binary. It carries this list instead: for every runtime
 * file it expects in the official release archive, the file's size and SHA-256. The player
 * downloads that archive from NVIDIA; {@link ThinRuntimeInstaller} copies the listed files out
 * of it on the player's own PC and refuses any file whose bytes differ.
 *
 * <p>The format is UTF-8 text, one record per line. Blank lines and lines that start with
 * {@code #} are ignored. {@code key=value} lines describe the release; tab-separated records
 * list the files:
 * <pre>
 * format=1
 * runtime=minecraft-rtx2-a00da12a-win64-release
 * arch=remix-sdk-win64
 * official.file=rtx-remix-renderer-0.1.1-202611060211-7d2ba9f.jar
 * official.size=1035282184
 * official.sha256=...
 * official.url=https://...
 * official.page=https://...
 * sdk&lt;TAB&gt;sha256&lt;TAB&gt;size&lt;TAB&gt;path inside native/&lt;arch&gt;/ (and inside remix-sdk/)
 * texture&lt;TAB&gt;sha256&lt;TAB&gt;size&lt;TAB&gt;name inside native/textures/ (and inside textures/)
 * </pre>
 */
public final class ThinRuntimeSource {
    static final int FORMAT = 1;

    /** The JNI bridge is built from the Apache-2.0 sources and ships in the thin jar itself. */
    static final String BRIDGE = "remixbridge.dll";

    private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");
    private static final String[] REQUIRED_KEYS = {
            "format", "runtime", "arch", "official.file", "official.size", "official.sha256",
            "official.url", "official.page"
    };

    /** One file the official archive must contain, byte for byte. */
    public record Entry(String path, long size, String sha256) {
    }

    private final Map<String, String> properties;
    private final List<Entry> sdk;
    private final List<Entry> textures;
    private final String id;

    private ThinRuntimeSource(
            Map<String, String> properties, List<Entry> sdk, List<Entry> textures, String id) {
        this.properties = properties;
        this.sdk = List.copyOf(sdk);
        this.textures = List.copyOf(textures);
        this.id = id;
    }

    public static ThinRuntimeSource read(Path file) throws IOException {
        return parse(Files.readString(file, StandardCharsets.UTF_8), file.toString());
    }

    static ThinRuntimeSource parse(String text, String origin) throws IOException {
        Map<String, String> properties = new LinkedHashMap<>();
        List<Entry> sdk = new ArrayList<>();
        List<Entry> textures = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        StringBuilder canonical = new StringBuilder();
        int lineNumber = 0;
        for (String raw : text.split("\n", -1)) {
            lineNumber++;
            String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            if (line.indexOf('\t') < 0) {
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    throw bad(origin, lineNumber, "expected key=value or a tab-separated file record");
                }
                String key = line.substring(0, eq).trim();
                if (properties.put(key, line.substring(eq + 1).trim()) != null) {
                    throw bad(origin, lineNumber, "duplicate key " + key);
                }
                continue;
            }
            String[] fields = line.split("\t", -1);
            if (fields.length != 4) {
                throw bad(origin, lineNumber, "a file record has four tab-separated fields");
            }
            String kind = fields[0];
            String sha256 = fields[1];
            String path = fields[3];
            long size;
            try {
                size = Long.parseLong(fields[2]);
            } catch (NumberFormatException e) {
                throw bad(origin, lineNumber, "size is not a number");
            }
            if (!SHA256.matcher(sha256).matches()) {
                throw bad(origin, lineNumber, "sha256 must be 64 lowercase hex digits");
            }
            if (size < 0) {
                throw bad(origin, lineNumber, "size is negative");
            }
            String refusal = pathRefusal(path, kind.equals("texture"));
            if (refusal != null) {
                throw bad(origin, lineNumber, refusal + ": " + path);
            }
            if (!seen.add(kind + "/" + path.toLowerCase(Locale.ROOT))) {
                throw bad(origin, lineNumber, "duplicate file " + path);
            }
            Entry entry = new Entry(path, size, sha256);
            switch (kind) {
                case "sdk" -> {
                    if (path.equalsIgnoreCase(BRIDGE)) {
                        throw bad(origin, lineNumber, BRIDGE + " ships in the thin jar, not in the official archive");
                    }
                    sdk.add(entry);
                }
                case "texture" -> textures.add(entry);
                default -> throw bad(origin, lineNumber, "unknown record kind " + kind);
            }
            canonical.append(kind).append('\t').append(sha256).append('\t').append(size)
                    .append('\t').append(path).append('\n');
        }
        for (String key : REQUIRED_KEYS) {
            String value = properties.get(key);
            if (value == null || value.isEmpty()) {
                throw new IOException(origin + ": missing " + key);
            }
        }
        if (!String.valueOf(FORMAT).equals(properties.get("format"))) {
            throw new IOException(origin + ": format " + properties.get("format")
                    + " is not supported (expected " + FORMAT + ")");
        }
        try {
            if (Long.parseLong(properties.get("official.size")) <= 0) {
                throw new IOException(origin + ": official.size must be positive");
            }
        } catch (NumberFormatException e) {
            throw new IOException(origin + ": official.size is not a number");
        }
        if (!SHA256.matcher(properties.get("official.sha256")).matches()) {
            throw new IOException(origin + ": official.sha256 must be 64 lowercase hex digits");
        }
        String arch = properties.get("arch");
        if (!arch.startsWith("remix-sdk-") || pathRefusal(arch, true) != null) {
            throw new IOException(origin + ": arch must name one remix-sdk-<arch> directory");
        }
        if (sdk.stream().noneMatch(e -> e.path().equals("d3d9.dll"))) {
            throw new IOException(origin + ": the list has no d3d9.dll");
        }
        canonical.insert(0, "runtime=" + properties.get("runtime") + "\narch=" + arch + "\n");
        String id = properties.get("runtime") + "|" + sha256Hex(canonical.toString());
        return new ThinRuntimeSource(properties, sdk, textures, id);
    }

    /** @return why {@code path} could escape its directory or name nothing, or null */
    static String pathRefusal(String path, boolean singleName) {
        if (path.isEmpty()) {
            return "empty path";
        }
        if (path.indexOf('\\') >= 0 || path.indexOf(':') >= 0 || path.startsWith("/")) {
            return "path must be relative and use /";
        }
        if (singleName && path.indexOf('/') >= 0) {
            return "a texture is one file name";
        }
        for (String segment : path.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                return "path has an empty, . or .. segment";
            }
        }
        return null;
    }

    private static IOException bad(String origin, int line, String message) {
        return new IOException(origin + ":" + line + ": " + message);
    }

    static String sha256Hex(String text) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Names the runtime and the exact file list; a change to either needs the archive again. */
    public String id() {
        return id;
    }

    public String runtime() {
        return properties.get("runtime");
    }

    /** The SDK directory this list fills, such as {@code remix-sdk-win64}. */
    public String arch() {
        return properties.get("arch");
    }

    public String officialFile() {
        return properties.get("official.file");
    }

    public long officialSize() {
        return Long.parseLong(properties.get("official.size"));
    }

    public String officialSha256() {
        return properties.get("official.sha256");
    }

    /** The release asset itself; opening it starts NVIDIA's download. */
    public String officialUrl() {
        return properties.get("official.url");
    }

    /** The release page the asset belongs to. */
    public String officialPage() {
        return properties.get("official.page");
    }

    public List<Entry> sdkEntries() {
        return sdk;
    }

    public List<Entry> textureEntries() {
        return textures;
    }

    public long totalBytes() {
        long total = 0;
        for (Entry e : sdk) {
            total += e.size();
        }
        for (Entry e : textures) {
            total += e.size();
        }
        return total;
    }
}
