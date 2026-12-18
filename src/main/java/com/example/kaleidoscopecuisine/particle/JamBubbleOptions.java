package com.example.kaleidoscopecuisine.particle;

import com.example.kaleidoscopecuisine.init.ModParticles;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Пузырь кипящего варенья. Сервер не знает цветов (их считает клиент по текстурам), поэтому передаёт предмет-источник,
 * а цвет частицы клиент берёт из единого конвейера IngredientColors.
 */
public record JamBubbleOptions(ResourceLocation item) implements ParticleOptions {
    public static final MapCodec<JamBubbleOptions> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("item").forGetter(JamBubbleOptions::item)
    ).apply(i, JamBubbleOptions::new));

    public static final StreamCodec<ByteBuf, JamBubbleOptions> STREAM_CODEC =
            ResourceLocation.STREAM_CODEC.map(JamBubbleOptions::new, JamBubbleOptions::item);

    @Override
    public ParticleType<?> getType() {
        return ModParticles.JAM_BUBBLE.get();
    }
}
