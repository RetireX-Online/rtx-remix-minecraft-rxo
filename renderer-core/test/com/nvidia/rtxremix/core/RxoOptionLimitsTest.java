/*
 * RetireX Online (RXO) addition, 2026-12-13. Apache-2.0.
 */
package com.nvidia.rtxremix.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.junit.jupiter.api.Test;

class RxoOptionLimitsTest {
    @Test
    void aVanillaMaxProfileIsBroughtDownToTheServerValues() {
        RxoOptionLimits.Plan p = RxoOptionLimits.plan(new RxoOptionLimits.Values(32, 32, 5.0, 128, true));
        assertEquals(new RxoOptionLimits.Values(12, 12, 1.0, RxoOptionLimits.MAX_CLOUD_RANGE, false), p.values());
        assertEquals(List.of("renderDistance 32 -> 12", "simulationDistance 32 -> 12",
                "entityDistanceScaling 5.0 -> 1.0", "cloudRange 128 -> " + RxoOptionLimits.MAX_CLOUD_RANGE,
                "textureFiltering anisotropic -> none"), p.changes());
    }

    @Test
    void lowerChoicesAreKept() {
        RxoOptionLimits.Values low = new RxoOptionLimits.Values(8, 5, 0.75, 8, false);
        RxoOptionLimits.Plan p = RxoOptionLimits.plan(low);
        assertEquals(low, p.values());
        assertFalse(p.changed());
    }

    @Test
    void exactlyTheLimitsAreNotAChange() {
        assertFalse(RxoOptionLimits.plan(new RxoOptionLimits.Values(12, 12, 1.0, RxoOptionLimits.MAX_CLOUD_RANGE, false)).changed());
    }
}
