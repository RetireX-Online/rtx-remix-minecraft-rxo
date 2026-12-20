/*
 * Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 */
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.GZIPOutputStream;
import javax.imageio.ImageIO;

/**
 * java tools/rxo/PackKartSmoothness.java legacy/textures/item corrected/textures/item out.gz
 * Both inputs are mapped JE sidecars. The corrected exporter uses BE MERS blue
 * for roughness and rounds 255 * (1 - sqrt(roughness / 255)) for LabPBR red.
 * Only one smoothness channel per layout is stored. No albedo, rigs or animations.
 */
class PackKartSmoothness {
    record Entry(String key, int width, int height, byte[] signature, byte[] red) {}
    public static void main(String[] args) throws Exception {
        Path old = Path.of(args[0]), updated = Path.of(args[1]);
        var entries = new TreeMap<String,Entry>();
        int files = 0;
        try (var paths = Files.walk(updated)) {
            for (Path p : paths.filter(path -> path.toString().endsWith("_s.png")).sorted().toList()) {
                Path rel = updated.relativize(p);
                boolean moving = rel.getName(0).toString().equals("k");
                String key = moving ? rel.getFileName().toString().replace("_s.png","") + "/moving"
                                    : rel.getName(0) + "/paint";
                var a = ImageIO.read(old.resolve(rel).toFile());
                var b = ImageIO.read(p.toFile());
                int w = a.getWidth(), h = a.getHeight();
                if (w != b.getWidth() || h != b.getHeight()) throw new IOException(rel.toString());
                var digest = MessageDigest.getInstance("SHA-256");
                byte[] red = new byte[w*h];
                for (int y=0, n=0; y<h; y++) for (int x=0; x<w; x++,n++) {
                    int src = a.getRGB(x,y), dst = b.getRGB(x,y);
                    if (((src ^ dst) & 0xff00ffff) != 0) throw new IOException("Unexpected channel change " + rel);
                    digest.update((byte)(src >> 16));
                    digest.update((byte)(src >> 8));
                    digest.update((byte)src);
                    digest.update((byte)(src >>> 24));
                    red[n] = (byte)(dst >> 16);
                }
                var e = new Entry(key, w, h, digest.digest(), red);
                Entry prev = entries.putIfAbsent(key, e);
                if (prev != null && (!Arrays.equals(prev.red, red) || !Arrays.equals(prev.signature, e.signature)))
                    throw new IOException("Paint layout differs " + rel);
                files++;
            }
        }
        if (files != 249 || entries.size() != 28) throw new IOException("Incomplete v2 set");
        try (var out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(Path.of(args[2]))))) {
            out.writeInt(entries.size());
            for (var e : entries.values()) {
                out.writeUTF(e.key);
                out.writeInt(e.width);
                out.writeInt(e.height);
                out.write(e.signature);
                out.write(e.red);
            }
        }
        System.out.println(files + " sidecars verified, " + entries.size() + " distinct layouts");
    }
}
