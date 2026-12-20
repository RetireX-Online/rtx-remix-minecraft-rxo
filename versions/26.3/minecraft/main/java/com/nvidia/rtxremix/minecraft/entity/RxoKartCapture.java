/*
 * Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Added for the RetireX Online (RXO) 26.3 build of RTX Remix for Minecraft (not part of NVIDIA's release).
 */
package com.nvidia.rtxremix.minecraft.entity;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

import static com.nvidia.rtxremix.minecraft.entity.RxoKartSheet.sint;

/** Decode validated RXO item carriers into ordinary rigid parts for Remix's native renderer. */
public final class RxoKartCapture {
    private static volatile Map<String, RxoKartSheet> sheets = Map.of();
    private static volatile Map<String,RxoClip> clips = Map.of();
    private static final ThreadLocal<RxoKartCapture> LOCAL = ThreadLocal.withInitial(RxoKartCapture::new);
    private static final int[] SLOTS = {0, 2, 3, 1};
    private final Matrix4f part = new Matrix4f();
    private final int[] indices = new int[256];
    private final int[] generations = new int[256];
    private int generation;
    private float time;
    private RxoKartSheet current;
    private RxoClip currentClip;
    private int clipBone, clipWord;
    private final float[] rows = new float[12];

    public static void reset() {
        sheets = Map.of();
        clips = Map.of();
        LOCAL.remove();
        RxoItemMeshes.reset();
    }

    public static boolean prepareClips() {
        if (Boolean.getBoolean("rxo.disableClientClips")) return false;
        var resources = Minecraft.getInstance().getResourceManager();
        try {
            clips = RxoClip.load(path -> resources.open(Identifier.fromNamespaceAndPath("rxo", path)));
            return true;
        } catch (Exception e) {
            System.getLogger("RXO").log(System.Logger.Level.WARNING, "Using server animation clips", e);
            return false;
        }
    }

    public static boolean prepare() {
        if (!sheets.isEmpty()) return true;
        var resources = Minecraft.getInstance().getResourceManager();
        Map<String, RxoKartSheet> loaded = new HashMap<>();
        try {
            for (var spec : RxoKartSheet.SPECS) {
                String path = "item/k/" + spec.name();
                var file = resources.getResource(Identifier.fromNamespaceAndPath("rxo", "textures/" + path + ".png"));
                if (file.isEmpty()) return false;
                try (var input = file.get().open()) {
                    loaded.put(path, new RxoKartSheet(spec, input.readNBytes(4 * 1024 * 1024)));
                }
                loaded.put("item/" + spec.name(), loaded.get(path));
            }
        } catch (IOException | RuntimeException ex) {
            System.getLogger("RXO").log(System.Logger.Level.WARNING, "Kart tables unavailable, retaining server poses", ex);
            return false;
        }
        sheets = Map.copyOf(loaded);
        return true;
    }

    static Map<String, RxoKartSheet> tables() { return sheets; }
    static RxoKartCapture local() { return LOCAL.get(); }

    static void beginItem() {
        if (!sheets.isEmpty()) {
            RxoKartCapture local = LOCAL.get();
            local.current = null;
            local.currentClip = null;
        }
    }

    static boolean capture(RemixCapturingConsumer sink, Matrix4f root, BakedQuad quad, int color,
                           TextureAtlasSprite sprite, int lo, int hi) {
        var tables = sheets;
        if (tables.isEmpty() || sprite == null) return false;
        Identifier id = sprite.contents().name();
        if (!id.getNamespace().equals("rxo")) return false;
        String path = id.getPath();
        // Static body, rest pose and moving carriers can all share one consumer.
        if (!sink.isKartLayer() && path.startsWith("item/") && !path.startsWith("item/animation/")) {
            int slash = path.indexOf('/', 5);
            if (tables.containsKey(path) || (slash > 5 && tables.containsKey(path.substring(0, slash)))) {
                sink.markKartLayer();
            }
        }
        if (!quad.materialInfo().isTinted()) return false;
        int word = color & 0xffffff;
        int tint = quad.materialInfo().tintIndex();
        if (path.startsWith("item/animation/")) {
            RxoClip clip=clips.get(path);
            return clip != null && LOCAL.get().emitClip(sink, root, quad, word, sprite, lo, hi, clip);
        }
        // The carrier and the rest layer each have their own tint array. In particular
        // indices 0 and 1 on the carrier drive the rear and front wheels.
        if (path.startsWith("item/k/")) {
            RxoKartSheet sheet = tables.get(path);
            return sheet != null && LOCAL.get().emit(sink, root, quad, word, sprite, lo, hi, sheet);
        }
        return isRestCopy(tables, path, tint, word);
    }

