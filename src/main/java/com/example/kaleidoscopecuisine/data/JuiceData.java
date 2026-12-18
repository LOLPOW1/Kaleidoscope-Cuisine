package com.example.kaleidoscopecuisine.data;

import com.example.kaleidoscopecuisine.modifier.IngredientModifier;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.List;
import java.util.Optional;

/**
 * Выжимаемый предмет (data map kaleidoscope_cuisine:juice). Всё необязательно, кроме самого наличия записи:
 * color — если не задан, берётся из ingredient_modifiers, иначе клиент определяет цвет по текстуре;
 * nutrition / saturation: -1 = автоматически из FoodProperties продукта; effects добавляются к автоматическим
 * и к ingredient_modifiers; lethal = выпивший умирает мгновенно.
 */
public record JuiceData(Optional<Integer> color, int nutrition, float saturation, int units,
                        List<MobEffectInstance> effects, boolean lethal) {
    /** Запись по умолчанию: всё определяется автоматически (цвет, питательность, эффекты). */
    public static final JuiceData DEFAULT = new JuiceData(Optional.empty(), -1, -1.0F, 1, List.of(), false);

    public static final Codec<JuiceData> CODEC = RecordCodecBuilder.create(i -> i.group(
            IngredientModifier.COLOR_CODEC.optionalFieldOf("color").forGetter(JuiceData::color),
            Codec.INT.optionalFieldOf("nutrition", -1).forGetter(JuiceData::nutrition),
            Codec.FLOAT.optionalFieldOf("saturation", -1.0F).forGetter(JuiceData::saturation),
            Codec.intRange(1, 4).optionalFieldOf("units", 1).forGetter(JuiceData::units),
            MobEffectInstance.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(JuiceData::effects),
            Codec.BOOL.optionalFieldOf("lethal", false).forGetter(JuiceData::lethal)
    ).apply(i, JuiceData::new));
}
