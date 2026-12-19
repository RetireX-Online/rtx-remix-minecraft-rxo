/*
 * SPDX-FileCopyrightText: Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Added for the RetireX Online (RXO) 26.3 build of RTX Remix for Minecraft (not part of NVIDIA's release).
 */
package com.nvidia.rtxremix.minecraft.entity;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/** RXO kart-v2. Evaluate once per rigid part. Retain only the tables below the paint tiles. */
final class RxoKartSheet {
    record Spec(String name, int kid, float sigma, String sha256) {}
    static final List<Spec> SPECS = List.of(
        new Spec("bogubkart", 0, 0.49516981840133667f, "b6e91609660f5a947d5cbe47cd16c52a2b92c503e49a79cde64c99a3c52d0e6a"),
        new Spec("nexus", 1, 0.6130267977714539f, "cc9c4eb58d1dfa2951d8e02b8cd78aa61e7dc30abc922b92fee377ab7bb02efb"),
        new Spec("gospel", 2, 0.4884553551673889f, "c550c4ba94a1fdbf02e954bd579264019eaea0d004fe5402f4769dd446bc2389"),
        new Spec("falcon", 3, 0.9854077696800232f, "b0446b96a9f669a73861a5154d174d78233f38de7fe59c836678d57fbcc3deee"),
        new Spec("cobra", 4, 0.9082322120666504f, "82a62962ba928c499ee79f6fb1816b16b14c0f285426cf9b636be0735aea0443"),
        new Spec("sirius", 5, 0.7637676000595093f, "4b766e34f068503b1296c87309430f66a700f7b1c9669967d89cba9c51e17ea3"),
        new Spec("vega", 6, 0.9770638346672058f, "a19c604b36a6d7f9468a1ed5662f7227121ecf6ebb8a676425f0f9220fed57ff"),
        new Spec("solo", 7, 0.9619238376617432f, "7e74bc2754cc39bfb9d0f81b4f2a1e5f5799a8e01b0b68fda0066eb4c3d6803b"),
        new Spec("flash", 8, 0.8245616555213928f, "45dd7c60be597a0048018d452d4ce8c043cc7bd80a55cb9f8583b9c361c32f0e"),
        new Spec("velvet", 9, 0.7234706282615662f, "ad4f1194f11e17fe5bfbc8158e42022bc900d36fa2370351c0fe60eb684e420f"),
        new Spec("colossus", 10, 0.7142602801322937f, "a29701cb878bf528ecf8be325b2cb47607c7fbae0c85faa18091f79ade14c340"),
        new Spec("odyssey", 11, 0.7400098443031311f, "d7b7f94d179537ba75685936c6d3cc09848ed4da35c61f19933c2e94c71a3531"),
        new Spec("arcrix", 12, 0.742436408996582f, "903cf0fb86eff9baae3b1d3a5da828bb767ff9af0d24d6c000d0d0d268d0bec4"),
        new Spec("razr", 13, 0.827210009098053f, "88120624ec9054b9be8e21b00f6fedee6015d9b87d1e347567699a30ef50be03"));

    final int width, height, header, columns, tileWidth, tileHeight;
    final float sigma;
    private final int[] pixels;

