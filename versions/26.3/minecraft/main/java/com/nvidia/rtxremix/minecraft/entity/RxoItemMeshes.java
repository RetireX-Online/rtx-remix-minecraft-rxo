/*
 * Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 */
package com.nvidia.rtxremix.minecraft.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.nvidia.rtxremix.HardcodedVertex;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;

/** Cache immutable RXO model vertices, never the owner's pose, time or bone index. */
final class RxoItemMeshes {
    private static final ThreadLocal<RxoItemMeshes> LOCAL = ThreadLocal.withInitial(RxoItemMeshes::new);
    static void reset() { LOCAL.remove(); }

    private static final int MAX_FACES = 40_960;
    private final IdentityHashMap<BakedQuad, Plan> plans = new IdentityHashMap<>();
    private final RemixCapturingConsumer scratch = new RemixCapturingConsumer(
            Identifier.fromNamespaceAndPath("rxo", "item/bake"), false);
    private Map<String, RxoKartSheet> tables;
    private int faces;

    // The two flat side wisps go edge-on in Remix and cast opaque streaks. The
    // centre pressure ring, both exhausts and the two trail beams are distinct.
    static boolean sideGust(Identifier id) {
        return id.getNamespace().equals("rxo") && switch (id.getPath()) {
            case "item/fx/attached/kart_speed_pressure_gust_left",
                 "item/fx/attached/kart_speed_pressure_gust_right" -> true;
            default -> false;
        };
    }

    static boolean pressureCap(Identifier id, int width, int height) {
        return width == 128 && height == 64 && id.getNamespace().equals("rxo")
                && id.getPath().equals("item/fx/attached/kart_speed_pressure_cap");
    }

    // All eight cap frames have at least four transparent texels around the art.
    // Clip both sides of the panel in model space AND atlas space. Moving the UVs
    // alone would enlarge the ring. Never modify the baked quad or shared sprite.
    static void trimPressureBorder(int[] data, float u0, float v0, float u1, float v1) {
        final float sx = 120f / 128f, sy = 56f / 64f;
        float midU = (u0 + u1) * .5f, midV = (v0 + v1) * .5f;
        for (int i = 0; i < 32; i += 8) {
            data[i] = inset(data[i], .5f, sx);
            data[i + 1] = inset(data[i + 1], .5f, sy);
            data[i + 4] = inset(data[i + 4], midU, sx);
            data[i + 5] = inset(data[i + 5], midV, sy);
        }
    }

    private static int inset(int bits, float centre, float scale) {
        return Float.floatToRawIntBits(centre + (Float.intBitsToFloat(bits) - centre) * scale);
    }

    static boolean submit(RemixVertexConsumerProvider provider, PoseStack.Pose pose, ItemDisplayContext context,
                          List<BakedQuad> list, int[] colors, QuadInstance instance) {
        int size = list.size();
        if (size == 0 || size > RemixCapturingConsumer.RXO_VERTICES / 4) return false;
        var first = list.getFirst();
        var sprite = first.materialInfo().sprite();
        if (sprite == null) return false;
        Identifier id = sprite.contents().name();
        if (!id.getNamespace().equals("rxo")) return false;
        if (size == 2 && context == ItemDisplayContext.FIXED && sideGust(id)
                && list.get(1).materialInfo().sprite() == sprite) return true;
        if (size < 8 || context != ItemDisplayContext.NONE) return false;

        RxoItemMeshes cache = LOCAL.get();
        var active = RxoKartCapture.tables();
        if (cache.tables != active) {
            cache.plans.clear();
            cache.faces = 0;
            cache.tables = active;
        }
        Plan plan = cache.plans.get(first);
        if (plan == null) {
            if (cache.faces + size > MAX_FACES || cache.plans.size() >= 1024) return false;
            plan = cache.bake(pose, list, colors, instance);
            if (plan == null) return false;
            cache.faces += size;
            cache.plans.put(first, plan);
        } else if (!plan.matches(list, colors, instance.overlayCoords())) {
            return false;
        }
        if (!(provider.getBuffer(first.materialInfo().itemRenderType()) instanceof RemixCapturingConsumer sink)
                || !sink.canReplay(size * 4)) return false;
        sink.markKartLayer();
        if (plan.kind == Kind.BODY) {
            sink.replay(plan.mesh, 0, size * 4, sink.bodyBone(pose.pose()));
        } else {
            var capture = RxoKartCapture.local();
            for (Run run : plan.runs) {
                int i = run.tint;
                int word = i >= 0 && i < colors.length ? colors[i] & 0xffffff : 0xffffff;
                int bone = capture.resolveBone(pose.pose(), plan.quads[run.start], plan.sheet, run.info, word);
                if (bone >= 0) sink.replay(plan.mesh, run.start * 4, run.count * 4, bone);
            }
            sink.endCarrier();
        }
        return true;
    }

