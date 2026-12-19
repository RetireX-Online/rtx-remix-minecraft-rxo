/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright (c) 2026 RetireX Online (RXO)
 * RetireX Online (RXO) addition, 2026-12-13. Apache-2.0, like the rest of this mod's code.
 *
 * XXH3_64bits with seed 0 and the default secret, as defined by xxHash (BSD-2-Clause, Yann Collet):
 * https://github.com/Cyan4973/xxHash/blob/v0.8.3/doc/xxhash_spec.md . Written from the specification so that
 * RemixDiagnosticsDefaults can find the per-game settings file that the NVIDIA runtime names with
 * XXH3_64bits(UTF-8 of the canonical game root path) (dxvk-remix src/util/util_per_game_config.h).
 */
package com.nvidia.rtxremix.core;

public final class Xxh3 {
    private Xxh3() {}

    private static final long PRIME32_1 = 0x9E3779B1L;
    private static final long PRIME32_2 = 0x85EBCA77L;
    private static final long PRIME32_3 = 0xC2B2AE3DL;
    private static final long PRIME64_1 = 0x9E3779B185EBCA87L;
    private static final long PRIME64_2 = 0xC2B2AE3D27D4EB4FL;
    private static final long PRIME64_3 = 0x165667B19E3779F9L;
    private static final long PRIME64_4 = 0x85EBCA77C2B2AE63L;
    private static final long PRIME64_5 = 0x27D4EB2F165667C5L;
    private static final long PRIME_MX1 = 0x165667919E3779F9L;
    private static final long PRIME_MX2 = 0x9FB21C651E98DF25L;

    private static final int STRIPE_LEN = 64;
    private static final int SECRET_CONSUME_RATE = 8;
    private static final int SECRET_SIZE_MIN = 136;
    private static final int MIDSIZE_STARTOFFSET = 3;
    private static final int MIDSIZE_LASTOFFSET = 17;
    private static final int SECRET_LASTACC_START = 7;
    private static final int SECRET_MERGEACCS_START = 11;

    private static final byte[] SECRET = bytes(
            0xb8, 0xfe, 0x6c, 0x39, 0x23, 0xa4, 0x4b, 0xbe, 0x7c, 0x01, 0x81, 0x2c, 0xf7, 0x21, 0xad, 0x1c,
            0xde, 0xd4, 0x6d, 0xe9, 0x83, 0x90, 0x97, 0xdb, 0x72, 0x40, 0xa4, 0xa4, 0xb7, 0xb3, 0x67, 0x1f,
            0xcb, 0x79, 0xe6, 0x4e, 0xcc, 0xc0, 0xe5, 0x78, 0x82, 0x5a, 0xd0, 0x7d, 0xcc, 0xff, 0x72, 0x21,
            0xb8, 0x08, 0x46, 0x74, 0xf7, 0x43, 0x24, 0x8e, 0xe0, 0x35, 0x90, 0xe6, 0x81, 0x3a, 0x26, 0x4c,
            0x3c, 0x28, 0x52, 0xbb, 0x91, 0xc3, 0x00, 0xcb, 0x88, 0xd0, 0x65, 0x8b, 0x1b, 0x53, 0x2e, 0xa3,
            0x71, 0x64, 0x48, 0x97, 0xa2, 0x0d, 0xf9, 0x4e, 0x38, 0x19, 0xef, 0x46, 0xa9, 0xde, 0xac, 0xd8,
            0xa8, 0xfa, 0x76, 0x3f, 0xe3, 0x9c, 0x34, 0x3f, 0xf9, 0xdc, 0xbb, 0xc7, 0xc7, 0x0b, 0x4f, 0x1d,
            0x8a, 0x51, 0xe0, 0x4b, 0xcd, 0xb4, 0x59, 0x31, 0xc8, 0x9f, 0x7e, 0xc9, 0xd9, 0x78, 0x73, 0x64,
            0xea, 0xc5, 0xac, 0x83, 0x34, 0xd3, 0xeb, 0xc3, 0xc5, 0x81, 0xa0, 0xff, 0xfa, 0x13, 0x63, 0xeb,
            0x17, 0x0d, 0xdd, 0x51, 0xb7, 0xf0, 0xda, 0x49, 0xd3, 0x16, 0x55, 0x26, 0x29, 0xd4, 0x68, 0x9e,
            0x2b, 0x16, 0xbe, 0x58, 0x7d, 0x47, 0xa1, 0xfc, 0x8f, 0xf8, 0xb8, 0xd1, 0x7a, 0xd0, 0x31, 0xce,
            0x45, 0xcb, 0x3a, 0x8f, 0x95, 0x16, 0x04, 0x28, 0xaf, 0xd7, 0xfb, 0xca, 0xbb, 0x4b, 0x40, 0x7e);

