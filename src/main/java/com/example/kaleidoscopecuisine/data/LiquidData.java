package com.example.kaleidoscopecuisine.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.List;

/**
 * Жидкость для вока (data map kaleidoscope_cuisine:liquid).
 * layers — сколько слоёв занимает один предмет (ведро = 3), heat — множитель скорости нагрева,
 * nutrition/saturation и effects добавляются к блюду при употреблении; sources: продукты смешанной жидкости (цвет слоя
 * клиент смешивает по ним).
 */
public record LiquidData(int color, int layers, float heat, int nutrition, float saturation,
                         List<MobEffectInstance> effects, List<ResourceLocation> sources) {
    /** Обычная жидкость без списка источников. */
    public LiquidData(int color, int layers, float heat, int nutrition, float saturation, List<MobEffectInstance> effects) {
        this(color, layers, heat, nutrition, saturation, effects, List.of());
    }

    public static final LiquidData WATER = new LiquidData(0x3F76E4, 1, 0.5F, 0, 0.0F, List.of());

    public static final Codec<LiquidData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("color").forGetter(LiquidData::color),
            Codec.intRange(1, 4).optionalFieldOf("layers", 1).forGetter(LiquidData::layers),
            Codec.FLOAT.optionalFieldOf("heat", 0.8F).forGetter(LiquidData::heat),
            Codec.INT.optionalFieldOf("nutrition", 0).forGetter(LiquidData::nutrition),
            Codec.FLOAT.optionalFieldOf("saturation", 0.0F).forGetter(LiquidData::saturation),
            LenientCodecs.EFFECTS.optionalFieldOf("effects", List.of()).forGetter(LiquidData::effects),
            ResourceLocation.CODEC.listOf().optionalFieldOf("sources", List.of()).forGetter(LiquidData::sources)
    ).apply(i, LiquidData::new));
}
