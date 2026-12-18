package com.example.kaleidoscopecuisine.data;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * Мастерство приготовления блюда (зависит от нарезки и переворачиваний лопаткой).
 * Хранится ступенью, а не числом, чтобы одинаковые блюда продолжали складываться в стопки.
 * Это НЕ качество Kaleidoscope (оно зависит от набора ингредиентов) — две независимые оси.
 */
public enum Technique implements StringRepresentable {
    POOR("poor", 0.6F, ChatFormatting.DARK_GRAY),
    GOOD("good", 1.0F, ChatFormatting.WHITE),
    EXCELLENT("excellent", 1.25F, ChatFormatting.GREEN),
    MASTERPIECE("masterpiece", 1.5F, ChatFormatting.GOLD);

    public static final Codec<Technique> CODEC = StringRepresentable.fromEnum(Technique::values);
    public static final StreamCodec<ByteBuf, Technique> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[i], Technique::ordinal);

    private final String name;
    private final float multiplier;
    private final ChatFormatting color;

    Technique(String name, float multiplier, ChatFormatting color) {
        this.name = name;
        this.multiplier = multiplier;
        this.color = color;
    }

    /** Множитель сытости и насыщения. */
    public float multiplier() {
        return multiplier;
    }

    public ChatFormatting color() {
        return color;
    }

    public static Technique fromScore(int score) {
        if (score < 35) return POOR;
        if (score < 60) return GOOD;
        if (score < 85) return EXCELLENT;
        return MASTERPIECE;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