    private static byte[] bytes(int... values) {
        byte[] out = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = (byte) values[i];
        }
        return out;
    }

    /** XXH3_64bits(input) with seed 0. */
    public static long hash64(byte[] input) {
        int len = input.length;
        if (len <= 16) {
            return len0to16(input, len);
        }
        if (len <= 128) {
            return len17to128(input, len);
        }
        if (len <= 240) {
            return len129to240(input, len);
        }
        return hashLong(input, len);
    }

    /** The 16 lowercase hex digits the runtime uses in a per-game settings file name. */
    public static String hex(long hash) {
        String s = Long.toHexString(hash);
        return "0".repeat(16 - s.length()) + s;
    }

    private static long len0to16(byte[] in, int len) {
        if (len > 8) {
            long bitflip1 = readLE64(SECRET, 24) ^ readLE64(SECRET, 32);
            long bitflip2 = readLE64(SECRET, 40) ^ readLE64(SECRET, 48);
            long lo = readLE64(in, 0) ^ bitflip1;
            long hi = readLE64(in, len - 8) ^ bitflip2;
            long acc = len + Long.reverseBytes(lo) + hi + mul128Fold64(lo, hi);
            return avalanche(acc);
        }
        if (len >= 4) {
            long in1 = readLE32(in, 0);
            long in2 = readLE32(in, len - 4);
            long bitflip = readLE64(SECRET, 8) ^ readLE64(SECRET, 16);
            long in64 = in2 + (in1 << 32);
            return rrmxmx(in64 ^ bitflip, len);
        }
        if (len > 0) {
            int c1 = in[0] & 0xff;
            int c2 = in[len >> 1] & 0xff;
            int c3 = in[len - 1] & 0xff;
            long combined = ((long) c1 << 16) | ((long) c2 << 24) | c3 | ((long) len << 8);
            long bitflip = (readLE32(SECRET, 0) ^ readLE32(SECRET, 4));
            return xxh64Avalanche(combined ^ bitflip);
        }
        return xxh64Avalanche(readLE64(SECRET, 56) ^ readLE64(SECRET, 64));
    }

    private static long len17to128(byte[] in, int len) {
        long acc = len * PRIME64_1;
        if (len > 32) {
            if (len > 64) {
                if (len > 96) {
                    acc += mix16B(in, 48, SECRET, 96);
                    acc += mix16B(in, len - 64, SECRET, 112);
                }
                acc += mix16B(in, 32, SECRET, 64);
                acc += mix16B(in, len - 48, SECRET, 80);
            }
            acc += mix16B(in, 16, SECRET, 32);
            acc += mix16B(in, len - 32, SECRET, 48);
        }
        acc += mix16B(in, 0, SECRET, 0);
        acc += mix16B(in, len - 16, SECRET, 16);
        return avalanche(acc);
    }

    private static long len129to240(byte[] in, int len) {
        long acc = len * PRIME64_1;
        int rounds = len / 16;
        for (int i = 0; i < 8; i++) {
            acc += mix16B(in, 16 * i, SECRET, 16 * i);
        }
        long accEnd = mix16B(in, len - 16, SECRET, SECRET_SIZE_MIN - MIDSIZE_LASTOFFSET);
        acc = avalanche(acc);
        for (int i = 8; i < rounds; i++) {
            accEnd += mix16B(in, 16 * i, SECRET, 16 * (i - 8) + MIDSIZE_STARTOFFSET);
        }
        return avalanche(acc + accEnd);
    }

    private static long hashLong(byte[] in, int len) {
        long[] acc = {PRIME32_3, PRIME64_1, PRIME64_2, PRIME64_3, PRIME64_4, PRIME32_2, PRIME64_5, PRIME32_1};
        int secretSize = SECRET.length;
        int stripesPerBlock = (secretSize - STRIPE_LEN) / SECRET_CONSUME_RATE;
        int blockLen = STRIPE_LEN * stripesPerBlock;
        int blocks = (len - 1) / blockLen;
        for (int n = 0; n < blocks; n++) {
            accumulate(acc, in, n * blockLen, stripesPerBlock);
            scramble(acc, secretSize - STRIPE_LEN);
        }
        int stripes = ((len - 1) - blockLen * blocks) / STRIPE_LEN;
        accumulate(acc, in, blocks * blockLen, stripes);
        accumulate512(acc, in, len - STRIPE_LEN, secretSize - STRIPE_LEN - SECRET_LASTACC_START);
        long result = len * PRIME64_1;
        for (int i = 0; i < 4; i++) {
            result += mul128Fold64(acc[2 * i] ^ readLE64(SECRET, SECRET_MERGEACCS_START + 16 * i),
                    acc[2 * i + 1] ^ readLE64(SECRET, SECRET_MERGEACCS_START + 16 * i + 8));
        }
        return avalanche(result);
    }

    private static void accumulate(long[] acc, byte[] in, int offset, int stripes) {
        for (int n = 0; n < stripes; n++) {
            accumulate512(acc, in, offset + n * STRIPE_LEN, n * SECRET_CONSUME_RATE);
        }
    }

    private static void accumulate512(long[] acc, byte[] in, int offset, int secretOffset) {
        for (int i = 0; i < 8; i++) {
            long dataVal = readLE64(in, offset + 8 * i);
            long dataKey = dataVal ^ readLE64(SECRET, secretOffset + 8 * i);
            acc[i ^ 1] += dataVal;
            acc[i] += (dataKey & 0xffffffffL) * (dataKey >>> 32);
        }
    }

    private static void scramble(long[] acc, int secretOffset) {
        for (int i = 0; i < 8; i++) {
            long a = acc[i];
            a ^= a >>> 47;
            a ^= readLE64(SECRET, secretOffset + 8 * i);
            a *= PRIME32_1;
            acc[i] = a;
        }
    }

    private static long mix16B(byte[] in, int offset, byte[] secret, int secretOffset) {
        long lo = readLE64(in, offset);
        long hi = readLE64(in, offset + 8);
        return mul128Fold64(lo ^ readLE64(secret, secretOffset), hi ^ readLE64(secret, secretOffset + 8));
    }

    private static long mul128Fold64(long a, long b) {
        return (a * b) ^ Math.unsignedMultiplyHigh(a, b);
    }

    private static long avalanche(long h) {
        h ^= h >>> 37;
        h *= PRIME_MX1;
        h ^= h >>> 32;
        return h;
    }

    private static long xxh64Avalanche(long h) {
        h ^= h >>> 33;
        h *= PRIME64_2;
        h ^= h >>> 29;
        h *= PRIME64_3;
        h ^= h >>> 32;
        return h;
    }

    private static long rrmxmx(long h, int len) {
        h ^= Long.rotateLeft(h, 49) ^ Long.rotateLeft(h, 24);
        h *= PRIME_MX2;
        h ^= (h >>> 35) + len;
        h *= PRIME_MX2;
        h ^= h >>> 28;
        return h;
    }

    private static long readLE64(byte[] b, int i) {
        return (b[i] & 0xffL) | (b[i + 1] & 0xffL) << 8 | (b[i + 2] & 0xffL) << 16 | (b[i + 3] & 0xffL) << 24
                | (b[i + 4] & 0xffL) << 32 | (b[i + 5] & 0xffL) << 40 | (b[i + 6] & 0xffL) << 48 | (b[i + 7] & 0xffL) << 56;
    }

    private static long readLE32(byte[] b, int i) {
        return (b[i] & 0xffL) | (b[i + 1] & 0xffL) << 8 | (b[i + 2] & 0xffL) << 16 | (b[i + 3] & 0xffL) << 24;
    }
}
