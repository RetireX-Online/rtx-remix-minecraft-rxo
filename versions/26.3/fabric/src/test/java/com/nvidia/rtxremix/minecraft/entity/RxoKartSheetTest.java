/*
 * SPDX-FileCopyrightText: Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Added for the RetireX Online (RXO) 26.3 build of RTX Remix for Minecraft (not part of NVIDIA's release).
 */
package com.nvidia.rtxremix.minecraft.entity;

import static org.junit.jupiter.api.Assertions.*;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

class RxoKartSheetTest {
    @Test void lateWheelQuadsSurviveTheWholeProductionFleetAndPoolReuse() {
        var sink = new RemixCapturingConsumer(null, true);
        // Full composite quad counts in the protected pack (static and moving poses).
        for (int n : new int[]{4428,5012,6744,5444,4408,5056,4524,5856,5488,7576,7192,6712,6752,5268}) {
            sink.markKartLayer();
            emitDistinctQuads(sink,n);
            assertEquals(n,sink.getVertexCount());
            assertEquals(n/4,sink.getPartCount());
            assertEquals(n/4-1,sink.getPartBone(n/4-1));
            assertEquals(n-1,sink.getPx()[n-1]);
            assertEquals(4095,sink.getPx()[4095]);
            sink.clear();
            assertFalse(sink.isKartLayer());
        }
        emitDistinctQuads(sink,5000);
        assertEquals(4096,sink.getVertexCount());
        sink.clear();
        sink.markKartLayer();
        emitDistinctQuads(sink,9000);
        assertEquals(8192,sink.getVertexCount());
        sink.clear();
    }

    private static void emitDistinctQuads(RemixCapturingConsumer sink, int n) {
        for(int i=0;i<n;i++) sink.acceptModelSpaceVertex(i,0,0,-1,0,0,0,1,0,0,0,i/4);
        sink.finishOpenVertex();
    }

    @Test void readEveryClipAndCompareFrameZeroToThePackedMatrix() throws Exception {
        String file=System.getenv("RXO_TEST_KART_ZIP");
        Assumptions.assumeTrue(file!=null);
        try(var pack=new ZipFile(file)) {
            var clips=RxoClip.load(path -> pack.getInputStream(pack.getEntry("assets/rxo/"+path)));
            assertEquals(212,clips.size());
            var unique=new java.util.HashSet<>(clips.values());
            assertEquals(100,unique.size());
            for (var c:unique) {
                var matrix=new org.joml.Matrix4f();
                float[] rows=new float[12];
                c.transform(matrix,rows,0,0);
                for(int i=0;i<12;i++)assertEquals(c.values[c.faces*33+i],rows[i],1e-6f);
                c.transform(matrix,rows,.99999f,0x123456);
                assertTrue(matrix.isFinite());
            }
            var first=clips.get("item/animation/fx_allay/default/head__default");
            assertEquals(2f,first.values[first.faces*33]);
            assertEquals(.625f,first.values[first.faces*33+7],1e-5f);
        }
    }

    @Test void validateProductionSheetsAndAllPoseLayouts() throws Exception {
        String file = System.getenv("RXO_TEST_KART_ZIP");
        Assumptions.assumeTrue(file != null);
        int layouts = 0;
        try (var pack = new ZipFile(file)) {
            assertEquals(14, RxoKartSheet.SPECS.size());
            for (var spec : RxoKartSheet.SPECS) {
                var entry = pack.getEntry("assets/rxo/textures/item/k/"+spec.name()+".png");
                assertNotNull(entry, spec.name());
                byte[] data;
                try (var stream = pack.getInputStream(entry)) { data=stream.readAllBytes(); }
                var sheet = new RxoKartSheet(spec,data);
                String id = "item/" + spec.name(), carrier = "item/k/" + spec.name();
                var tables = java.util.Map.of(id, sheet, carrier, sheet);
                assertTrue(RxoKartCapture.isRestCopy(tables, id + "/default/black", 0, 0xfefefe));
                assertTrue(RxoKartCapture.isRestCopy(tables, id + "/default/undyed_glow", 1, 0xfdfefe));
                assertFalse(RxoKartCapture.isRestCopy(tables, carrier, 0, 0xfefefe));
                assertFalse(RxoKartCapture.isRestCopy(tables, carrier, 1, 0xfdfefe));
                data[0]^=1;
                assertThrows(java.io.IOException.class, () -> new RxoKartSheet(spec,data));
                int records = 0;
                var seen = new java.util.HashSet<Integer>();
                for (int y=sheet.header+1; y<sheet.height; y++) for (int x=0;x+35<=sheet.width;x+=35) {
                    int info = sheet.record(x,y);
                    if (info < 0) continue;
                    records++;
                    if (!seen.add(info)) continue;
                    layouts |= 1 << (info>>8);
                    for (int word : new int[]{0, 2048, 0x315f51, 0xffffff}) {
                        for (float time : new float[]{0, .125f, .9999999f}) {
                            var pose = sheet.pose(info,word,time);
                            if (pose==null) continue; // intentionally hidden part
                            for (float a : pose.rotation()) assertTrue(Float.isFinite(a));
                            for (float a : pose.offset()) assertTrue(Float.isFinite(a));
                        }
                    }
                }
                assertTrue(records>0, spec.name());
            }
        }
        assertEquals(255, layouts);
    }
}
