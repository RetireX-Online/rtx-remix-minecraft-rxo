/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright (c) 2026 RetireX Online (RXO)
 * RetireX Online (RXO) addition, 2026-12-13. Apache-2.0, like the rest of this mod's code.
 *
 * Upper limits the RXO build keeps on vanilla video options, because path tracing pays for every chunk and entity the
 * game draws. The RetireX Online Java server sends 12 chunks and tracks entities at vanilla ranges, so anything above
 * these values only costs frames there. A player may still choose LOWER values.
 *
 * Field of view (rxo.3): at most 80. At Java's widest (110, Quake Pro) the kart and its rider looked half the size the
 * Bedrock client (FOV 60) shows them; Java's 70 matches Bedrock within a few degrees (operator captures, 2026-12-13),
 * and the server's speed lens widens the view further while racing. The cloud distance limit of rxo.2 is gone: RTX
 * Remix places its clouds by its own distance, so the vanilla setting did not lower the cost.
 *
 * Anisotropic texture filtering is turned off: with it the vanilla stitcher pads every sprite for the anisotropy
 * level, which doubled the RXO item atlas to 16384x16384 and, with the path tracer's copy of it and its LabPBR layers,
 * filled an 8 GB card until the GPU was lost. The path tracer samples textures itself, so the picture keeps its look.
 */
package com.nvidia.rtxremix.core;

import java.util.ArrayList;
import java.util.List;

public final class RxoOptionLimits {
    private RxoOptionLimits() {}

    /** Render distance in chunks (the RXO Java server's view distance). */
    public static final int MAX_RENDER_DISTANCE = 12;
    /** Simulation distance in chunks. */
    public static final int MAX_SIMULATION_DISTANCE = 12;
    /** Entity distance scaling: 1.0 = 100 %, the ranges the server tracks entities at. */
    public static final double MAX_ENTITY_DISTANCE_SCALING = 1.0;
    /** Field of view in degrees (Java's own setting; 70 is "Normal"). */
    public static final int MAX_FOV = 80;

    public record Values(int renderDistance, int simulationDistance, double entityDistanceScaling, int fov,
                         boolean anisotropicFiltering) {}

    public record Plan(Values values, List<String> changes) {
        public boolean changed() {
            return !changes.isEmpty();
        }
    }

    /** The values to use: each option capped at its limit, lower choices kept. */
    public static Plan plan(Values current) {
        List<String> changes = new ArrayList<>();
        int rd = cap("renderDistance", current.renderDistance(), MAX_RENDER_DISTANCE, changes);
        int sim = cap("simulationDistance", current.simulationDistance(), MAX_SIMULATION_DISTANCE, changes);
        double ent = current.entityDistanceScaling();
        if (ent > MAX_ENTITY_DISTANCE_SCALING) {
            changes.add("entityDistanceScaling " + ent + " -> " + MAX_ENTITY_DISTANCE_SCALING);
            ent = MAX_ENTITY_DISTANCE_SCALING;
        }
        int fov = cap("fov", current.fov(), MAX_FOV, changes);
        if (current.anisotropicFiltering()) {
            changes.add("textureFiltering anisotropic -> none");
        }
        return new Plan(new Values(rd, sim, ent, fov, false), List.copyOf(changes));
    }

    private static int cap(String name, int value, int max, List<String> changes) {
        if (value > max) {
            changes.add(name + " " + value + " -> " + max);
            return max;
        }
        return value;
    }
}