    RxoKartSheet(Spec spec, byte[] data) throws IOException {
        // Never trust arbitrary server/resource pack tables or image dimensions.
        try {
            if (!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data)).equals(spec.sha256()))
                throw new IOException("Unknown kart sheet: " + spec.name());
        } catch (NoSuchAlgorithmException ex) { throw new IOException(ex); }
        // Use the game's own image path for the protected JE pack.
        try (NativeImage img = NativeImage.read(data)) {
            width = img.getWidth();
            height = img.getHeight();
            sigma = spec.sigma();
            int y = 0;
            while (y < height && (img.getPixel(0, y) != 0xff524b48 || (img.getPixel(1, y) & 0xffffff) != 2
                || (img.getPixel(2, y) & 0xffffff) != spec.kid() || (img.getPixel(3, y) & 0xffffff) != width)) y++;
            if (y == height) throw new IOException("Missing kart header");
            header = y;
            pixels = new int[width * (height-header)];
            for (int i=0; i<pixels.length; i++) pixels[i] = img.getPixel(i%width, header+i/width);
        }
        columns = raw(this, 4, header);
        tileWidth = raw(this, 5, header);
        tileHeight = raw(this, 6, header);
    }

    int record(int x, int y) {
        if (x < 0 || x + 35 > width || y < header || y >= height || raw(this, x, y) != 0x524b32
            || raw(this, x + 1, y) != ((x << 12) | (y - header))) return -1;
        return raw(this, x + 2, y) & 0xfff;
    }

    record Pose(float[] rotation, float[] offset) {}
    // Float mirror of the gateway's GpuKartShaderMirror. The display already carries the root
    // orientation, so the lossy SNORM normal reconstruction in the vanilla GLSL is unnecessary.
    Pose pose(int info, int w, float time) {
        RxoKartSheet a = this;
        int hx = 0, hy = header, lay = (info >>> 8) & 15, bone = info & 255;
        int dw = raw(a, hx + 3, hy);
        int[] dp = at(hx, hy, dw, 10);
        int dir = raw(a, dp[0], dp[1]) + bone * 16;
        float[] D;
        float[] delta = {0, 0, 0};
        if (lay == 0) {
            float sp = field(w, 0, 12) - 2048;
            float deg = 360f * fract(sp * fract(time * 16f) + field(w, 12, 12) / 4096f);
            D = rx(-deg);
        } else if (lay == 1) {
            float sp = signed(field(w, 0, 9), 9);
            float theta = 360f * fract(sp * fract(time * 96f) + field(w, 9, 5) / 32f);
            float steer = signed(field(w, 14, 6), 6) / 31f, pitch = 3.5f * signed(field(w, 20, 4), 4);
            D = mul(mul(rx(-pitch), ry(-30f * steer)), rx(-theta));
        } else if (lay == 2) {
            float aa = signed(field(w, 0, 7), 7) / 63f, b = signed(field(w, 7, 7), 7) / 63f;
            float tau = window(time * 24000f - field(w, 14, 6));
            float s = tau < 0 ? aa : b + (aa - b) * (float) Math.pow(2, tau * (float) -1.110135902115636);
            float[] L = new float[9];
            for (int k = 0; k < 9; k++) L[k] = fix(a, hx, hy, dw, dir + 1 + k, 1f / 2097152f);
            D = mul(mul(L, rz(-82f * s)), tr(L));
        } else if (lay == 3 || lay == 4) {
            boolean eye = lay == 4;
            int st = eye ? field(w, 8, 2) : field(w, 0, 2), t0 = eye ? field(w, 10, 6) : field(w, 2, 6), sub = eye ? field(w, 22, 2) : field(w, 20, 2);
            int[] o = at(hx, hy, dw, dir + 10), na = at(hx, hy, dw, dir + 11), nb = at(hx, hy, dw, dir + 13);
            int origin = raw(a, o[0], o[1]), nA = raw(a, na[0], na[1]), nB = raw(a, nb[0], nb[1]);
            float lenA = fix(a, hx, hy, dw, dir + 12, 1f / 65536f), lenB = fix(a, hx, hy, dw, dir + 14, 1f / 65536f);
            float clipT = Math.max(0f, window(time * 24000f - t0) + sub * 0.25f) * 0.05f;
            float[][] dd;
            if (st == 1 || st == 3) dd = table(a, hx, hy, dw, origin, nA - 1, lenA, st == 3 ? lenA : clipT);
            else if (st == 2) dd = table(a, hx, hy, dw, origin + nA * 12, nB - 1, lenB, clipT);
            else if (eye) dd = table(a, hx, hy, dw, origin + (nA + nB) * 12, 0, 0, 0);
            else dd = new float[][]{{1, 0, 0, 0, 1, 0, 0, 0, 1}, {0, 0, 0}};
            D = dd[0]; delta = dd[1];
        } else if (lay == 5) {
            float Td = fix(a, hx, hy, dw, 8, 1f / 65536f), Tb = fix(a, hx, hy, dw, 9, 1f / 65536f);
            float tau = Math.max(0f, window(time * 24000f - field(w, 12, 6))) * 0.05f;
            float[] db = integrators(field(w, 0, 6) / 63f, field(w, 6, 6) / 63f, field(w, 18, 1) != 0, field(w, 19, 1) != 0, tau, Td, Tb);
            int[] o = at(hx, hy, dw, dir + 10);
            float[][] dd = table(a, hx, hy, dw, raw(a, o[0], o[1]), 120, 2f, Math.max(0f, Math.min(2f, db[0] + db[1])));
            D = dd[0]; delta = dd[1];
        } else if (lay == 6 || lay == 7) {
            int[] o = at(hx, hy, dw, dir + 10), nn = at(hx, hy, dw, dir + 11);
            float len = fix(a, hx, hy, dw, dir + 12, 1f / 65536f);
            float[][] dd = table(a, hx, hy, dw, raw(a, o[0], o[1]), raw(a, nn[0], nn[1]) - 1, len, field(w, 20, 4) / 15f);
            float[] wheel;
            if (lay == 6) {
                float sp = signed(field(w, 0, 10), 10);
                wheel = rx(-360f * fract(sp * fract(time * 48f) + field(w, 10, 10) / 1024f));
            } else {
                float sp = signed(field(w, 0, 9), 9);
                float theta = 360f * fract(sp * fract(time * 96f) + field(w, 9, 5) / 32f), steer = signed(field(w, 14, 6), 6) / 31f;
                wheel = mul(ry(-30f * steer), rx(-theta));
            }
            D = mul(dd[0], wheel); delta = dd[1];
        } else { return null; }
        float det = D[0] * (D[4] * D[8] - D[5] * D[7]) - D[1] * (D[3] * D[8] - D[5] * D[6]) + D[2] * (D[3] * D[7] - D[4] * D[6]);
        if (Math.abs(det) < 1e-7f) { return null; }
        return new Pose(D, delta);
    }

    static int field(int w, int at, int bits) { return (w >>> at) & ((1 << bits) - 1); }
    static int signed(int v, int bits) { int h = 1 << (bits - 1); return v >= h ? v - (h << 1) : v; }
    static float fract(float x) { return x - (float) Math.floor(x); }
    static float window(float d) { float x = d + 16f; return x - 64f * (float) Math.floor(x / 64f) - 16f; }
    static int raw(RxoKartSheet a, int x, int y) { return a.pixels[(y - a.header) * a.width + x] & 0xffffff; }
    static int sint(RxoKartSheet a, int x, int y) { return signed(raw(a, x, y), 24); }
    static int[] at(int hx, int hy, int dw, int i) { return new int[]{hx + i % dw, hy + i / dw}; }
    static float fix(RxoKartSheet a, int hx, int hy, int dw, int i, float s) { int[] p = at(hx, hy, dw, i); return sint(a, p[0], p[1]) * s; }

    /** Row-major 3x3 helpers (float). */
    static float[] mul(float[] a, float[] b) {
        float[] r = new float[9];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) r[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
        return r;
    }
    static float[] tr(float[] a) { return new float[]{a[0], a[3], a[6], a[1], a[4], a[7], a[2], a[5], a[8]}; }
    static float[] rx(float deg) { float a = (float) Math.toRadians(deg), c = (float) Math.cos(a), s = (float) Math.sin(a); return new float[]{1, 0, 0, 0, c, -s, 0, s, c}; }
    static float[] ry(float deg) { float a = (float) Math.toRadians(deg), c = (float) Math.cos(a), s = (float) Math.sin(a); return new float[]{c, 0, s, 0, 1, 0, -s, 0, c}; }
    static float[] rz(float deg) { float a = (float) Math.toRadians(deg), c = (float) Math.cos(a), s = (float) Math.sin(a); return new float[]{c, -s, 0, s, c, 0, 0, 0, 1}; }

    /** rxoKartTable: {D (row-major 9, 2^-19), delta (3)} at x. */
    static float[][] table(RxoKartSheet a, int hx, int hy, int dw, int origin, int last, float len, float x) {
        float xs = Math.max(0f, Math.min(len, x)) * 60f;
        int k = Math.max(0, Math.min((int) Math.floor(xs), Math.max(last - 1, 0)));
        float f = last > 0 ? xs - k : 0f;
        int ia = origin + k * 12, ib = origin + Math.min(k + 1, last) * 12;
        float[] D = new float[9], d = new float[3];
        for (int i = 0; i < 9; i++) D[i] = fix(a, hx, hy, dw, ia + i, 1f / 524288f) * (1 - f) + fix(a, hx, hy, dw, ib + i, 1f / 524288f) * f;
        for (int i = 0; i < 3; i++) { float p = fix(a, hx, hy, dw, ia + 9 + i, 1f / 65536f), q = fix(a, hx, hy, dw, ib + 9 + i, 1f / 65536f); d[i] = p + (q - p) * f; }
        return new float[][]{D, d};
    }

    /** rxoIntegrators in float (3.6 closed form). */
    static float[] integrators(float d0, float b0, boolean wd, boolean wb, float tau, float Td, float Tb) {
        float d, b;
        if (wb) {
            d = Math.min(1f, d0 + tau / Td);
            float td = Math.max(0f, (0.999f - d0) * Td);
            b = tau < td ? Math.max(0f, b0 - tau / Tb) : Math.min(1f, Math.max(0f, b0 - td / Tb) + (tau - td) / Tb);
        } else if (wd) {
            d = Math.min(1f, d0 + tau / Td);
            b = Math.max(0f, b0 - tau / Tb);
        } else {
            b = Math.max(0f, b0 - tau / Tb);
            float tb = Math.max(0f, (b0 - 0.001f) * Tb);
            float peak = Math.min(1f, d0 + Math.min(tau, tb) / Td);
            d = tau <= tb ? peak : Math.max(0f, peak - (tau - tb) / Td);
        }
        return new float[]{d, b};
    }
}
