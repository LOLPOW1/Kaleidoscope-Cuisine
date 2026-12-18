package com.example.kaleidoscopecuisine.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.List;

/**
 * Компонент смешанной жидкости (настой из таза): продукты-источники (по ним клиент смешивает цвет), цвет (0 = смешать по
 * источникам), два выбранных эффекта на срок {@link #STORED_TICKS} (потолок 15 секунд: он раскрывается только в «Шедевре», а
 * напрямую из бутылки эффекты идут до 10 секунд) и питательность с насыщением.
 */
public record MixedInfo(List<ResourceLocation> sources, int color, List<MobEffectInstance> effects, int nutrition, float saturation) {
    /** Хранимая длительность эффектов: 15 секунд. */
    public static final int STORED_TICKS = 300;
    /** Потолок при питье напрямую из бутылки: 10 секунд. */
    public static final int DRINK_TICKS = 200;

    public static final Codec<MixedInfo> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.listOf().fieldOf("sources").forGetter(MixedInfo::sources),
            Codec.INT.optionalFieldOf("color", 0).forGetter(MixedInfo::color),
            LenientCodecs.EFFECTS.optionalFieldOf("effects", List.of()).forGetter(MixedInfo::effects),
            Codec.INT.optionalFieldOf("nutrition", 1).forGetter(MixedInfo::nutrition),
            Codec.FLOAT.optionalFieldOf("saturation", 0.0F).forGetter(MixedInfo::saturation)
    ).apply(i, MixedInfo::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MixedInfo> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), MixedInfo::sources,
            ByteBufCodecs.VAR_INT, MixedInfo::color,
            MobEffectInstance.STREAM_CODEC.apply(ByteBufCodecs.list()), MixedInfo::effects,
            ByteBufCodecs.VAR_INT, MixedInfo::nutrition,
            ByteBufCodecs.FLOAT, MixedInfo::saturation,
            MixedInfo::new);
}
