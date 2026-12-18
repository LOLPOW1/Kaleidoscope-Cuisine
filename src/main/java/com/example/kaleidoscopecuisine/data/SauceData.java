package com.example.kaleidoscopecuisine.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.List;

/**
 * Содержимое бутылки соуса: сколько порций осталось, цвет (RGB), питательность, насыщение и эффекты одной порции.
 * sources — продукты, из которых сварен соус (у овощного соуса это овощи; показываются в названии), у шефских соусов пусто.
 */
public record SauceData(int uses, int color, int nutrition, float saturation, List<MobEffectInstance> effects,
                        List<ResourceLocation> sources) {
    public static final int USES_PER_BOTTLE = 4;

    public SauceData(int uses, int color, int nutrition, float saturation, List<MobEffectInstance> effects) {
        this(uses, color, nutrition, saturation, effects, List.of());
    }

    public static final Codec<SauceData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("uses").forGetter(SauceData::uses),
            Codec.INT.fieldOf("color").forGetter(SauceData::color),
            Codec.INT.optionalFieldOf("nutrition", 0).forGetter(SauceData::nutrition),
            Codec.FLOAT.optionalFieldOf("saturation", 0.0F).forGetter(SauceData::saturation),
            MobEffectInstance.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(SauceData::effects),
            ResourceLocation.CODEC.listOf().optionalFieldOf("sources", List.of()).forGetter(SauceData::sources)
    ).apply(i, SauceData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SauceData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SauceData::uses,
            ByteBufCodecs.VAR_INT, SauceData::color,
            ByteBufCodecs.VAR_INT, SauceData::nutrition,
            ByteBufCodecs.FLOAT, SauceData::saturation,
            MobEffectInstance.STREAM_CODEC.apply(ByteBufCodecs.list()), SauceData::effects,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), SauceData::sources,
            SauceData::new);

    public SauceData withUses(int uses) {
        return new SauceData(uses, this.color, this.nutrition, this.saturation, this.effects, this.sources);
    }
}
