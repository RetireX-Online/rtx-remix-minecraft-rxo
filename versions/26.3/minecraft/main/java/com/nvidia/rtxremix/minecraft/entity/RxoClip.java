/*
 * SPDX-FileCopyrightText: Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Added for the RetireX Online (RXO) 26.3 build of RTX Remix for Minecraft (not part of NVIDIA's release).
 */
package com.nvidia.rtxremix.minecraft.entity;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import org.joml.Matrix4f;

/** Reader for the existing RXO affine-clip-v1 sprites. The data area never becomes visible geometry. */
final class RxoClip {
    interface Source { InputStream open(String path) throws IOException; }
    final int width, height, padded, faces, frames;
    final float period;
    final boolean loop;
    final float[] values;

    static Map<String,RxoClip> load(Source src) throws Exception {
        Map<String,RxoClip> result = new HashMap<>();
        Map<Integer,RxoClip> models = new HashMap<>();
        var digest = MessageDigest.getInstance("SHA-256");
        try (var index = RxoClip.class.getResourceAsStream("/rxo-clips-v1.txt")) {
            if (index == null) throw new IOException("Missing RXO clip index");
            for (String line : new String(index.readAllBytes(), StandardCharsets.UTF_8).lines().toList()) {
                String[] f = line.split(" ");
                int id = Integer.parseInt(f[1]);
                try (var stream = src.open("textures/"+f[0]+".png")) {
                    byte[] data = stream.readNBytes(4*1024*1024);
                    if (!HexFormat.of().formatHex(digest.digest(data)).equals(f[6]))
                        throw new IOException("Unrecognized animation: "+f[0]);
                    // Paint variants share the same clip, vertex and UV table.
                    RxoClip clip = models.get(id);
                    if (clip == null) {
                        clip = new RxoClip(data, id, Integer.parseInt(f[2]), Integer.parseInt(f[3]),
                                           Float.parseFloat(f[4]), Boolean.parseBoolean(f[5]));
                        models.put(id,clip);
                    }
                    result.put(f[0],clip);
                }
            }
        }
        if (result.size()!=212 || models.size()!=100) throw new IOException("Incomplete clip catalog");
        return Map.copyOf(result);
    }

    private RxoClip(byte[] data, int mesh, int faces, int frames, float period, boolean loop) throws IOException {
        this.faces=faces;
        this.frames=frames;
        this.period=period;
        this.loop=loop;
        try (var image = NativeImage.read(data)) {
            width=image.getWidth();
            padded=image.getHeight();
            int row=0;
            while (row<padded && (image.getPixel(0,row)!=0xff52584f || image.getPixel(1,row)!=0xff434c50
                   || image.getPixel(2,row)!=0xff263004)) row++;
            height=row;
            values=new float[faces*33 + frames*12];
            if (height+1+(values.length+width-1)/width>padded) throw new IOException("Missing RXO clip header");
            for (int i=0; i<values.length; i++) {
                int pixel = image.getPixel(i%width,height+1+i/width);
                if (i<faces*33 && i%33==0) {
                    int face=i/33;
                    if (pixel!=(0xfd000000 | ((face&255)<<16) | (face&0xff00) | mesh))
                        throw new IOException("Invalid RXO face marker");
                } else {
                    values[i]=Float.intBitsToFloat(Integer.rotateLeft(pixel,8));
                    if (!Float.isFinite(values[i])) throw new IOException("Invalid RXO clip sample");
                }
            }
        }
    }

    // The display provides the yaw and the baked east-facing point is at (0.5,0.5,0.5).
    // Use the exact GameTime phase and row interpolation of rxo_animation_clip.glsl.
    boolean transform(Matrix4f out, float[] rows, float time, int color) {
        float seconds=time*1200f, encoded=(color&0xffffff)*0x1p-24f;
        float phase;
        if (loop) phase=RxoKartSheet.fract(seconds/period+encoded);
        else phase=Math.min(1f, ((seconds+encoded*1200f)%1200f)/period);
        float frame=phase*(loop ? frames : frames-1);
        int a=Math.min((int)frame,frames-1), b=loop ? (a+1)%frames : Math.min(a+1,frames-1);
        float f=frame-(float)Math.floor(frame);
        int base=faces*33;
        for(int i=0;i<12;i++) rows[i]=values[base+a*12+i]*(1-f)+values[base+b*12+i]*f;
        out.set(rows[0],rows[4],rows[8],0, rows[1],rows[5],rows[9],0,
                rows[2],rows[6],rows[10],0, rows[3]+.5f,rows[7]+.5f,rows[11]+.5f,1);
        return Math.abs(out.determinant3x3())>=1e-7f;
    }
}
