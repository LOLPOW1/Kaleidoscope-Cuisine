package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import java.util.Optional;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.ModComponents;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Уровень 1 («автомат»): эффекты из ванильных FoodProperties переносятся в блюдо. */
public final class FoodEffects {
    /** Потолок длительности при сложении одинаковых эффектов разных ингредиентов: 3 минуты. */
    private static final int MAX_COMBINED_TICKS = 3 * 60 * 20;

    /** Все эффекты еды как есть (сок из сырого продукта сохраняет его риски); см. {@link #fromFood(FoodProperties, float, boolean)}. */
    public static List<MobEffectInstance> fromFood(@Nullable FoodProperties food, float durationFactor) {
        return fromFood(food, durationFactor, false);
    }

    /**
     * Эффекты еды для блюда; вероятность < 1 уменьшает длительность (но не ниже половины), коэффициент — от формы нарезки.
     * Вероятностные вредные эффекты (голод от сырой курицы, отравление картофелем) — это риски именно СЫРОЙ еды:
     * у приготовленного продукта (cooked) они не переносятся в блюдо. Гарантированные (паук, иглобрюх) остаются всегда.
     */
    public static List<MobEffectInstance> fromFood(@Nullable FoodProperties food, float durationFactor, boolean cooked) {
        List<MobEffectInstance> result = new ArrayList<>();
        if (food == null) {
            return result;
        }
        for (FoodProperties.PossibleEffect possible : food.effects()) {
            if (possible.probability() <= 0.0F) {
                continue;
            }
            if (cooked && possible.probability() < 1.0F
                    && possible.effect().getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                continue;
            }
            result.add(scale(possible.effect(), Math.max(0.5F, possible.probability()) * durationFactor));
        }
        return result;
    }

    public static MobEffectInstance scale(MobEffectInstance effect, float factor) {
        return new MobEffectInstance(effect.getEffect(), Math.max(1, Math.round(effect.getDuration() * factor)),
                effect.getAmplifier());
    }

    /** Одинаковые эффекты не копятся: остаётся максимальная длительность и уровень. */
    public static List<MobEffectInstance> merge(List<MobEffectInstance> effects) {
        Map<Holder<MobEffect>, MobEffectInstance> merged = new LinkedHashMap<>();
        for (MobEffectInstance effect : effects) {
            merged.merge(effect.getEffect(), new MobEffectInstance(effect), (a, b) -> new MobEffectInstance(a.getEffect(),
                    extendedDuration(a.getDuration(), b.getDuration()), Math.max(a.getAmplifier(), b.getAmplifier())));
        }
        return new ArrayList<>(merged.values());
    }

    /**
     * Один и тот же эффект от нескольких ингредиентов (например, общий вторичный эффект) складывается по длительности,
     * чтобы сочетания продуктов усиливали друг друга, но не дольше 3 минут; уже более долгий исходный эффект не урезается.
     */
    private static int extendedDuration(int a, int b) {
        return Math.min(a + b, Math.max(MAX_COMBINED_TICKS, Math.max(a, b)));
    }

    /** Эффекты с вдвое большей длительностью (корица из Спецмола). */
    public static List<MobEffectInstance> doubleDurations(List<MobEffectInstance> effects) {
        List<MobEffectInstance> doubled = new ArrayList<>();
        for (MobEffectInstance effect : effects) {
            doubled.add(new MobEffectInstance(effect.getEffect(), effect.getDuration() * 2, effect.getAmplifier(),
                    effect.isAmbient(), effect.isVisible(), effect.showIcon()));
        }
        return doubled;
    }

    // ------------------------------------------------------------ ступени мастерства: допуск и потолок длительности

    /**
     * Потолок длительности любого невредного эффекта блюда: Обычное 6 с, Хорошее и Отличное 10 с, Шедевр 14 с. Ступень ограничивает
     * длительность, а эффекты мода (kaleidoscope_cuisine:*) выдаются только «Отличному» и «Шедевру»; эффекты ингредиентов, жидкостей
     * и специй остальных пространств имён получают блюда любого качества, в том числе «Обычного».
     */
    private static final int[] TIER_MAX_TICKS = {120, 200, 200, 280};
    /** Потолок сладостей и напитков «Бриза» (варенье, вафля с вареньем, мороженое, фруктовый лёд, слаш, смузи, газировка, коктейль): 10 секунд. */
    public static final int SWEET_MAX_TICKS = 200;
    /** Потолок милкшейка: 15 секунд. */
    public static final int MILKSHAKE_MAX_TICKS = 300;
    /** Доля длительности при откусывании поставленного 3D-блюда (на каждый укус). */
    public static final float BITE_DURATION_FACTOR = 0.5F;

    /** Максимальная длительность эффектов блюда этой ступени в тиках. */
    public static int maxTicksFor(Technique tier) {
        return TIER_MAX_TICKS[Math.min(tier.ordinal(), TIER_MAX_TICKS.length - 1)];
    }