    private enum Kind { BODY, REST, CARRIER }
    private record Run(int start, int count, int info, int tint) {}
    private record Plan(BakedQuad[] quads, Kind kind, RxoKartSheet sheet, int[] colors, int overlay,
                        RemixCapturingConsumer.Mesh mesh, Run[] runs) {
        boolean matches(List<BakedQuad> list, int[] current, int overlayCoords) {
            if (list.size() != quads.length) return false;
            if (kind != Kind.CARRIER && (overlayCoords != overlay || !Arrays.equals(colors, current))) return false;
            for (int i = 0; i < quads.length; i++) if (quads[i] != list.get(i)) return false;
            return true;
        }
    }

    // Only a homogeneous layer is eligible. Any mixed, unknown or invalid carrier
    // falls back to the normal per-quad path without modifying the real consumer.
    private Plan bake(PoseStack.Pose pose, List<BakedQuad> list, int[] colors, QuadInstance instance) {
        var first = list.getFirst().materialInfo();
        String path = first.sprite().contents().name().getPath();
        int slash = path.indexOf('/', 5);
        if (slash < 6 || !path.startsWith("item/")) return null;
        boolean moving = path.startsWith("item/k/");
        String prefix = path.substring(0, slash + 1);
        var sheet = tables.get(moving ? path : path.substring(0, slash));
        if (sheet == null) return null;
        Kind kind = null;
        var runs = new ArrayList<Run>();
        int start = 0, info = -1, tint = -1;
        scratch.beginBake();
        for (int i = 0; i < list.size(); i++) {
            var q = list.get(i);
            var m = q.materialInfo();
            var sprite = m.sprite();
            if (sprite == null || m.itemRenderType() != first.itemRenderType()) return null;
            int t = m.isTinted() ? m.tintIndex() : -1;
            if (moving) {
                if (sprite != first.sprite() || t < 0) return null;
                long uv = q.packedUV(0);
                int x = (int) ((UVPair.unpackU(uv) - sprite.getU0()) * sheet.width / (sprite.getU1() - sprite.getU0()));
                int y = (int) ((UVPair.unpackV(uv) - sprite.getV0()) * sheet.height / (sprite.getV1() - sprite.getV0()));
                int record = sheet.record(x, y);
                if (record < 0) return null;
                if (record != info || tint != t) {
                    if (i > start) runs.add(new Run(start, i - start, info, tint));
                    start = i;
                    info = record;
                    tint = t;
                }
                kind = Kind.CARRIER;
                RxoKartCapture.local().emit(scratch, null, q, 0, sprite,
                        HardcodedVertex.packHalf2x16(sprite.getU0(), sprite.getV0()),
                        HardcodedVertex.packHalf2x16(sprite.getU1(), sprite.getV1()), sheet);
            } else {
                var id = sprite.contents().name();
                if (!id.getNamespace().equals("rxo") || !id.getPath().startsWith(prefix)) return null;
                int color = t >= 0 && t < colors.length ? colors[t] : -1;
                Kind next = RxoKartCapture.isRestCopy(tables, id.getPath(), t, color & 0xffffff)
                        ? Kind.REST : Kind.BODY;
                if (kind != null && kind != next) return null;
                kind = next;
                if (kind == Kind.BODY) {
                    instance.setColor(color);
                    scratch.putBakedQuad(pose, q, instance);
                }
            }
        }
        if (moving) runs.add(new Run(start, list.size() - start, info, tint));
        var mesh = scratch.finishBake();
        if (mesh == null || scratch.getVertexCount() != (kind == Kind.REST ? 0 : list.size() * 4)) return null;
        return new Plan(list.toArray(BakedQuad[]::new), kind, sheet, moving ? null : colors.clone(),
                instance.overlayCoords(), mesh, runs.toArray(Run[]::new));
    }
}
