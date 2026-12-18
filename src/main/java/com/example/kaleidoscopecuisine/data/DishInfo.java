package com.example.kaleidoscopecuisine.data;

import com.example.kaleidoscopecuisine.cook.CookMethod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Состав блюда без рецепта Kaleidoscope. traits — признаки приготовления (DishTraits) для описания вкуса. status — порядковый номер CookStatus (процентов у клиента нет). charred — сгорело, method — способ приготовления (жаркое, фритюр, суп, варенье, консервы). */
public record DishInfo(List<ResourceLocation> ingredients, int status, boolean charred, CookMethod method, int traits) {
    /** Без признаков приготовления (консервы из нарезки и т.п.). */
    public DishInfo(List<ResourceLocation> ingredients, int status, boolean charred, CookMethod method) {
        this(ingredients, status, charred, method, 0);
    }

    /** Новая копия с другими признаками приготовления (DishTraits) для описания вкуса. */
    public DishInfo withTraits(int traits) {
        return new DishInfo(this.ingredients, this.status, this.charred, this.method, traits);
    }

    public static final Codec<DishInfo> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.listOf().fieldOf("ingredients").forGetter(DishInfo::ingredients),
            Codec.INT.fieldOf("status").forGetter(DishInfo::status),
            Codec.BOOL.optionalFieldOf("charred", false).forGetter(DishInfo::charred),
            CookMethod.CODEC.optionalFieldOf("method", CookMethod.FRIED).forGetter(DishInfo::method),
            Codec.INT.optionalFieldOf("traits", 0).forGetter(DishInfo::traits)
    ).apply(i, DishInfo::new));

    public static final StreamCodec<ByteBuf, DishInfo> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), DishInfo::ingredients,
            ByteBufCodecs.VAR_INT, DishInfo::status,
            ByteBufCodecs.BOOL, DishInfo::charred,
            CookMethod.STREAM_CODEC, DishInfo::method,
            ByteBufCodecs.VAR_INT, DishInfo::traits,
            DishInfo::new);
}
