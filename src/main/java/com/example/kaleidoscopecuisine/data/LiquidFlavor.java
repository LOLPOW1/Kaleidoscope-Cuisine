package com.example.kaleidoscopecuisine.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.List;

/**
 * Добавка к блюду из вока (extraSaturation: насыщение в очках, добавляется напрямую, например от специй) (жидкости, редкие ингредиенты) и предел питательности при малом числе помешиваний (-1 = нет). Применяется при употреблении.
 * additivePoints — скрытый счётчик очков добавок (жидкости, специи, соусы) в порядке добавления: пока он не больше
 * {@link com.example.kaleidoscopecuisine.cook.AdditiveBudget#MAX_POINTS}, добавка отдаёт свой эффект, дальше только насыщение.
 */
public record LiquidFlavor(List<MobEffectInstance> effects, int nutrition, float saturation, int nutritionCap, float extraSaturation,
                           int additivePoints, int maxTicksOverride) {
    public LiquidFlavor(List<MobEffectInstance> effects, int nutrition, float saturation, int nutritionCap) {
        this(effects, nutrition, saturation, nutritionCap, 0.0F, 0, 0);
    }

    public LiquidFlavor(List<MobEffectInstance> effects, int nutrition, float saturation, int nutritionCap, float extraSaturation) {
        this(effects, nutrition, saturation, nutritionCap, extraSaturation, 0, 0);
    }

    public LiquidFlavor(List<MobEffectInstance> effects, int nutrition, float saturation, int nutritionCap, float extraSaturation,
                        int additivePoints) {
        this(effects, nutrition, saturation, nutritionCap, extraSaturation, additivePoints, 0);
    }

    public static final Codec<LiquidFlavor> CODEC = RecordCodecBuilder.create(i -> i.group(
            LenientCodecs.EFFECTS.fieldOf("effects").forGetter(LiquidFlavor::effects),
            Codec.INT.fieldOf("nutrition").forGetter(LiquidFlavor::nutrition),
            Codec.FLOAT.fieldOf("saturation").forGetter(LiquidFlavor::saturation),
            Codec.INT.optionalFieldOf("nutrition_cap", -1).forGetter(LiquidFlavor::nutritionCap),
            Codec.FLOAT.optionalFieldOf("extra_saturation", 0.0F).forGetter(LiquidFlavor::extraSaturation),
            Codec.INT.optionalFieldOf("additive_points", 0).forGetter(LiquidFlavor::additivePoints),
            Codec.INT.optionalFieldOf("max_ticks_override", 0).forGetter(LiquidFlavor::maxTicksOverride)
    ).apply(i, LiquidFlavor::new));

       public static final StreamCodec<RegistryFriendlyByteBuf, LiquidFlavor> STREAM_CODEC = StreamCodec.of(
            (buf, val) -> {
                MobEffectInstance.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, val.effects());
                ByteBufCodecs.VAR_INT.encode(buf, val.nutrition());
                ByteBufCodecs.FLOAT.encode(buf, val.saturation());
                ByteBufCodecs.VAR_INT.encode(buf, val.nutritionCap());
                ByteBufCodecs.FLOAT.encode(buf, val.extraSaturation());
                ByteBufCodecs.VAR_INT.encode(buf, val.additivePoints());
                ByteBufCodecs.VAR_INT.encode(buf, val.maxTicksOverride());
            },
            buf -> new LiquidFlavor(
                    MobEffectInstance.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf)
            )
    );


    /** Копия с другим списком эффектов; остальные поля (в том числе очки добавок) сохраняются. */
    public LiquidFlavor withEffects(List<MobEffectInstance> effects) {
        return new LiquidFlavor(effects, this.nutrition, this.saturation, this.nutritionCap, this.extraSaturation, this.additivePoints, this.maxTicksOverride);
    }

    /** Копия с другим пределом питательности; остальные поля сохраняются. */
    public LiquidFlavor withNutritionCap(int cap) {
        return new LiquidFlavor(this.effects, this.nutrition, this.saturation, cap, this.extraSaturation, this.additivePoints, this.maxTicksOverride);
    }

    /** Копия с потолком длительности эффектов (смешанная жидкость в «Шедевре»: до 15 секунд). */
    public LiquidFlavor withMaxTicksOverride(int ticks) {
        return new LiquidFlavor(this.effects, this.nutrition, this.saturation, this.nutritionCap, this.extraSaturation, this.additivePoints, ticks);
    }
}