    /**
     * Вредные эффекты (голод от сырого мяса, тошнота от порчи, яд) — это штраф за ошибки готовки, а не награда, поэтому
     * они срабатывают всегда и без урезания: низкое мастерство не должно делать плохую еду безопаснее.
     */
    public static boolean isHarmful(MobEffectInstance effect) {
        return effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
    }

    /** Эффект с потолком длительности ступени; вредные остаются без изменений. */
    public static MobEffectInstance cappedFor(Technique tier, MobEffectInstance effect) {
        int max = maxTicksFor(tier);
        if (isHarmful(effect) || effect.isInfiniteDuration() || effect.getDuration() <= max) {
            return new MobEffectInstance(effect);
        }
        return new MobEffectInstance(effect.getEffect(), max, effect.getAmplifier(), effect.isAmbient(),
                effect.isVisible(), effect.showIcon());
    }

    /** Пространство имён эффектов самого мода (kaleidoscope_cuisine:refreshment, spicy_heat, cozy_hearth...). */
    private static final String MOD_NAMESPACE = "kaleidoscope_cuisine";

    /** Эффект мода kaleidoscope_cuisine: выдаётся только блюдам «Отличное» и «Шедевр». */
    public static boolean isModEffect(MobEffectInstance effect) {
        ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
        return id != null && MOD_NAMESPACE.equals(id.getNamespace());
    }

    /** Эффекты мода допускаются только у «Отличного» и «Шедевра»; блюдо без мастерства (по рецепту Kaleidoscope) их не ограничивает. */
    public static boolean allowsModEffects(@Nullable Technique tier) {
        return tier == null || tier.ordinal() >= Technique.EXCELLENT.ordinal();
    }

    /**
     * Убирает эффекты мода, если ступень блюда их не допускает. Все остальные эффекты (эффекты жидкостей, специй, ванильные
     * эффекты ingredient_modifiers и самой еды) остаются у любой ступени, в том числе у «Обычного» и «Хорошего»: ступень
     * ограничивает только их длительность (cappedFor).
     */
    public static List<MobEffectInstance> allowedFor(@Nullable Technique tier, List<MobEffectInstance> effects) {
        if (allowsModEffects(tier)) {
            return effects;
        }
        List<MobEffectInstance> result = new ArrayList<>();
        for (MobEffectInstance effect : effects) {
            if (!isModEffect(effect)) {
                result.add(effect);
            }
        }
        return result;
    }

    /**
     * Эффекты еды блюда для FoodProperties: все срабатывают всегда (вероятность 1), длительность ограничена ступенью
     * (Обычное 6 с, Хорошее и Отличное 10 с, Шедевр 14 с), а эффекты мода у «Обычного» и «Хорошего» блюда убираются.
     */
    public static List<FoodProperties.PossibleEffect> forTier(List<FoodProperties.PossibleEffect> effects, Technique tier) {
        return forTier(effects, tier, maxTicksFor(tier), false);
    }

    /**
     * То же с собственным потолком и допуском эффектов мода: варенье наследует эффекты своих ингредиентов при любой ступени и
     * ограничено потолком сладостей (10 секунд), даже у «Шедевра».
     */
    public static List<FoodProperties.PossibleEffect> forTier(List<FoodProperties.PossibleEffect> effects, Technique tier, int maxTicks,
                                                              boolean allowModEffects) {
        List<FoodProperties.PossibleEffect> result = new ArrayList<>();
        for (FoodProperties.PossibleEffect possible : effects) {
            MobEffectInstance effect = possible.effect();
            if (isModEffect(effect) && !allowModEffects && !allowsModEffects(tier)) {
                continue;
            }
            MobEffectInstance capped = capTicks(cappedFor(tier, effect), maxTicks);
            result.add(new FoodProperties.PossibleEffect(() -> new MobEffectInstance(capped), 1.0F));
        }
        return result;
    }

    /** Эффект с длительностью не больше maxTicks (бесконечные и более короткие остаются как есть). */
    public static MobEffectInstance capTicks(MobEffectInstance effect, int maxTicks) {
        if (effect.isInfiniteDuration() || effect.getDuration() <= maxTicks) {
            return new MobEffectInstance(effect);
        }
        return new MobEffectInstance(effect.getEffect(), maxTicks, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(),
                effect.showIcon());
    }

    /** Все эффекты со сроком не больше maxTicks. */
    public static List<MobEffectInstance> capTicks(List<MobEffectInstance> effects, int maxTicks) {
        List<MobEffectInstance> capped = new ArrayList<>();
        for (MobEffectInstance effect : effects) {
            capped.add(capTicks(effect, maxTicks));
        }
        return capped;
    }

