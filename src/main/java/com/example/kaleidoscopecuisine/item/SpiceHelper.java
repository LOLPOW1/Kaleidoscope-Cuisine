package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.cook.AdditiveBudget;
import com.example.kaleidoscopecuisine.cook.FoodEffects;
import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.data.SpiceType;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Приправление готовых блюд специями: верхняя специя Спецмола тратится по одной штуке, её эффект, питательность и
 * насыщение уходят в добавку блюда (LiquidFlavor, применяется при употреблении), в подсказке появляется «Приправлено».
 * На одном блюде может быть не больше {@link #MAX_SPICES} специй, и каждая должна быть другого вида (SpiceType).
 * Эффект специи тратит {@link AdditiveBudget#SPICE} очко скрытого бюджета добавок.
 * Общий для инвентаря (двойной ПКМ) и поставленных блюд.
 */
public final class SpiceHelper {
    public static final int MAX_SPICES = 2;

    /** Специей считается предмет с тегом #kaleidoscope_cuisine:spices. */
    public static boolean isSpice(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModTags.SPICES);
    }

    /** Специи, которыми блюдо уже приправлено (пустой список, если нет). */
    public static List<ResourceLocation> spicesOf(ItemStack dish) {
        List<ResourceLocation> spices = dish.get(ModComponents.SPICED.get());
        return spices == null ? List.of() : spices;
    }

    /** Блюдо, которое ещё можно приправить: готовое (как для соуса) и с числом специй меньше предела. */
    public static boolean canSpice(ItemStack dish) {
        return SauceBottleItem.canSauce(dish) && spicesOf(dish).size() < MAX_SPICES;
    }

    /** Вид специи по id предмета или null, если это не специя (ванильный сахар minecraft:sugar это специя SUGAR). */
    @Nullable
    public static SpiceType typeOf(ResourceLocation id) {
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return item instanceof SpiceItem spice ? spice.getType() : item == Items.SUGAR ? SpiceType.SUGAR : null;
    }

    /** Вид специи по предмету (свои специи мода и ванильный сахар) или null. */
    @Nullable
    public static SpiceType typeOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        return stack.getItem() instanceof SpiceItem spice ? spice.getType() : stack.is(Items.SUGAR) ? SpiceType.SUGAR : null;
    }

    /**
     * Почему верхнюю специю нельзя добавить в блюдо: ключ сообщения или null, если можно. Не блюдо, уже две специи,
     * та же специя повторно (один и тот же вид SpiceType дважды не добавляется).
     */
    @Nullable
    public static String problem(ItemStack dish, ItemStack topSpice) {
        if (!SauceBottleItem.canSauce(dish)) {
            return "message.kaleidoscope_cuisine.spice.not_dish";
        }
        List<ResourceLocation> spices = spicesOf(dish);
        if (spices.size() >= MAX_SPICES) {
            return "message.kaleidoscope_cuisine.spice.limit";
        }
        SpiceType topType = typeOf(topSpice);
        if (topType != null) {
            for (ResourceLocation id : spices) {
                if (typeOf(id) == topType) {
                    return "message.kaleidoscope_cuisine.spice.duplicate";
                }
            }
        }
        return null;
    }

    /** Верхняя (первая) специя Спецмола или пустой стек. */
    public static ItemStack topSpice(ItemStack mill) {
        for (ItemStack stack : SpicemillItem.contentsOf(mill).items()) {
            if (isSpice(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Приправляет блюдо верхней специей и убирает одну штуку из Спецмола. false = нечем приправить (Спецмол пуст, в
     * нём не специи) или блюдо не принимает эту специю (см. {@link #problem}).
     */
    public static boolean sprinkle(ItemStack mill, ItemStack dish) {
        ItemStack top = topSpice(mill);
        SpiceType type = typeOf(top);
        if (top.isEmpty() || type == null || problem(dish, top) != null) {
            return false;
        }
        apply(dish, type, BuiltInRegistries.ITEM.getKey(top.getItem()));
        consumeTop(mill, top);
        return true;
    }

    /** Убирает одну штуку указанной верхней специи из Спецмола. */
    public static void consumeTop(ItemStack mill, ItemStack top) {
        List<ItemStack> items = JarContents.copyOf(SpicemillItem.contentsOf(mill));
        for (int i = 0; i < items.size(); i++) {
            if (ItemStack.isSameItem(items.get(i), top)) {
                items.get(i).shrink(1);
                if (items.get(i).isEmpty()) {
                    items.remove(i);
                }
                break;
            }
        }
        mill.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.copyOf(items)));
    }

    /** Добавляет вклад специи к добавке вкуса блюда (с учётом бюджета добавок) и помечает блюдо. */
    public static void apply(ItemStack dish, SpiceType type, ResourceLocation spiceId) {
        AdditiveBudget.add(dish, AdditiveBudget.SPICE, type.effects(), type.nutritionPoints(), 0.0F, type.saturation());
        List<ResourceLocation> spices = new ArrayList<>(spicesOf(dish));
        spices.add(spiceId);
        dish.set(ModComponents.SPICED.get(), List.copyOf(spices));
        if (type == SpiceType.CINNAMON) {
            doubleEffectDurations(dish); // молотая корица удваивает длительность ВСЕХ эффектов блюда
        }
    }

    /**
     * Удваивает длительность всех эффектов блюда: и добавки вкуса (специи, соусы, «Тепло», жидкости), и эффектов самой еды
     * (FOOD). Своё действие корицы (Поглощение) удваивается тоже, ведь на момент вызова оно уже в добавке. У «Обычного»
     * мастерства длительность после удвоения снова ограничивается 2 секундами.
     */
    private static void doubleEffectDurations(ItemStack dish) {
        Technique tier = dish.get(ModComponents.TECHNIQUE.get());
        LiquidFlavor flavor = dish.get(ModComponents.LIQUID_FLAVOR.get());
        if (flavor != null) {
            dish.set(ModComponents.LIQUID_FLAVOR.get(), flavor.withEffects(capAll(tier, FoodEffects.doubleDurations(flavor.effects()))));
        }
        FoodProperties food = dish.get(DataComponents.FOOD);
        if (food != null && !food.effects().isEmpty()) {
            List<FoodProperties.PossibleEffect> doubled = new ArrayList<>();
            for (FoodProperties.PossibleEffect effect : food.effects()) {
                MobEffectInstance twice = FoodEffects.doubleDurations(List.of(effect.effect())).get(0);
                MobEffectInstance capped = tier == null ? twice : FoodEffects.cappedFor(tier, twice);
                doubled.add(new FoodProperties.PossibleEffect(() -> new MobEffectInstance(capped), effect.probability()));
            }
            dish.set(DataComponents.FOOD, new FoodProperties(food.nutrition(), food.saturation(), food.canAlwaysEat(),
                    food.eatSeconds(), food.usingConvertsTo(), doubled));
        }
    }

    private static List<MobEffectInstance> capAll(@Nullable Technique tier, List<MobEffectInstance> effects) {
        if (tier == null) {
            return effects;
        }
        List<MobEffectInstance> capped = new ArrayList<>();
        for (MobEffectInstance effect : effects) {
            capped.add(FoodEffects.cappedFor(tier, effect));
        }
        return capped;
    }

    private SpiceHelper() {}
}
