/*
 * Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 */
package com.nvidia.rtxremix.minecraft.entity;

/** A short filter on the gap between two karts, never on the camera or the simulation. */
final class RxoMotionWindow {
    static final double MAX_SHIFT = 0.65;
    private double meanX, meanZ, vx, vz;
    private int lastTick = Integer.MIN_VALUE;
    private int warmup;
    private double x1, z1, x2, z2, x3, z3;
    private double beforeX, beforeZ, afterX, afterZ;
    private double priorSpeed, olderSpeed;

    void sample(int tick, double x, double z, double step, boolean discontinuity) {
        if (tick == lastTick) return;
        if (discontinuity || tick != lastTick + 1 || Math.abs(x - x1) > 5 || Math.abs(z - z1) > 5) {
            meanX = x; meanZ = z; vx = vz = 0;
            warmup = 3;
            x1 = x2 = x3 = x;
            z1 = z2 = z3 = z;
            beforeX = beforeZ = afterX = afterZ = priorSpeed = olderSpeed = 0;
        } else {
            beforeX = afterX;
            beforeZ = afterZ;
            // The two- and three-tick moving averages in series cancel both cadences.
            // Subtract the latest sample so shared forward motion incurs no delay.
            double dx = (2 * (x1 - x) + 2 * (x2 - x) + (x3 - x)) / 6;
            double dz = (2 * (z1 - z) + 2 * (z2 - z) + (z3 - z)) / 6;
            // Estimate the trend from the filtered gap, so a steady overtake does not
            // leave a permanent offset. The shift is still limited on sudden turns.
            // A window padded with spawn samples is not yet a velocity estimate.
            if (warmup > 0) {
                warmup--;
            } else {
                vx += .25 * ((x + dx - meanX) - vx);
                vz += .25 * ((z + dz - meanZ) - vz);
            }
            meanX = x + dx;
            meanZ = z + dz;
            dx += 1.5 * vx;
            dz += 1.5 * vz;
            // Ease out at a stop. Do not alternate on and off on a single late packet.
            double moving = (Math.min(1, step * 6) + priorSpeed + olderSpeed) / 3;
            double weight = moving * MAX_SHIFT / Math.sqrt(MAX_SHIFT * MAX_SHIFT + dx * dx + dz * dz);
            afterX = weight * dx;
            afterZ = weight * dz;
            olderSpeed = priorSpeed;
            priorSpeed = Math.min(1, step * 6);
            x3 = x2; x2 = x1; x1 = x;
            z3 = z2; z2 = z1; z1 = z;
        }
        lastTick = tick;
    }

    double x(double partial) { return beforeX + (afterX - beforeX) * partial; }
    double z(double partial) { return beforeZ + (afterZ - beforeZ) * partial; }
}
