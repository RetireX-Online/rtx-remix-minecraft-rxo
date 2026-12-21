/*
 * Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 */
package com.nvidia.rtxremix.minecraft.entity;

import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Repair the green-as-roughness export for packs retaining the original RXO v2 smoothness plane. */
final class RxoKartSmoothness {
    private record Layout(int width, int height, byte[] signature, byte[] red) {}
    private Map<String, Layout> layouts;
    private int applied;

    int applied() { return applied; }

    private static Map<String, Layout> read() {
        var result = new HashMap<String, Layout>();
        try (var source = RxoKartSmoothness.class.getResourceAsStream("/rxo-smoothness-v2.gz")) {
            if (source == null) throw new IOException("Missing v2 smoothness table");
            try (var in = new DataInputStream(new GZIPInputStream(source))) {
                int count = in.readInt(), budget = 32 * 1024 * 1024;
                if (count != 28) throw new IOException("Invalid layout count");
                for (int i=0; i<count; i++) {
                    String name = in.readUTF();
                    int w = in.readInt(), h = in.readInt();
                    if (w <= 0 || h <= 0 || w > 8192 || h > 8192 || w*h > budget)
                        throw new IOException("Invalid layout dimensions");
                    budget -= w*h;
                    byte[] signature = new byte[32], red = new byte[w*h];
                    in.readFully(signature);
                    in.readFully(red);
                    result.put(name, new Layout(w,h,signature,red));
                }
                if (in.read() != -1 || result.size() != count) throw new IOException("Invalid v2 table");
            }
            return result;
        } catch (IOException ex) {
            System.getLogger("RXO").log(System.Logger.Level.WARNING, "Using original kart materials", ex);
            return Map.of();
        }
    }

    // Match only smoothness. Recolours, new emission/metal maps and pack rebuilds are independent.
    // A future server fix or an artist's custom material must win over this fallback.
    boolean repair(String path, int width, int height, ByteBuffer rgba) {
        if (!path.startsWith("item/")) return false;
        int slash = path.indexOf('/', 5);
        if (slash <= 5) return false;
        String key;
        if (path.startsWith("item/k/")) key = path.substring(7) + "/moving";
        else if (path.startsWith("/default/", slash)) key = path.substring(5, slash) + "/paint";
        else return false;
        if (layouts == null) layouts = read();
        Layout layout = layouts.get(key);
        if (layout == null || width != layout.width || height != layout.height
                || rgba.remaining() != 4 * layout.red.length || rgba.isReadOnly()) return false;
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            byte[] row = new byte[width];
            int start = rgba.position();
            for (int y = 0; y < height; y++) {
                int offset = start + y * width * 4;
                for (int x = 0; x < width; x++) row[x] = rgba.get(offset + x * 4);
                digest.update(row);
            }
            if (!MessageDigest.isEqual(digest.digest(), layout.signature)) return false;
        } catch (NoSuchAlgorithmException unavailable) {
            return false;
        }
        int start = rgba.position();
        for (int i=0; i<layout.red.length; i++) rgba.put(start + i*4, layout.red[i]);
        applied++;
        return true;
    }
}
