/*
 * RetireX Online (RXO) addition, 2026-12-13. Apache-2.0.
 */
package com.nvidia.rtxremix.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RemixDiagnosticsDefaultsTest {
    // XXH3_64bits (seed 0) of an LCG byte stream, from the reference implementation (@node-rs/xxhash 1.x, xxHash 0.8).
    private static final long[][] VECTORS = {
            {0, 0x2d06800538d394c2L}, {1, 0x58b8b7d107ffb8cdL}, {2, 0xc7cad902179b326dL}, {3, 0xb76e12adc98fac6cL},
            {4, 0xc93e64310b2f4127L}, {5, 0xeb4cec55cf697c61L}, {7, 0xe7369b7986b5663eL}, {8, 0xf225a2f4d37a5d38L},
            {9, 0x71673c4bc85afd4bL}, {15, 0x3cb3d075704113e9L}, {16, 0xa5c5211e540344a9L}, {17, 0x9b7409795d35a421L},
            {31, 0x902f32735b41ec47L}, {32, 0xf50a363fcc4f68ffL}, {33, 0xdbf1188e60827166L}, {63, 0x8e878975cbffcb45L},
            {64, 0xde09950fe16bf4d1L}, {65, 0x6ea3baba8dfc57dfL}, {95, 0xd3c0448c6ad4116dL}, {96, 0xfc8e1441b1e66104L},
            {97, 0x5c3bcb778c6fec3bL}, {127, 0x96843af7c3bd8a93L}, {128, 0x5716adbe1587e392L}, {129, 0x4447d14e7fb226c7L},
            {130, 0x4ed0f4b85eb15920L}, {200, 0xb3436f5f3cdf190dL}, {239, 0xc5a0b12bad205c49L}, {240, 0x34280b6602ce180fL},
            {241, 0xa73e86c3500c3907L}, {255, 0xe14191b71667e347L}, {256, 0xc563f953ef0ddecbL}, {500, 0x7ea0c8f064e247aeL},
            {1023, 0xc993319247b9199aL}, {1024, 0xf8dbe35b6e644b3eL}, {1025, 0xdf1f77976cbc5215L},
            {2048, 0xce03f29f07a9a2ebL}, {2049, 0x8eec203fbfa5cbd1L}, {4097, 0x83a31b8328cbbf6fL},
            {10000, 0x0d10ad4ad818b143L},
    };

    private static byte[] lcg(int n) {
        byte[] b = new byte[n];
        long x = 0x12345678L;
        for (int i = 0; i < n; i++) {
            x = x * 6364136223846793005L + 1442695040888963407L;
            b[i] = (byte) (x >>> 56);
        }
        return b;
    }

    @Test
    void xxh3MatchesTheReferenceAtEveryLengthClass() {
        for (long[] v : VECTORS) {
            assertEquals(Xxh3.hex(v[1]), Xxh3.hex(Xxh3.hash64(lcg((int) v[0]))), "length " + v[0]);
        }
        assertEquals("78af5f94892f3950", Xxh3.hex(Xxh3.hash64("abc".getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void aSyntheticWindowsPathMatchesReferenceXxh3() {
        // Independent reference: @node-rs/xxhash, XXH3-64 of the UTF-8 path.
        String root = "C:\\Users\\Example\\AppData\\Local\\RXO\\runtime\\bin";
        assertEquals("99af7c99b4fd5eb9.conf", RemixDiagnosticsDefaults.fileNameFor(root));
    }

    @Test
    void aFirstLaunchWritesBothPermissionsOff(@TempDir Path tmp) throws Exception {
        Path root = Files.createDirectories(tmp.resolve("java").resolve("bin"));
        Path local = tmp.resolve("local");
        RemixDiagnosticsDefaults.Result r = RemixDiagnosticsDefaults.apply(local, root);
        assertEquals(RemixDiagnosticsDefaults.Outcome.SEEDED, r.outcome());
        assertEquals(local.resolve("NVIDIA/RTXRemix/user_settings")
                .resolve(RemixDiagnosticsDefaults.fileNameFor(root.toRealPath().toString())), r.file());
        assertEquals("allowCrashReporting = False\r\nallowUsageTracking = False\r\n", Files.readString(r.file()));
        assertEquals(RemixDiagnosticsDefaults.Outcome.KEPT, RemixDiagnosticsDefaults.apply(local, root).outcome());
    }

    @Test
    void aChoiceThePlayerMadeIsNeverChanged(@TempDir Path tmp) throws Exception {
        Path root = Files.createDirectories(tmp.resolve("bin"));
        Path dir = Files.createDirectories(tmp.resolve("local/NVIDIA/RTXRemix/user_settings"));
        Path file = dir.resolve(RemixDiagnosticsDefaults.fileNameFor(root.toRealPath().toString()));
        String chosen = "neverShowFirstUseGuide = True\r\nallowCrashReporting = True\r\nallowUsageTracking = True\r\n";
        Files.writeString(file, chosen);
        assertEquals(RemixDiagnosticsDefaults.Outcome.KEPT, RemixDiagnosticsDefaults.apply(tmp.resolve("local"), root).outcome());
        assertEquals(chosen, Files.readString(file));
    }

    @Test
    void onlyTheMissingPermissionIsAddedAndTheLineEndingsStay(@TempDir Path tmp) throws Exception {
        Path root = Files.createDirectories(tmp.resolve("bin"));
        Path dir = Files.createDirectories(tmp.resolve("local/NVIDIA/RTXRemix/user_settings"));
        Path file = dir.resolve(RemixDiagnosticsDefaults.fileNameFor(root.toRealPath().toString()));
        Files.writeString(file, "neverShowFirstUseGuide = True\nallowCrashReporting = True");
        RemixDiagnosticsDefaults.Result r = RemixDiagnosticsDefaults.apply(tmp.resolve("local"), root);
        assertEquals(RemixDiagnosticsDefaults.Outcome.SEEDED, r.outcome());
        assertEquals("neverShowFirstUseGuide = True\nallowCrashReporting = True\nallowUsageTracking = False\n",
                Files.readString(file));
        assertTrue(r.detail().contains("allowUsageTracking"));
    }

    @Test
    void anUnknownLocationIsSkipped(@TempDir Path tmp) {
        assertEquals(RemixDiagnosticsDefaults.Outcome.SKIPPED, RemixDiagnosticsDefaults.apply(null, tmp).outcome());
    }
}
