package com.example.kaleidoscopecuisine.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.food.FoodProperties;

import java.util.List;

/**
 * Награда за выдержку запечатанной банки: усиленные эффекты и дополнительная питательность. Выдаётся при употреблении
 * только если банка созрела (см. CannedJarItem); пока банка не выдержана, она даёт лишь базовую питательность.
 */
public record AgedFood(List<FoodProperties.PossibleEffect> effects, int nutrition, float saturation) {
    public static final Codec<AgedFood> CODEC = RecordCodecBuilder.create(i -> i.group(
            FoodProperties.PossibleEffect.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(AgedFood::effects),
            Codec.INT.optionalFieldOf("nutrition", 0).forGetter(AgedFood::nutrition),
            Codec.FLOAT.optionalFieldOf("saturation", 0.0F).forGetter(AgedFood::saturation)
    ).apply(i, AgedFood::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, AgedFood> STREAM_CODEC = StreamCodec.composite(
            FoodProperties.PossibleEffect.STREAM_CODEC.apply(ByteBufCodecs.list()), AgedFood::effects,
            ByteBufCodecs.VAR_INT, AgedFood::nutrition,
            ByteBufCodecs.FLOAT, AgedFood::saturation,
            AgedFood::new);
}
