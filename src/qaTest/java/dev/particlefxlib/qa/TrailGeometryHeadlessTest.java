package dev.particlefxlib.qa;

import dev.particlefxlib.api.client.SoftOrbParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

/** Real Minecraft vertex formats and native buffers, without creating a game or GL context. */
class TrailGeometryHeadlessTest {
    @Test void checkPackedVerticesWithoutStartingMinecraft() throws Exception {
        var field=SoftOrbParticle.class.getDeclaredField("orbSprites");field.setAccessible(true);
        var before=field.get(null);
        field.set(null,new SpriteSet() {
            public TextureAtlasSprite get(int age,int life) {return null;}
            public TextureAtlasSprite get(RandomSource random) {return null;}
        });
        try {TrailOptimizationQa.run();}finally {field.set(null,before);}
    }
}