    static boolean isRestCopy(Map<String, RxoKartSheet> tables, String path, int tint, int word) {
        if (!((tint == 0 && word == 0xfefefe) || (tint == 1 && word == 0xfdfefe))) return false;
        int end = path.indexOf('/', 5);
        return end > 5 && tables.containsKey(path.substring(0, end));
    }

    private static float gameTime() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : (mc.level.getGameTime() % 24000L
            + mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)) / 24000f;
    }

    private boolean emitClip(RemixCapturingConsumer sink, Matrix4f root, BakedQuad quad, int word,
                             TextureAtlasSprite sprite, int lo, int hi, RxoClip clip) {
        float du = sprite.getU1()-sprite.getU0(), dv = sprite.getV1()-sprite.getV0();
        long uv=quad.packedUV(0);
        int x=(int)((UVPair.unpackU(uv)-sprite.getU0())*clip.width/du);
        int y=(int)((UVPair.unpackV(uv)-sprite.getV0())*clip.padded/dv)-clip.height-1;
        int entry=y*clip.width+x;
        if (entry<0 || entry>=clip.faces*33 || entry%33!=0) return true;
        if (clip!=currentClip || clipWord!=word) {
            currentClip=clip;
            clipWord=word;
            clipBone=-1;
            if (clip.transform(part,rows,gameTime(),word) && root.determinant3x3()!=0f) {
                root.mul(part,part);
                clipBone=EntityRenderContext.get().pushBone(part);
            }
        }
        if(clipBone<0) return true;
        float[] v=clip.values;
        for(int i=entry+1;i<entry+33;i+=8) {
            sink.acceptModelSpaceVertex(v[i],v[i+1],v[i+2],0xffffffff,
                sprite.getU0()+du*v[i+6], sprite.getV0()+dv*v[i+7]*clip.height/clip.padded,
                v[i+3],v[i+4],v[i+5],lo,hi,clipBone);
        }
        return true;
    }

    boolean emit(RemixCapturingConsumer sink, Matrix4f root, BakedQuad quad, int word,
                         TextureAtlasSprite sprite, int lo, int hi, RxoKartSheet s) {
        float du = sprite.getU1() - sprite.getU0(), dv = sprite.getV1() - sprite.getV0();
        long uv = quad.packedUV(0);
        float x = (UVPair.unpackU(uv) - sprite.getU0()) * s.width / du;
        float y = (UVPair.unpackV(uv) - sprite.getV0()) * s.height / dv;
        int rx = (int) x, ry = (int) y, tile = (int) ((x - rx) * 64) & 31;
        int info = s.record(rx, ry);
        if (info < 0) return true;
        // Only the private mesh bake has no root. It must never allocate a live bone.
        int bone = root == null ? 0 : resolveBone(root, quad, s, info, word);
        if (bone < 0) return true;
        for (int slot : SLOTS) {
            int k = rx + 3 + 8 * slot;
            float u = sprite.getU0() + du * ((tile % s.columns + sint(s,k+6,ry) * 0x1p-22f) * s.tileWidth / s.width);
            float v = sprite.getV0() + dv * ((tile / s.columns + sint(s,k+7,ry) * 0x1p-22f) * s.tileHeight / s.height);
            sink.acceptModelSpaceVertex(sint(s,k,ry)*0x1p-16f, sint(s,k+1,ry)*0x1p-16f, sint(s,k+2,ry)*0x1p-16f,
                0xffffffff, u, v, sint(s,k+3,ry)*0x1p-22f, sint(s,k+4,ry)*0x1p-22f, sint(s,k+5,ry)*0x1p-22f,
                lo, hi, bone);
        }
        return true;
    }

    int resolveBone(Matrix4f root, BakedQuad quad, RxoKartSheet s, int info, int word) {
        if (current != s) {
            current = s;
            if (++generation == 0) { java.util.Arrays.fill(generations, 0); generation++; }
            time = gameTime();
        }
        int owner = info & 255;
        if (generations[owner] != generation) {
            generations[owner] = generation;
            var pose = s.pose(info, word, time);
            indices[owner] = -1;
            if (pose != null) {
                float[] d = pose.rotation(), p = pose.offset();
                var a = quad.position(0);
                var b = quad.position(2);
                // The item root already contains 1/sigma. Only scale offsets from the encoded pivot.
                part.set(d[0]*s.sigma, d[3]*s.sigma, d[6]*s.sigma, 0,
                         d[1]*s.sigma, d[4]*s.sigma, d[7]*s.sigma, 0,
                         d[2]*s.sigma, d[5]*s.sigma, d[8]*s.sigma, 0,
                         (a.x()+b.x())*.5f + p[0]*s.sigma, (a.y()+b.y())*.5f + p[1]*s.sigma,
                         (a.z()+b.z())*.5f + p[2]*s.sigma, 1);
                root.mul(part, part);
                indices[owner] = EntityRenderContext.get().pushBone(part);
            }
        }
        return indices[owner];
    }
}
