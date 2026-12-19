/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright (c) 2026 RetireX Online (RXO)
 * RetireX Online (RXO) addition, 2026-12-13. Apache-2.0, like the rest of this mod's code.
 *
 * Keeps the parallel LabPBR layers of a huge runtime-stitched entity atlas (a server pack's item atlas reaches
 * 16384x8192 and more) from costing gigabytes of video memory:
 *  - a roughness or metallic layer whose texels are all (nearly) one value is replaced by the material constant,
 *    because it carries no information but costs w*h bytes plus mips;
 *  - the emissive layer is uploaded at a reduced size when the atlas is larger than EMISSIVE_MAX_DIM. Texture
 *    coordinates are normalised, so a smaller emissive texture maps onto the same sprites.
 * On an RTX 3070 (8 GB) a 16384x16384 item atlas with these layers at full size led to a GPU device loss.
 */
package com.nvidia.rtxremix.minecraft.entity;

final class AtlasLayerBudget {
    private AtlasLayerBudget() {}

    /** Largest emissive layer side uploaded for an atlas; larger atlases get a box-filtered emissive layer. */
    static final int EMISSIVE_MAX_DIM = 8192;
    static final int ROUGHNESS_MAX_DIM = 4096;
    /** Largest spread (max - min) of an 8-bit layer still treated as one constant value. */
    static final int UNIFORM_TOLERANCE = 3;

    /** The value a layer can be replaced with (0..255), or -1 when its texels differ by more than the tolerance. */
    static int nearUniformValue(byte[] layer, int tolerance) {
        if (layer == null || layer.length == 0) {
            return -1;
        }
        int min = 255;
        int max = 0;
        long sum = 0;
        for (byte b : layer) {
            int v = b & 0xff;
            if (v < min) min = v;
            if (v > max) max = v;
            sum += v;
        }
        if (max - min > tolerance) {
            return -1;
        }
        return (int) Math.round((double) sum / layer.length);
    }

    /** Power-of-two divisor that brings the larger side of w x h to at most maxDim (1 = keep). */
    static int downscaleFactor(int w, int h, int maxDim) {
        int f = 1;
        while (Math.max(w, h) / f > maxDim && f < 64) {
            f *= 2;
        }
        return f;
    }

    /** Average in linear roughness space, after atlas gutters have been filled. */
    static byte[] downscaleR8(byte[] src, int w, int h, int f) {
        if (f == 1) return src;
        int dw = (w + f - 1) / f;
        byte[] dst = new byte[dw * ((h + f - 1) / f)];
        int i = 0;
        for (int y=0; y<h; y+=f) for (int x=0; x<w; x+=f) {
            int x1=Math.min(w,x+f), y1=Math.min(h,y+f);
            int sum=0, count=(x1-x)*(y1-y);
            for (int r=y; r<y1; r++) for (int c=x; c<x1; c++) sum+=src[r*w+c]&255;
            dst[i++]=(byte)((sum+count/2)/count);
        }
        return dst;
    }

    /** Box-filtered RGBA8 layer of size ceil(w/f) x ceil(h/f). */
    static byte[] downscaleRgba(byte[] src, int w, int h, int f) {
        int dw = (w + f - 1) / f;
        int dh = (h + f - 1) / f;
        byte[] dst = new byte[dw * dh * 4];
        for (int dy = 0; dy < dh; dy++) {
            int y0 = dy * f;
            int y1 = Math.min(y0 + f, h);
            for (int dx = 0; dx < dw; dx++) {
                int x0 = dx * f;
                int x1 = Math.min(x0 + f, w);
                int r = 0, g = 0, b = 0, a = 0, n = 0;
                for (int y = y0; y < y1; y++) {
                    int row = y * w;
                    for (int x = x0; x < x1; x++) {
                        int i = (row + x) * 4;
                        r += src[i] & 0xff;
                        g += src[i + 1] & 0xff;
                        b += src[i + 2] & 0xff;
                        a += src[i + 3] & 0xff;
                        n++;
                    }
                }
                int o = (dy * dw + dx) * 4;
                dst[o] = (byte) ((r + n / 2) / n);
                dst[o + 1] = (byte) ((g + n / 2) / n);
                dst[o + 2] = (byte) ((b + n / 2) / n);
                dst[o + 3] = (byte) ((a + n / 2) / n);
            }
        }
        return dst;
    }
}
