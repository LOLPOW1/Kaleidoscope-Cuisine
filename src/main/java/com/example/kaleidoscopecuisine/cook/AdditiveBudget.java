package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Скрытый бюджет добавок блюда: жидкости, специи и соусы в порядке добавления тратят очки, а их эффекты отдаются, пока
 * накопленная сумма не больше {@link #MAX_POINTS}. Каждая добавка даёт не больше одного эффекта (первого из своих).
 * Добавка, после которой сумма перешла предел, и все последующие эффекта не дают: вместо него блюдо получает
 * {@link #OVERFLOW_SATURATION} насыщения за каждую такую добавку. Сами очки никогда не показываются игроку.
 * <ul>
 * <li>жидкость с эффектом: {@link #LIQUID_WITH_EFFECT}, жидкость без эффекта: {@link #LIQUID_PLAIN}; обычная вода, масло и
 * вытопленный жир очков не тратят (это основа готовки, а не добавка), их эффекты, если есть, применяются без ограничений;</li>
 * <li>специя: {@link #SPICE}; соус (овощной, шефский): {@link #SAUCE}.</li>
 * </ul>
 * Очки хранятся в {@link LiquidFlavor#additivePoints()}, поэтому специи и соусы, нанесённые на готовое блюдо, продолжают
 * счёт, начатый жидкостями в воке.
 */
public final class AdditiveBudget {
    public static final int MAX_POINTS = 4;
    public static final int LIQUID_WITH_EFFECT = 2;
    public static final int LIQUID_PLAIN = 1;
    public static final int SPICE = 1;
    public static final int SAUCE = 3;
    public static final float OVERFLOW_SATURATION = 0.5F;

    /** Итог учёта жидкостей вока: питательность, насыщение, допущенные эффекты, насыщение за переполнение и очки. */
    public record LiquidTotals(int nutrition, float saturation, List<MobEffectInstance> effects, float extraSaturation, int points,
                               boolean hasMixed) {}

    /** Первый эффект добавки (один слот на добавку) или пустой список. */
    public static List<MobEffectInstance> primary(List<MobEffectInstance> effects) {
        return effects.isEmpty() ? List.of() : List.of(new MobEffectInstance(effects.get(0)));
    }

    /**
     * Первый эффект добавки, который ступень блюда допускает: у «Обычного» и «Хорошего» блюда эффекты мода пропускаются, и добавка
     * (сок, соус, специя) отдаёт первый обычный эффект, а не теряет единственный слот на эффект мода, который всё равно не сработал бы.
     */
    public static List<MobEffectInstance> primary(List<MobEffectInstance> effects, @Nullable Technique tier) {
        return primary(FoodEffects.allowedFor(tier, effects));
    }

    /** Жидкости вока по порядку налива; питательность и насыщение идут всегда, эффект только в пределах бюджета. */
    public static LiquidTotals ofLiquids(List<LiquidEntry> liquids) {
        return ofLiquids(liquids, null);
    }

    /** То же с учётом ступени блюда: эффекты мода допускаются только у «Отличного» и «Шедевра», остальные жидкостные эффекты у любой. */
    public static LiquidTotals ofLiquids(List<LiquidEntry> liquids, @Nullable Technique tier) {
        int nutrition = 0;
        float saturation = 0.0F;
        float extra = 0.0F;
        int points = 0;
        boolean hasMixed = false;
        List<MobEffectInstance> effects = new ArrayList<>();
        for (LiquidEntry entry : liquids) {
            Liquid liquid = Liquid.fromEntry(entry);
            if (liquid == null) {
                continue;
            }
            nutrition += liquid.data().nutrition();
            saturation += liquid.data().saturation();
            List<MobEffectInstance> own = liquid.data().effects();
            if (isBase(entry)) {
                effects.addAll(primary(own, tier));
                continue;
            }
            points += own.isEmpty() ? LIQUID_PLAIN : LIQUID_WITH_EFFECT;
            boolean mixed = liquid.data().sources().size() >= 2; // смешанная жидкость из таза: оба выбранных эффекта
            hasMixed |= mixed;
            if (points <= MAX_POINTS) {
                effects.addAll(mixed ? FoodEffects.allowedFor(tier, own) : primary(own, tier));
            } else {
                extra += OVERFLOW_SATURATION;
            }
        }
        return new LiquidTotals(nutrition, saturation, effects, extra, points, hasMixed);
    }

    /** Основа готовки, не добавка: вода, кулинарное масло и вытопленный жир. */
    private static boolean isBase(LiquidEntry entry) {
        return entry.kind() == LiquidKind.FAT || isPlain(entry);
    }

    /** Обычная жидкость без кулинарной ценности: простая вода или масло (жир, соки, напитки и бульоны сюда не входят). */
    public static boolean isPlain(LiquidEntry entry) {
        if (entry.kind() == LiquidKind.WATER) {
            return true;
        }
        return entry.kind() == LiquidKind.ITEM
                && BuiltInRegistries.ITEM.get(entry.key()).getDefaultInstance().is(TagMod.OIL);
    }

    /**
     * Добавляет к готовому блюду специю или соус: тратит cost очков, при переполнении вместо эффекта даёт насыщение.
     * nutrition, saturation и extraSaturation добавки идут в блюдо в любом случае.
     */
    public static void add(ItemStack dish, int cost, List<MobEffectInstance> additiveEffects, int nutrition, float saturation,
                           float extraSaturation) {
        LiquidFlavor old = dish.get(ModComponents.LIQUID_FLAVOR.get());
        List<MobEffectInstance> effects = new ArrayList<>();
        if (old != null) {
            old.effects().forEach(e -> effects.add(new MobEffectInstance(e)));
        }
        int points = (old == null ? 0 : old.additivePoints()) + cost;
        float extra = (old == null ? 0.0F : old.extraSaturation()) + extraSaturation;
        if (points <= MAX_POINTS) {
            effects.addAll(primary(additiveEffects, dish.get(ModComponents.TECHNIQUE.get())));
        } else {
            extra += OVERFLOW_SATURATION;
        }
        dish.set(ModComponents.LIQUID_FLAVOR.get(), new LiquidFlavor(FoodEffects.merge(effects),
                (old == null ? 0 : old.nutrition()) + nutrition,
                (old == null ? 0.0F : old.saturation()) + saturation,
                old == null ? -1 : old.nutritionCap(), extra, points, old == null ? 0 : old.maxTicksOverride()));
        DishCaps.enforce(dish); // питательность и насыщение вместе с добавкой не выше потолка ступени
    }

    private AdditiveBudget() {}
}
