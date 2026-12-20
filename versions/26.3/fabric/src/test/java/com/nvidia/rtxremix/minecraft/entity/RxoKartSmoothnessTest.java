/*
 * Copyright (c) 2026 RetireX Online (RXO)
 * SPDX-License-Identifier: Apache-2.0
 */
package com.nvidia.rtxremix.minecraft.entity;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RxoKartSmoothnessTest {
    @Test void unrelatedOrWrongSizeSpritesNeverChange() {
        var patch = new RxoKartSmoothness();
        var pixels = ByteBuffer.allocate(16);
        assertFalse(patch.repair("block/brick", 2, 2, pixels));
        assertFalse(patch.repair("item/k/sirius", 2, 2, pixels));
        assertEquals(0, patch.applied());
        assertArrayEquals(new byte[16], pixels.array());
    }

    @Test void allLegacyPaintsAndMovingSheetsMatchTheCorrectedExporter() throws Exception {
        String a = System.getenv("RXO_V2_LEGACY"), b = System.getenv("RXO_V2_REFERENCE");
        Assumptions.assumeTrue(a != null && b != null);
        var patch = new RxoKartSmoothness();
        try (var files = Files.walk(Path.of(b))) {
            for (Path p : files.filter(path -> path.toString().endsWith("_s.png")).toList()) {
                Path rel = Path.of(b).relativize(p);
                String id = "item/" + rel.toString().replace('\\','/').replace("_s.png","");
                var old = ImageIO.read(Path.of(a).resolve(rel).toFile());
                var ref = ImageIO.read(p.toFile());
                int w = ref.getWidth(), h = ref.getHeight();
                var buf = ByteBuffer.allocate(w*h*4);
                var expected = ByteBuffer.allocate(w*h*4);
                for (int y=0; y<h; y++) for (int x=0; x<w; x++) {
                    buf.putInt(Integer.rotateLeft(old.getRGB(x,y),8));
                    expected.putInt(Integer.rotateLeft(ref.getRGB(x,y),8));
                }
                buf.flip();
                buf.put(0, (byte)(buf.get(0) ^ 1));
                assertFalse(patch.repair(id,w,h,buf), id);
                buf.put(0, (byte)(buf.get(0) ^ 1));
                assertTrue(patch.repair(id,w,h,buf), id);
                assertEquals(0, buf.position());
                assertArrayEquals(expected.array(), buf.array(), id);
                assertFalse(patch.repair(id,w,h,buf), id);
            }
        }
        assertEquals(249, patch.applied());
    }
}
