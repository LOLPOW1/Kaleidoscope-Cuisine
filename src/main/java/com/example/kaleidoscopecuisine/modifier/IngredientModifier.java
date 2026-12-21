package com.example.kaleidoscopecuisine.modifier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.List;
import java.util.Optional;

/**
 * Описание свойств ингредиента из data/&lt;namespace&gt;/ingredient_modifiers/*.json. Файл содержит один объект или список
 * «modifiers» (так устроен встроенный default_keywords.json). Подбор предмета идёт по трём ступеням, высшая побеждает:
 * <pre>
 * 1. items:    точные id предметов                          "minecraft:enchanted_golden_apple"
 * 2. tags:     теги предметов (и записи «#тег» в items)      "c:foods/vegetable"
 * 3. keywords: слова в пути id предмета, без учёта регистра, только для еды, напитков и ингредиентов   "chicken"
 * </pre>
 * Поля остальных свойств: raw_color и cooked_color (строка #RRGGBB или число), effects (фиксированные, без случайности),
 * mastery (бонус к мастерству, 0..100), priority (у кого выше, тот первым задаёт цвет), elegant (необязательный флаг, по умолчанию
 * false: изысканный деликатес считается редким ингредиентом в усилии повара; работает на всех трёх ступенях: items, tags, keywords).
 * Эффект записывается как
 * {"effect": "minecraft:regeneration", "duration": 200, "amplifier": 1} (допустим и ключ "id").
 * Для предметов без описания всё определяется автоматически: цвет по текстуре (клиент), питательность и эффекты из FoodProperties.
 */
public record IngredientModifier(List<String> items, List<String> tags, List<String> keywords, Optional<Integer> rawColor,
                                 Optional<Integer> cookedColor, List<MobEffectInstance> effects, float mastery, int priority,
                                 boolean elegant) {

    /** Цвет числом или строкой «#RRGGBB» / «0xRRGGBB». */
    public static final Codec<Integer> COLOR_CODEC = Codec.withAlternative(Codec.INT,
            Codec.STRING.comapFlatMap(IngredientModifier::parseColor, color -> String.format("#%06X", color & 0xFFFFFF)));

    /** Эффект с id в ключе «effect» (как в default_keywords.json) или «id» (как у ванильных эффектов). */
    public static final Codec<MobEffectInstance> EFFECT_CODEC = RecordCodecBuilder.<EffectSpec>create(i -> i.group(
            ResourceLocation.CODEC.optionalFieldOf("effect").forGetter(EffectSpec::effect),
            ResourceLocation.CODEC.optionalFieldOf("id").forGetter(EffectSpec::id),
            Codec.INT.optionalFieldOf("duration", 200).forGetter(EffectSpec::duration),
            Codec.INT.optionalFieldOf("amplifier", 0).forGetter(EffectSpec::amplifier)
    ).apply(i, EffectSpec::new)).flatXmap(IngredientModifier::toEffect, IngredientModifier::fromEffect);

    private record EffectSpec(Optional<ResourceLocation> effect, Optional<ResourceLocation> id, int duration, int amplifier) {}

    private static DataResult<EffectSpec> fromEffect(MobEffectInstance effect) {
        return effect.getEffect().unwrapKey().<DataResult<EffectSpec>>map(key -> DataResult.success(
                new EffectSpec(Optional.of(key.location()), Optional.empty(), effect.getDuration(), effect.getAmplifier())))
                .orElseGet(() -> DataResult.error(() -> "Unregistered effect"));
    }

    private static DataResult<MobEffectInstance> toEffect(EffectSpec spec) {
        ResourceLocation key = spec.effect().or(spec::id).orElse(null);
        if (key == null) {
            return DataResult.error(() -> "Effect needs an \"effect\" or \"id\" key");
        }
        Optional<Holder.Reference<MobEffect>> holder = BuiltInRegistries.MOB_EFFECT.getHolder(key);
        return holder.<DataResult<MobEffectInstance>>map(h -> DataResult.success(
                new MobEffectInstance(h, spec.duration(), spec.amplifier()))).orElseGet(() -> DataResult.error(() -> "Unknown effect " + key));
    }

    public static final Codec<IngredientModifier> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().optionalFieldOf("items", List.of()).forGetter(IngredientModifier::items),
            Codec.STRING.listOf().optionalFieldOf("tags", List.of()).forGetter(IngredientModifier::tags),
            Codec.STRING.listOf().optionalFieldOf("keywords", List.of()).forGetter(IngredientModifier::keywords),
            COLOR_CODEC.optionalFieldOf("raw_color").forGetter(IngredientModifier::rawColor),
            COLOR_CODEC.optionalFieldOf("cooked_color").forGetter(IngredientModifier::cookedColor),
            EFFECT_CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(IngredientModifier::effects),
            Codec.FLOAT.optionalFieldOf("mastery", 0.0F).forGetter(IngredientModifier::mastery),
            Codec.INT.optionalFieldOf("priority", 0).forGetter(IngredientModifier::priority),
            Codec.BOOL.optionalFieldOf("elegant", false).forGetter(IngredientModifier::elegant)
    ).apply(i, IngredientModifier::new));

    /** Файл может быть одним описанием или объектом {"modifiers": [ ... ]}. */
    public static final Codec<List<IngredientModifier>> FILE_CODEC = Codec.withAlternative(
            RecordCodecBuilder.<List<IngredientModifier>>create(i -> i.group(
                    CODEC.listOf().fieldOf("modifiers").forGetter(list -> list)
            ).apply(i, list -> list)),
            CODEC.xmap(List::of, list -> list.get(0)));

    public static final StreamCodec<RegistryFriendlyByteBuf, IngredientModifier> STREAM_CODEC = StreamCodec.of(
            (buf, modifier) -> {
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(buf, modifier.items());
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(buf, modifier.tags());
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(buf, modifier.keywords());
                ByteBufCodecs.optional(ByteBufCodecs.INT).encode(buf, modifier.rawColor());
                ByteBufCodecs.optional(ByteBufCodecs.INT).encode(buf, modifier.cookedColor());
                MobEffectInstance.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, modifier.effects());
                buf.writeFloat(modifier.mastery());
                ByteBufCodecs.VAR_INT.encode(buf, modifier.priority());
                buf.writeBoolean(modifier.elegant());
            },
            buf -> new IngredientModifier(
                    ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(buf),
                    ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(buf),
                    ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(buf),
                    ByteBufCodecs.optional(ByteBufCodecs.INT).decode(buf),
                    ByteBufCodecs.optional(ByteBufCodecs.INT).decode(buf),
                    MobEffectInstance.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                    buf.readFloat(),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    buf.readBoolean()));

    private static DataResult<Integer> parseColor(String text) {
        String hex = text.trim().replace("#", "").replace("0x", "").replace("0X", "");
        try {
            return DataResult.success(Integer.parseInt(hex, 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return DataResult.error(() -> "Bad color: " + text);
        }
    }
}
