package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.particle.JamBubbleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.registries.BuiltInRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Густой пузырь варенья: мелкий пиксельный пузырёк медленно всплывает у поверхности и лопается (кадры: капля -> пузырь -> кольцо).
 * Цвет — по преобладающему ингредиенту из единого конвейера IngredientColors.
 */
public class JamBubbleParticle extends TextureSheetParticle {
    private final SpriteSet sprites;

    protected JamBubbleParticle(ClientLevel level, double x, double y, double z, int rgb, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.quadSize = 0.035F + this.random.nextFloat() * 0.03F;
        this.lifetime = 10 + this.random.nextInt(10);
        this.gravity = -0.004F; // густая масса: поднимается очень медленно
        this.friction = 0.9F;
        this.xd = (this.random.nextFloat() - 0.5F) * 0.004;
        this.zd = (this.random.nextFloat() - 0.5F) * 0.004;
        this.yd = 0.012 + this.random.nextFloat() * 0.01;
        // чуть темнее и плотнее сырого цвета: варенье карамелизуется
        this.rCol = ((rgb >> 16) & 0xFF) / 255.0F * 0.9F;
        this.gCol = ((rgb >> 8) & 0xFF) / 255.0F * 0.9F;
        this.bCol = (rgb & 0xFF) / 255.0F * 0.9F;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(this.sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<JamBubbleOptions> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Nullable
        @Override
        public Particle createParticle(JamBubbleOptions options, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            int rgb = IngredientColors.cooked(BuiltInRegistries.ITEM.get(options.item()));
            return new JamBubbleParticle(level, x, y, z, rgb, this.sprites);
        }
    }
}