    /**
     * Накладывает эффекты добавки блюда (жидкости, специи, соусы, «Тепло») на того, кто ест, всегда (без бросков кубика).
     * У блюд с мастерством потолок длительности зависит от ступени, а эффекты мода только от «Отличного». durationFactor меньше 1
     * (укус поставленного блюда, {@link #BITE_DURATION_FACTOR}) укорачивает невредные эффекты; tickCeiling больше потолка ступени поднимает его (0 = без исключения). У предметов без мастерства
     * (вафли, продукты «Бриза») эффекты применяются как раньше.
     */
    public static void applyFlavorEffects(LivingEntity entity, ItemStack dish, List<MobEffectInstance> effects, float durationFactor,
                                          int tickCeiling) {
        Technique tier = dish.get(ModComponents.TECHNIQUE.get());
        for (MobEffectInstance effect : effects) {
            MobEffectInstance applied = effect;
            if (tier != null) {
                if (isModEffect(effect) && !allowsModEffects(tier)) {
                    continue; // эффекты мода только от «Отличного»
                }
                applied = cappedFor(tier, effect);
                if (tickCeiling > maxTicksFor(tier) && !isHarmful(effect)) {
                    applied = capTicks(effect, tickCeiling); // смешанная жидкость в «Шедевре»: потолок до 15 секунд
                }
            }
            if (durationFactor < 1.0F && !isHarmful(applied) && !applied.isInfiniteDuration()) {
                applied = scale(applied, durationFactor);
            }
            entity.addEffect(new MobEffectInstance(applied));
        }
    }

    // ------------------------------------------------------------ награда за идеальное блюдо

    private static final ResourceLocation SATIATED_SHIELD = ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "satiated_shield");

    /**
     * Награда мастеру: блюдо ступени «Шедевр» с ровно полным бюджетом добавок ({@link AdditiveBudget#MAX_POINTS} очка, без
     * переполнения) получает эффект «Сытый щит» Kaleidoscope Cookery на длительность потолка «Шедевра». Если у блюда уже
     * максимум эффектов твёрдых ингредиентов (maxIngredientEffects), он заменяет последний невредный из них, иначе добавляется
     * к ним. Если эффекта нет в игре (другая версия Kaleidoscope), награда тихо пропускается.
     */
    public static void rewardMasterBudget(ItemStack dish) {
        LiquidFlavor flavor = dish.get(ModComponents.LIQUID_FLAVOR.get());
        if (dish.get(ModComponents.TECHNIQUE.get()) != Technique.MASTERPIECE || flavor == null
                || flavor.additivePoints() != AdditiveBudget.MAX_POINTS) {
            return;
        }
        FoodProperties food = dish.get(DataComponents.FOOD);
        Optional<Holder.Reference<MobEffect>> shield = BuiltInRegistries.MOB_EFFECT.getHolder(SATIATED_SHIELD);
        if (food == null || shield.isEmpty()) {
            return;
        }
        List<FoodProperties.PossibleEffect> effects = new ArrayList<>(food.effects());
        for (FoodProperties.PossibleEffect existing : effects) {
            if (existing.effect().getEffect().equals(shield.get())) {
                return; // уже есть
            }
        }
        MobEffectInstance reward = new MobEffectInstance(shield.get(), maxTicksFor(Technique.MASTERPIECE), 0);
        FoodProperties.PossibleEffect rewardEffect = new FoodProperties.PossibleEffect(() -> new MobEffectInstance(reward), 1.0F);
        int beneficial = 0;
        int lastBeneficial = -1;
        for (int i = 0; i < effects.size(); i++) {
            if (!isHarmful(effects.get(i).effect())) {
                beneficial++;
                lastBeneficial = i;
            }
        }
        if (beneficial >= CuisineConfig.MAX_INGREDIENT_EFFECTS.get() && lastBeneficial >= 0) {
            effects.set(lastBeneficial, rewardEffect); // слоты заняты: награда занимает один из них
        } else {
            effects.add(rewardEffect);
        }
        dish.set(DataComponents.FOOD, new FoodProperties(food.nutrition(), food.saturation(), food.canAlwaysEat(), food.eatSeconds(),
                food.usingConvertsTo(), effects));
    }

    // ------------------------------------------------------------ лимит эффектов твёрдых ингредиентов

    /**
     * Оставляет не больше max эффектов: после слияния одинаковых (merge) берутся первые по порядку добавления
     * ингредиентов. Это слоты ТВЁРДЫХ ингредиентов; жидкости, специи и соусы тратят отдельный бюджет добавок.
     */
    public static List<MobEffectInstance> limit(List<MobEffectInstance> effects, int max) {
        List<MobEffectInstance> merged = merge(effects);
        return merged.size() <= max ? merged : new ArrayList<>(merged.subList(0, max));
    }

    private FoodEffects() {}

    /**
     * Эффекты вполовину: длительность делится пополам (не меньше секунды), уровень уменьшается вдвое (уровень I остаётся
     * первым, у II и выше он падает). Так напитки «Бриза» в воке передают блюду 50% силы.
     */
    public static List<MobEffectInstance> halve(List<MobEffectInstance> effects) {
        List<MobEffectInstance> halved = new ArrayList<>();
        for (MobEffectInstance effect : effects) {
            int level = effect.getAmplifier() + 1;
            halved.add(new MobEffectInstance(effect.getEffect(), Math.max(20, effect.getDuration() / 2),
                    Math.max(1, level / 2) - 1, effect.isAmbient(), effect.isVisible(), effect.showIcon()));
        }
        return halved;
    }
}
