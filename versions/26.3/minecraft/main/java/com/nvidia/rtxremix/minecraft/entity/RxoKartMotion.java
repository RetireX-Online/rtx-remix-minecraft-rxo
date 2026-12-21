/*
 * Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 */
package com.nvidia.rtxremix.minecraft.entity;

import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Share one render-only offset across the remote kart, rider and attached effects. */
final class RxoKartMotion {
    private static final boolean DISABLED = Boolean.getBoolean("rxo.disableKartSmoothing");
    private final WeakHashMap<Entity, RxoMotionWindow> windows = new WeakHashMap<>();
    private Entity driver;

    void clear() {
        windows.clear();
        driver = null;
    }

    void beginFrame() {
        if (DISABLED) return;
        var client = Minecraft.getInstance();
        var player = client == null ? null : client.player;
        var root = player == null || !player.isPassenger() ? null : player.getRootVehicle();
        if (!isKart(root)) root = null;
        if (root == driver) return;
        windows.clear();
        driver = root;
    }

    private static boolean isKart(Entity root) {
        if (!(root instanceof Display.ItemDisplay display)) return false;
        var state = display.itemRenderState();
        if (state == null) return false;
        var id = state.itemStack().get(DataComponents.ITEM_MODEL);
        return id != null && id.getNamespace().equals("rxo") && id.getPath().startsWith("k/")
                && RxoKartCapture.tables().containsKey("item/" + id.getPath());
    }

    Vec3 position(Entity entity, float partial) {
        Vec3 pos = entity.getPosition(partial);
        if (driver == null || partial < 0 || partial > 1) return pos;
        Entity root = entity.getRootVehicle();
        if (root == driver || !isKart(root)) return pos;
        var window = windows.computeIfAbsent(root, k -> new RxoMotionWindow());
        Vec3 other = root.position(), local = driver.position();
        double stepSq = other.distanceToSqr(root.oldPosition());
        window.sample(root.tickCount, other.x - local.x, other.z - local.z, Math.sqrt(stepSq),
                stepSq > 25 || local.distanceToSqr(driver.oldPosition()) > 25);
        return pos.add(window.x(partial), 0, window.z(partial));
    }
}
