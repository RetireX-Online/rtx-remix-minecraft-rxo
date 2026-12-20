/*
 * Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 */
package com.nvidia.rtxremix.minecraft.entity;

import static org.junit.jupiter.api.Assertions.*;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class RxoItemMeshesTest {
    @Test void skipOnlyTheSideGustPair() {
        String base = "item/fx/attached/kart_";
        for (String side : new String[] {"left", "right"}) {
            String path = base + "speed_pressure_gust_" + side;
            assertTrue(RxoItemMeshes.sideGust(Identifier.fromNamespaceAndPath("rxo", path)));
            assertFalse(RxoItemMeshes.sideGust(Identifier.fromNamespaceAndPath("other", path)));
            assertFalse(RxoItemMeshes.sideGust(Identifier.fromNamespaceAndPath("rxo", base + "boost_core_s01_" + side + "_flat")));
        }
        assertFalse(RxoItemMeshes.sideGust(Identifier.fromNamespaceAndPath("rxo", base + "speed_pressure_cap")));
    }

    @Test void pressureRingKeepsItsScaleAndLeavesTheAtlasEdgeOnEitherFace() {
        String path = "item/fx/attached/kart_speed_pressure_cap";
        assertTrue(RxoItemMeshes.pressureCap(Identifier.fromNamespaceAndPath("rxo", path), 128, 64));
        assertFalse(RxoItemMeshes.pressureCap(Identifier.fromNamespaceAndPath("rxo", path), 64, 64));
        assertFalse(RxoItemMeshes.pressureCap(Identifier.fromNamespaceAndPath("other", path), 128, 64));
        assertFalse(RxoItemMeshes.pressureCap(Identifier.fromNamespaceAndPath("rxo", path + "_other"), 128, 64));
        for (boolean back : new boolean[]{false, true}) {
            int[] data = new int[32];
            for (int v = 0; v < 4; v++) {
                int i = v * 8;
                float x = v & 1, y = v >> 1;
                data[i] = Float.floatToIntBits(x);
                data[i + 1] = Float.floatToIntBits(y);
                data[i + 2] = Float.floatToIntBits(.5f);
                data[i + 4] = Float.floatToIntBits(.375f + (back ? 1 - x : x) * .125f);
                data[i + 5] = Float.floatToIntBits(.25f + (1 - y) * .0625f);
            }
            RxoItemMeshes.trimPressureBorder(data, .375f, .25f, .5f, .3125f);
            for (int i = 0; i < 32; i += 8) {
                float x = Float.intBitsToFloat(data[i]), y = Float.intBitsToFloat(data[i + 1]);
                assertEquals(.5f, Float.intBitsToFloat(data[i + 2]));
                assertEquals(4f, Math.min(x, 1 - x) * 128);
                assertEquals(4f, Math.min(y, 1 - y) * 64);
                assertEquals(.375f + (back ? 1 - x : x) * .125f, Float.intBitsToFloat(data[i + 4]));
                assertEquals(.25f + (1 - y) * .0625f, Float.intBitsToFloat(data[i + 5]));
            }
        }
    }

    private static void emit(RemixCapturingConsumer c, int offset, int count, int bone) {
        for (int i = offset; i < offset + count; i++) {
            c.acceptModelSpaceVertex(i * 0.5f, -i, 2, 0xff009900 + i, (i & 1) * .5f, (i & 2) * .25f,
                    0, 1, 0, 0x30003000, 0x38003800, bone);
        }
    }

    @Test void replayMatchesDirectSubmissionAcrossTheLayerBoundaryAndPoseChanges() {
        var scratch = new RemixCapturingConsumer(null, false);
        scratch.beginBake();
        emit(scratch, 0, 8192, 0);
        var mesh = scratch.finishBake();
        assertNotNull(mesh);
        var direct = new RemixCapturingConsumer(null, true);
        var cached = new RemixCapturingConsumer(null, true);
        for (int pivot : new int[]{2, 5, 9}) {
            direct.clear();
            cached.clear();
            direct.markKartLayer();
            cached.markKartLayer();
            assertTrue(cached.canReplay(8192));
            for (int offset = 0; offset < 8192; offset += 1024) {
                int bone = offset < 5120 ? pivot : 11;
                emit(direct, offset, 1024, bone);
                cached.replay(mesh, offset, 1024, bone);
            }
            direct.finishOpenVertex();
            cached.finishOpenVertex();
            assertFalse(cached.canReplay(4));
            assertEquals(2, cached.getPartCount());
            assertEquals(direct.getVertexCount(), cached.getVertexCount());
            assertArrayEquals(direct.getPx(), cached.getPx());
            assertArrayEquals(direct.getPy(), cached.getPy());
            assertArrayEquals(direct.getPz(), cached.getPz());
            assertArrayEquals(direct.getNx(), cached.getNx());
            assertArrayEquals(direct.getNy(), cached.getNy());
            assertArrayEquals(direct.getNz(), cached.getNz());
            assertArrayEquals(direct.getTu(), cached.getTu());
            assertArrayEquals(direct.getTv(), cached.getTv());
            assertArrayEquals(direct.getColors(), cached.getColors());
            assertArrayEquals(direct.getBoneIndices(), cached.getBoneIndices());
            assertArrayEquals(direct.getTexcoordBoundsMin(), cached.getTexcoordBoundsMin());
            assertArrayEquals(direct.getTexcoordBoundsMax(), cached.getTexcoordBoundsMax());
            for (int i = 0; i < 2; i++) {
                assertEquals(direct.getPartHash(i), cached.getPartHash(i));
                assertEquals(direct.getPartBone(i), cached.getPartBone(i));
                assertEquals(direct.getPartVertexCount(i), cached.getPartVertexCount(i));
            }
        }
    }
}
