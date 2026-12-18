package com.example.kaleidoscopecuisine.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/** Компонент бутылки с соком: из чего выжат и цвет жидкости (для тонировки модели). */
public record JuiceInfo(ResourceLocation source, int color) {
    public static final Codec<JuiceInfo> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("source").forGetter(JuiceInfo::source),
            Codec.INT.fieldOf("color").forGetter(JuiceInfo::color)
    ).apply(i, JuiceInfo::new));

    public static final StreamCodec<ByteBuf, JuiceInfo> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, JuiceInfo::source,
            ByteBufCodecs.VAR_INT, JuiceInfo::color,
            JuiceInfo::new);
}
