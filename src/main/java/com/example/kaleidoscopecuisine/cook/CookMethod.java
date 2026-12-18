package com.example.kaleidoscopecuisine.cook;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** Способ приготовления блюда: определяет название по умолчанию (ключ lang item.kaleidoscope_cuisine.dish.<name>.N). */
public enum CookMethod implements StringRepresentable {
    /** Жаркое в воке. */
    FRIED,
    /** Фритюр: 4-5 слоёв жира в воке. */
    DEEP_FRIED,
    /** Суп из горшка. */
    BOILED,
    /** Варенье из горшка (сахар + мёд + плоды). */
    JAM,
    /** Консервы: блюдо или нарезка в стеклянной банке. */
    CANNED;

    public static final Codec<CookMethod> CODEC = StringRepresentable.fromEnum(CookMethod::values);
    public static final StreamCodec<ByteBuf, CookMethod> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], CookMethod::ordinal);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
