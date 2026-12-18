package com.example.kaleidoscopecuisine.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

import java.util.List;

/**
 * Состав продукта разливного автомата «Бриз»: вид, продукты-источники вкуса (по порядку) и цвет жидкости/шарика.
 * color == 0 — «не определён»: клиент берёт средний цвет источников тем же конвейером, что у соков.
 * У мороженого scoops — цвета шариков снизу вверх (до 3): ноль означает «цвет по очередному продукту из sources»,
 * иначе заданный цвет (шарик без начинки).
 */
public record BreezeInfo(Kind kind, List<ResourceLocation> sources, int color, List<Integer> scoops) {
    /** Максимум шариков на одном рожке. */
    public static final int MAX_SCOOPS = 3;

    public BreezeInfo(Kind kind, List<ResourceLocation> sources, int color) {
        this(kind, sources, color, List.of());
    }

    /** Сколько шариков на рожке (у остальных продуктов 1). */
    public int scoopCount() {
        return Math.max(1, this.scoops.size());
    }

    public enum Kind implements StringRepresentable {
        SMOOTHIE("smoothie"), SODA("soda"), COCKTAIL("cocktail"), SLUSH("slush"), POPSICLE("popsicle"),
        ICE_CREAM("ice_cream"), MILKSHAKE("milkshake");

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        public static final StreamCodec<ByteBuf, Kind> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], Kind::ordinal);

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    public static final Codec<BreezeInfo> CODEC = RecordCodecBuilder.create(i -> i.group(
            Kind.CODEC.fieldOf("kind").forGetter(BreezeInfo::kind),
            ResourceLocation.CODEC.listOf().fieldOf("sources").forGetter(BreezeInfo::sources),
            Codec.INT.optionalFieldOf("color", 0).forGetter(BreezeInfo::color),
            Codec.INT.listOf().optionalFieldOf("scoops", List.of()).forGetter(BreezeInfo::scoops)
    ).apply(i, BreezeInfo::new));

    public static final StreamCodec<ByteBuf, BreezeInfo> STREAM_CODEC = StreamCodec.composite(
            Kind.STREAM_CODEC, BreezeInfo::kind,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), BreezeInfo::sources,
            ByteBufCodecs.VAR_INT, BreezeInfo::color,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), BreezeInfo::scoops,
            BreezeInfo::new);
}
