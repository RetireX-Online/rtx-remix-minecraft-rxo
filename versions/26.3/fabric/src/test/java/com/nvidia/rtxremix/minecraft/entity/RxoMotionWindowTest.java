/*
 * Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 */
package com.nvidia.rtxremix.minecraft.entity;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RxoMotionWindowTest {
    @Test void numericDisplayModelsUseValidatedNamedSheets() {
        assertEquals("item/k/sirius", RxoKartMotion.sheetFor("k/5"));
        for (var spec : RxoKartSheet.SPECS)
            assertEquals("item/k/" + spec.name(), RxoKartMotion.sheetFor("k/" + spec.kid()));
        assertNull(RxoKartMotion.sheetFor("k/99"));
        assertNull(RxoKartMotion.sheetFor("k/sirius"));
    }

    @Test void sharedSpeedDoesNotMoveTheKartAndRepeatedPassesAreIdentical() {
        var w = new RxoMotionWindow();
        for (int i=0; i<10; i++) {
            w.sample(i, 2, 3, 1.8, false);
            w.sample(i, 2, 3, 1.8, false);
            assertEquals(0, w.x(1));
            assertEquals(0, w.z(.3));
        }
        w.sample(10, 2.5, 3, 1.8, false);
        double d = w.x(.6);
        assertTrue(d < 0);
        w.sample(10, 2.5, 3, 1.8, false);
        assertEquals(d, w.x(.6));
        double end = w.x(1);
        w.sample(11, 3, 3, 1.8, false);
        assertEquals(end, w.x(0));
    }

    @Test void filtersBothUpdateCadencesWithoutHidingSteadyOvertakes() {
        for (int period : new int[]{2,3}) {
            var w = new RxoMotionWindow();
            double last = -100;
            for (int i=0; i<30; i++) {
                double delta = (i % period - (period-1)*.5)*.12;
                w.sample(i, delta, i*.1, 1.5, false);
                if (i>5) {
                    assertTrue(Math.abs(delta + w.x(1)) < .01);
                    assertTrue(i*.1+w.z(1) > last);
                    last = i*.1+w.z(1);
                    if (i > 25) assertEquals(i*.1, last, .001);
                }
            }
        }
    }

    @Test void boundedAndClearedAcrossStopsWarpsAndMissingSamples() {
        var w = new RxoMotionWindow();
        for (int i=0; i<12; i++) {
            w.sample(i,i*3,i*3,3,false);
            assertTrue(Math.hypot(w.x(1), w.z(1)) <= RxoMotionWindow.MAX_SHIFT);
        }
        w.sample(12, 34, 34, 2, true);
        assertEquals(0, w.z(.5));
        w.sample(13, 33, 35, 2, false);
        w.sample(16, 35, 33, 2, false);
        assertEquals(0, w.x(.5));
        w.sample(17, 7, 30, 3, false);
        assertEquals(0, w.z(.5));
        for(int i=18; i<23; i++) w.sample(i, 7, i, 0, false);
        assertEquals(0, Math.abs(w.z(.5)));
    }
}
