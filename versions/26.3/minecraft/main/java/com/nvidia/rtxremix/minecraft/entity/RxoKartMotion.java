/*
 * Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 */
package com.nvidia.rtxremix.minecraft.entity;

import java.util.WeakHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Share one render-only offset across the remote kart, rider and attached effects. */
final class RxoKartMotion {
    private static final boolean DISABLED = Boolean.getBoolean("rxo.disableKartSmoothing");
    // Item model ids are numeric. The validated texture table is keyed by kart name.
    private static final Map<String,String> MODELS = RxoKartSheet.SPECS.stream().collect(
            Collectors.toUnmodifiableMap(s -> "k/" + s.kid(), s -> "item/k/" + s.name()));

    static String sheetFor(String model) { return MODELS.get(model); }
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
        if (id == null || !id.getNamespace().equals("rxo")) return false;
        String sheet = sheetFor(id.getPath());
        return sheet != null && RxoKartCapture.tables().containsKey(sheet);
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
