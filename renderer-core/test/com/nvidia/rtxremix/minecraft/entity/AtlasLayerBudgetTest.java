/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright (c) 2026 RetireX Online (RXO)
 * RetireX Online (RXO) addition, 2026-12-13. Apache-2.0.
 */
package com.nvidia.rtxremix.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class AtlasLayerBudgetTest {
    @Test
    void roughnessBudgetAndUnsignedEdgeAverage() {
        assertEquals(4, AtlasLayerBudget.downscaleFactor(16384,8192,AtlasLayerBudget.ROUGHNESS_MAX_DIM));
        assertArrayEquals(new byte[]{(byte)128,(byte)255},
            AtlasLayerBudget.downscaleR8(new byte[]{0,-1,-1,0,-1,-1},3,2,2));
    }

    @Test
    void theRxoSidecarRoughnessLayerIsOneValue() {
        // Unwritten texels keep the 180 default; the pack's sidecars write 179 (LabPBR smoothness 41).
        byte[] layer = new byte[64 * 64];
        Arrays.fill(layer, (byte) 180);
        Arrays.fill(layer, 100, 300, (byte) 179);
        assertEquals(180, AtlasLayerBudget.nearUniformValue(layer, AtlasLayerBudget.UNIFORM_TOLERANCE));
        assertEquals(0, AtlasLayerBudget.nearUniformValue(new byte[16], AtlasLayerBudget.UNIFORM_TOLERANCE));
    }

    @Test
    void aLayerWithRealDetailIsKept() {
        byte[] layer = new byte[64];
        Arrays.fill(layer, (byte) 180);
        layer[7] = (byte) 20;
        assertEquals(-1, AtlasLayerBudget.nearUniformValue(layer, AtlasLayerBudget.UNIFORM_TOLERANCE));
        assertEquals(-1, AtlasLayerBudget.nearUniformValue(null, AtlasLayerBudget.UNIFORM_TOLERANCE));
    }

    @Test
    void onlyAtlasesLargerThanTheLimitAreScaled() {
        assertEquals(1, AtlasLayerBudget.downscaleFactor(8192, 4096, 8192));
        assertEquals(2, AtlasLayerBudget.downscaleFactor(16384, 8192, 8192));
        assertEquals(2, AtlasLayerBudget.downscaleFactor(16384, 16384, 8192));
        assertEquals(4, AtlasLayerBudget.downscaleFactor(32768, 1024, 8192));
    }

    @Test
    void theEmissiveLayerIsBoxFiltered() {
        // 3x2 RGBA, factor 2 -> 2x1: the odd column averages alone.
        byte[] src = {
                (byte) 200, 0, 0, (byte) 255, (byte) 100, 0, 0, (byte) 255, 10, 20, 30, 40,
                (byte) 0, 0, 0, (byte) 255, (byte) 100, 0, 0, (byte) 255, 30, 40, 50, 60};
        byte[] dst = AtlasLayerBudget.downscaleRgba(src, 3, 2, 2);
        assertArrayEquals(new byte[] {100, 0, 0, (byte) 255, 20, 30, 40, 50}, dst);
    }
}
