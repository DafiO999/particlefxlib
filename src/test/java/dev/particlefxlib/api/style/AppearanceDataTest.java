package dev.particlefxlib.api.style;

import dev.particlefxlib.internal.render.AppearanceData;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AppearanceDataTest {
    @Test void defaultsPreserveEveryLegacyVertexBit() {
        for (int seed : new int[]{0, 17, 2048, 4095}) {
            for (var shape : OrbStyle.Shape.values()) {
                for (int amount : new int[]{0, 128, 255}) {
                    int material = 16384 + shape.code() * 256 + amount;
                    assertEquals((material << 16) | seed, AppearanceData.pack(seed, material, AppearanceData.sharpnessCode(1)));
                    material = shape.code() * 256 + 255;
                    assertEquals((material << 16) | seed, AppearanceData.pack(seed, material, 0));
                }
            }
        }
        assertEquals(1024 << 16, AppearanceData.pack(0, 1024, 0));
        assertEquals(0xF000F0, AppearanceData.pack(240, 240, 0));
    }

    @Test void allSharpnessCodesSurviveSignedGpuAttributesWithoutCorruptingMaterialsOrSeeds() {
        for (int code = 0; code <= 255; code++) {
            for (int material : new int[]{16384, 16384 + 4 * 256 + 255, 4 * 256 + 255, 1024, 240}) {
                int packed = AppearanceData.pack(4095, material, code);
                // Minecraft's particle/overlay formats expose signed 16-bit components to GLSL.
                int x = (short) packed, y = (short) (packed >>> 16);
                assertEquals(4095, x & 4095);
                assertEquals(material, y & 0x47FF);
                int decoded = ((x >> 12) & 15) | ((y >> 7) & 112) | ((y >> 8) & 128);
                assertEquals(code, decoded);
            }
        }
    }

    @Test void stylePrecisionIsBoundedAcrossTheFullRange() {
        assertEquals(0, AppearanceData.sharpnessCode(1));
        for (int i = 0; i <= 1000; i++) {
            float value = .25f + 3.75f * i / 1000;
            int code = AppearanceData.sharpnessCode(value);
            double decoded = code == 0 ? 1 : Math.pow(2, (code - 1) / 63.5 - 2);
            assertTrue(Math.abs(decoded / value - 1) < .0056);
        }
    }
}
