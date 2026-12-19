/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright (c) 2026 RetireX Online (RXO)
 * RetireX Online (RXO) addition, 2026-12-13. Apache-2.0, like the rest of this mod's code.
 *
 * Applies RxoOptionLimits to the vanilla options when the client starts and whenever it joins a server, so a profile
 * copied from a vanilla setup (render distance 32, entity distance 500 %, anisotropic filtering) cannot overload the
 * path tracer, and a field of view above 80 does not shrink the kart (rxo.3). Lower values are left alone.
 * -Drxo.rtx.optionLimits=false turns this off.
 */
package com.nvidia.rtxremix.minecraft;

import com.nvidia.rtxremix.core.RxoOptionLimits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.TextureFilteringMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RxoOptionGuard {
    private static final Logger LOGGER = LoggerFactory.getLogger(RxoOptionGuard.class);

    private RxoOptionGuard() {}

    public static void apply(Minecraft client, String when) {
        if ("false".equalsIgnoreCase(System.getProperty("rxo.rtx.optionLimits"))) {
            return;
        }
        try {
            Options o = client.options;
            RxoOptionLimits.Plan plan = RxoOptionLimits.plan(new RxoOptionLimits.Values(
                    o.renderDistance().get(), o.simulationDistance().get(),
                    o.entityDistanceScaling().get(), o.fov().get(),
                    o.textureFiltering().get() == TextureFilteringMethod.ANISOTROPIC));
            if (!plan.changed()) {
                return;
            }
            RxoOptionLimits.Values v = plan.values();
            o.renderDistance().set(v.renderDistance());
            o.simulationDistance().set(v.simulationDistance());
            o.entityDistanceScaling().set(v.entityDistanceScaling());
            o.fov().set(v.fov());
            if (!v.anisotropicFiltering() && o.textureFiltering().get() == TextureFilteringMethod.ANISOTROPIC) {
                // Takes effect at the next atlas stitch: the server resource pack loads after this.
                o.textureFiltering().set(TextureFilteringMethod.NONE);
            }
            o.save();
            LOGGER.info("RXO option limits ({}): {}", when, String.join(", ", plan.changes()));
        } catch (RuntimeException e) {
            LOGGER.warn("RXO option limits ({}) could not be applied", when, e);
        }
    }
}
