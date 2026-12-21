package com.example.kaleidoscopecuisine.juice;

import com.example.kaleidoscopecuisine.cook.FoodEffects;
import com.example.kaleidoscopecuisine.data.BreezeInfo;
import com.example.kaleidoscopecuisine.data.BreezeInfo.Kind;
import com.example.kaleidoscopecuisine.effect.ModEffects;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.modifier.IngredientModifiers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Рецепты разливного автомата «Бриз»: до трёх ингредиентов + тара (стеклянная бутылка, палочка или вафельный рожок).
 * Порядок ингредиентов не важен. Все продукты получают BreezeInfo (вид, источники вкуса), питательность и эффекты
 * считаются из продуктов-источников тем же конвейером (FoodEffects, ingredient_modifiers), что у соков.
 * <pre>
 * миска:   сок + лёд/снежок + сахар = слаш (слаш только в миске: бутылка и любая другая тара не годятся)
 * бутылка: фрукты + молоко = смузи; сок + редстоун = газировка (Скорость I и Спешка I); сок + яйцо/мёд/снежок = коктейль;
 *          мороженое + молоко = милкшейк
 * палочка: сок + мёд + лёд = фруктовый лёд (вкус и цвет берутся у сока)
 * рожок:   молоко + лёд/снежок + сахар = мороженое; в слот начинки можно добавить фрукт, ягоду, какао и т. п.
 *          (цвет шарика, название и эффекты берутся у начинки). Рожок с мороженым можно положить в слот тары снова и
 *          добавить ещё шарик (до 3); питательность и эффекты шариков суммируются
 * </pre>
 */
public final class BreezeRecipes {
    /** Длительность базового эффекта мороженого и милкшейка: 15 секунд (как у эффектов продуктов в ingredient_modifiers). */
    private static final int BASE_EFFECT_TICKS = 300;
    /** Длительность эффектов ингредиентов в коктейле: 5 секунд. */
    private static final int COCKTAIL_INGREDIENT_TICKS = 100;
    /** Больше эффектов мороженое не набирает, сколько бы шариков и начинок ни было. */
    private static final int MAX_ICE_CREAM_EFFECTS = 3;

    public static final int INPUT_SLOTS = 3;
    public static final int CONTAINER_SLOT = 3;
    /** Слот начинки сбоку: открывается, когда в слоте тары лежит вафельный рожок. Номер идёт после выходного слота меню. */
    public static final int TOPPING_SLOT = 5;
    private static final int ICE_CREAM_COLOR = 0xF3E5B5;
    private static final int FIZZ_SECONDS = 30;

    /** Найденный рецепт: результат и слоты, из которых тратится по одному предмету. */
    public record Match(ItemStack output, List<Integer> consumed) {
        /** Состав результата: по нему отличают один рецепт от другого (стеки с лямбдами эффектов между собой не равны). */
        public BreezeInfo info() {
            return this.output.get(ModComponents.BREEZE_INFO.get());
        }
    }

    /** Вафельный рожок или рожок с мороженым (меньше 3 шариков) в слоте тары открывает слот начинки. */
    public static boolean allowsTopping(ItemStack container) {
        return container.is(ModItems.WAFFLE_CONE.get()) || isUnfinishedIceCream(container);
    }

    /**
     * Годится ли предмет в слот начинки (#kaleidoscope_cuisine:ice_cream_toppings): все фрукты и ягоды, сладости, шоколад,
     * торты и напитки.
     */
    public static boolean isTopping(ItemStack stack) {
        return stack.is(ModTags.TOPPINGS);
    }

    /** Годится ли предмет в тару «Бриза»: бутылка, палочка, вафельный рожок или рожок с мороженым, где меньше 3 шариков. */
    public static boolean isContainer(ItemStack stack) {
        return stack.is(Items.GLASS_BOTTLE) || stack.is(Items.BOWL) || stack.is(Items.STICK) || stack.is(ModItems.WAFFLE_CONE.get())
                || isUnfinishedIceCream(stack);
    }

    /** Мороженое, на которое можно положить ещё шарик (меньше 3). */
    private static boolean isUnfinishedIceCream(ItemStack stack) {
        BreezeInfo info = stack.get(ModComponents.BREEZE_INFO.get());
        return stack.is(ModItems.ICE_CREAM.get()) && info != null && info.kind() == Kind.ICE_CREAM
                && info.scoopCount() < BreezeInfo.MAX_SCOOPS;
    }

    @Nullable
    public static Match find(Container inventory) {
        ItemStack container = inventory.getItem(CONTAINER_SLOT);
        if (container.isEmpty()) {
            return null;
        }
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < INPUT_SLOTS; i++) {
            if (!inventory.getItem(i).isEmpty()) {
                slots.add(i);
            }
        }
        if (slots.size() < 2) {
            return null;
        }
        List<ItemStack> in = new ArrayList<>();
        for (int slot : slots) {
            in.add(inventory.getItem(slot));
        }
        ItemStack out = null;
        if (container.is(Items.GLASS_BOTTLE)) {
            out = bottle(in);
        } else if (container.is(Items.BOWL)) {
            out = bowlSlush(in);
        } else if (container.is(Items.STICK)) {
            out = popsicle(in);
        } else if (allowsTopping(container)) {
            out = iceCream(in, inventory.getItem(TOPPING_SLOT), container);
        }
        if (out == null) {
            return null;
        }
        List<Integer> consumed = new ArrayList<>(slots);
        consumed.add(CONTAINER_SLOT);
        if (allowsTopping(container) && !inventory.getItem(TOPPING_SLOT).isEmpty()) {
            consumed.add(TOPPING_SLOT);
        }
        return new Match(out, consumed);
    }

    // ---------------------------------------------------------------- классы ингредиентов

    private static boolean isFlavoring(ItemStack s) {
        return s.is(ModTags.FLAVORINGS);
    }

    private static boolean isMilk(ItemStack s) {
        return s.is(ModTags.MILK);
    }

    private static boolean isFrozen(ItemStack s) {
        return s.is(ModTags.FROZEN);
    }

    private static boolean isSugar(ItemStack s) {
        return s.is(ModTags.SUGARS);
    }

    /** Сок: бутылка сока из соковыжималки (из фрукта, ягоды или овоща); жир из мяса сюда не относится, это другой предмет. */
    private static boolean isFruitJuice(ItemStack s) {
        return s.is(ModItems.JUICE_BOTTLE.get()) && s.has(ModComponents.JUICE_INFO.get());
    }

    private static boolean isIceCream(ItemStack s) {
        BreezeInfo info = s.get(ModComponents.BREEZE_INFO.get());
        return s.is(ModItems.ICE_CREAM.get()) && info != null && info.kind() == Kind.ICE_CREAM;
    }

    private static int count(List<ItemStack> in, java.util.function.Predicate<ItemStack> test) {
        int n = 0;
        for (ItemStack s : in) {
            if (test.test(s)) {
                n++;
            }
        }
        return n;
    }

    private static ItemStack first(List<ItemStack> in, java.util.function.Predicate<ItemStack> test) {
        for (ItemStack s : in) {
            if (test.test(s)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- рецепты по таре

    @Nullable
    private static ItemStack bottle(List<ItemStack> in) {
        int n = in.size();
        int milk = count(in, BreezeRecipes::isMilk);
        int fruit = count(in, BreezeRecipes::isFlavoring);
        int juice = count(in, BreezeRecipes::isFruitJuice);
        if (n == 2 && milk == 1 && count(in, BreezeRecipes::isIceCream) == 1) {
            return milkshake(first(in, BreezeRecipes::isIceCream));
        }
        if (milk == 1 && fruit == n - 1 && fruit >= 1) {
            return smoothie(in.stream().filter(BreezeRecipes::isFlavoring).toList());
        }
        if (n == 3 && juice == 1 && count(in, s -> s.is(Items.REDSTONE)) == 1 && count(in, BreezeRecipes::isSugar) == 1) {
            return soda(first(in, BreezeRecipes::isFruitJuice)); // газировка: сок + редстоун + сахар
        }
        if (n == 2 && juice == 1) {
            ItemStack j = first(in, BreezeRecipes::isFruitJuice);
            if (count(in, s -> s.is(ModTags.EGGS) || s.is(Items.HONEY_BOTTLE) || s.is(Items.SNOWBALL)) == 1) {
                return cocktail(j, first(in, s -> !isFruitJuice(s)));
            }
        }
        return null;
    }

    /** Слаш: сок + лёд или снежок + сахар строго в миске (minecraft:bowl). */
    @Nullable
    private static ItemStack bowlSlush(List<ItemStack> in) {
        if (in.size() == 3 && count(in, BreezeRecipes::isFruitJuice) == 1 && count(in, BreezeRecipes::isFrozen) == 1
                && count(in, BreezeRecipes::isSugar) == 1) {
            return slush(first(in, BreezeRecipes::isFruitJuice), Kind.SLUSH, Items.BOWL);
        }
        return null;
    }

    /** Фруктовый лёд на палочке: сок + мёд + лёд; вкус, цвет и эффекты наследуются от сока. */
    @Nullable
    private static ItemStack popsicle(List<ItemStack> in) {
        if (in.size() == 3 && count(in, BreezeRecipes::isFruitJuice) == 1 && count(in, BreezeRecipes::isFrozen) == 1
                && count(in, s -> s.is(Items.HONEY_BOTTLE)) == 1) {
            return slush(first(in, BreezeRecipes::isFruitJuice), Kind.POPSICLE, null);
        }
        return null;
    }

       /**
     * Молоко + лёд или снежок + сахар на вафельном рожке или на рожке с мороженым (новый шарик ложится сверху, до 3 шариков).
     * Фрукт или ягода в слоте начинки красят шарик и передают имя и эффекты; питательность и эффекты шариков суммируются.
     */
    @Nullable
    private static ItemStack iceCream(List<ItemStack> in, ItemStack topping, ItemStack container) {
        if (in.size() != 3 || count(in, BreezeRecipes::isMilk) != 1 || count(in, BreezeRecipes::isFrozen) != 1
                || count(in, BreezeRecipes::isSugar) != 1 || (!topping.isEmpty() && !isTopping(topping))) {
            return null;
        }
        BreezeInfo previous = container.is(ModItems.ICE_CREAM.get()) ? container.get(ModComponents.BREEZE_INFO.get()) : null;
        FoodProperties previousFood = container.is(ModItems.ICE_CREAM.get()) ? container.get(DataComponents.FOOD) : null;

        List<ResourceLocation> sources = new ArrayList<>();
        List<Integer> scoops = new ArrayList<>();
        List<MobEffectInstance> effects = new ArrayList<>();
        int nutrition = 0;
        if (previous != null) {
            sources.addAll(previous.sources());
            scoops.addAll(previous.scoops().isEmpty() ? List.of(previous.color()) : previous.scoops());
        }
        if (previousFood != null) {
            nutrition += previousFood.nutrition();
            previousFood.effects().forEach(effect -> effects.add(new MobEffectInstance(effect.effect())));
        }
        if (topping.isEmpty()) {
            scoops.add(ICE_CREAM_COLOR);
            nutrition += 5;
        } else {
            ResourceLocation source = sourceOf(topping);
            sources.add(source);
            scoops.add(0);
            nutrition += 5 + Math.round(nutritionOf(topping) * 0.5F);
            effects.addAll(effectsOf(List.of(source)));
        }
        effects.add(0, new MobEffectInstance(ModEffects.REFRESHMENT, BASE_EFFECT_TICKS)); // базовый эффект мороженого: «Свежак» (первым, чтобы не вытесниться лимитом)
        List<MobEffectInstance> limitedEffects = new ArrayList<>(FoodEffects.limit(effects, MAX_ICE_CREAM_EFFECTS)); // у мороженого не больше 3 эффектов
        int count = scoops.size();
        ItemStack stack = treat(Kind.ICE_CREAM, sources, 0, nutrition, 0.5F, 1.6F + 0.4F * (count - 1), limitedEffects, null);
        stack.set(ModComponents.BREEZE_INFO.get(), new BreezeInfo(Kind.ICE_CREAM, List.copyOf(sources), 0, List.copyOf(scoops)));
        if (count > 1) {
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(count)); // модель с 2 или 3 шариками
        }
        return stack;
    }
    // ---------------------------------------------------------------- результаты

    private static ItemStack smoothie(List<ItemStack> fruits) {
        List<ResourceLocation> sources = new ArrayList<>();
        float nutrition = 0.0F;
        for (ItemStack fruit : fruits) {
            sources.add(sourceOf(fruit));
            nutrition += nutritionOf(fruit) * 0.8F;
        }
        List<MobEffectInstance> effects = new ArrayList<>(effectsOf(sources));
        effects.removeIf(effect -> effect.getEffect().value() == ModEffects.COZY_HEARTH.get()); // «Уют» смузи не даёт (его эффект у милкшейка)
        // единственный базовый эффект смузи: «Щит сытости» Kaleidoscope Cookery (если его нет в этой версии, смузи остаётся без него)
        BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "satiated_shield"))
                .ifPresent(shield -> effects.add(0, new MobEffectInstance(shield, FoodEffects.SWEET_MAX_TICKS, 0)));
        return treat(Kind.SMOOTHIE, sources, 0, Math.min(9, 3 + Math.round(nutrition)), 0.6F, 1.6F, effects, Items.GLASS_BOTTLE);
    }

    private static ItemStack soda(ItemStack juice) {
        List<ResourceLocation> sources = List.of(juice.get(ModComponents.JUICE_INFO.get()).source());
        List<MobEffectInstance> effects = new ArrayList<>(effectsOf(sources));
        effects.add(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, FIZZ_SECONDS * 20, 0));
        effects.add(new MobEffectInstance(MobEffects.DIG_SPEED, FIZZ_SECONDS * 20, 0));
        return treat(Kind.SODA, sources, 0, 2, 0.3F, 1.2F, effects, Items.GLASS_BOTTLE);
    }

    private static ItemStack cocktail(ItemStack juice, ItemStack extra) {
        List<ResourceLocation> sources = List.of(juice.get(ModComponents.JUICE_INFO.get()).source());
        // эффекты ингредиентов коктейля переходят в него на 5 секунд, собственное Поглощение коктейля идёт под потолок напитков
        List<MobEffectInstance> effects = new ArrayList<>(FoodEffects.capTicks(effectsOf(sources), COCKTAIL_INGREDIENT_TICKS));
        effects.add(new MobEffectInstance(MobEffects.ABSORPTION, 30 * 20, 0));
        return treat(Kind.COCKTAIL, sources, 0, extra.is(Items.HONEY_BOTTLE) ? 4 : 3, 0.5F, 1.6F, effects, Items.GLASS_BOTTLE);
    }

    /** Слаш (только в миске, она возвращается после употребления) и фруктовый лёд (на палочке). */
    private static ItemStack slush(ItemStack juice, Kind kind, @Nullable Item remainder) {
        List<ResourceLocation> sources = List.of(juice.get(ModComponents.JUICE_INFO.get()).source());
        List<MobEffectInstance> effects = new ArrayList<>(effectsOf(sources));
        effects.add(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 20, 0));
        return treat(kind, sources, 0, 3, 0.4F, kind == Kind.POPSICLE ? 1.2F : 1.6F, effects, remainder);
    }

    /** Милкшейк: мороженое с молоком; быстрый напиток, питательность и эффекты мороженого сохраняются. */
    private static ItemStack milkshake(ItemStack iceCream) {
        BreezeInfo info = iceCream.get(ModComponents.BREEZE_INFO.get());
        FoodProperties food = iceCream.get(DataComponents.FOOD);
        List<MobEffectInstance> effects = new ArrayList<>();
        // «Свежак» базовый эффект мороженого: у милкшейка он заменяется «Уютом», если его не дала начинка
        boolean toppingRefreshment = effectsOf(info.sources()).stream().anyMatch(e -> e.getEffect().value() == ModEffects.REFRESHMENT.get());
        if (food != null) {
            for (FoodProperties.PossibleEffect effect : food.effects()) {
                MobEffectInstance carried = effect.effect();
                if (carried.getEffect().value() != ModEffects.REFRESHMENT.get() || toppingRefreshment) {
                    effects.add(new MobEffectInstance(carried));
                }
            }
        }
        effects.add(new MobEffectInstance(ModEffects.COZY_HEARTH, BASE_EFFECT_TICKS)); // базовый эффект милкшейка: «Уют»
        int nutrition = Math.min(12, (food == null ? 5 : food.nutrition()) + 2);
        float saturation = food == null ? 0.5F : food.saturation();
        int color = info.sources().isEmpty() ? ICE_CREAM_COLOR : 0;
        return treat(Kind.MILKSHAKE, info.sources(), color, nutrition, saturation, 0.8F, effects, Items.GLASS_BOTTLE);
    }

    /** Собирает предмет-результат: BreezeInfo, еда с эффектами; remainder: тара, которая возвращается после употребления. */
    private static ItemStack treat(Kind kind, List<ResourceLocation> sources, int color, int nutrition, float saturationModifier,
                                   float eatSeconds, List<MobEffectInstance> effects, @Nullable Item remainder) {
        Item item = switch (kind) {
            case POPSICLE -> ModItems.POPSICLE.get();
            case ICE_CREAM -> ModItems.ICE_CREAM.get();
            case SODA -> ModItems.SODA.get();
            case SMOOTHIE -> ModItems.SMOOTHIE.get();
            case COCKTAIL -> ModItems.COCKTAIL.get();
            case SLUSH -> ModItems.SLUSH.get();
            case MILKSHAKE -> ModItems.MILKSHAKE.get();
        };
        ItemStack stack = new ItemStack(item);
        stack.set(ModComponents.BREEZE_INFO.get(), new BreezeInfo(kind, List.copyOf(sources), color));
        int capTicks = kind == Kind.MILKSHAKE ? FoodEffects.MILKSHAKE_MAX_TICKS : FoodEffects.SWEET_MAX_TICKS; // потолки сладостей и напитков
        List<FoodProperties.PossibleEffect> possible = FoodEffects.capTicks(FoodEffects.merge(effects), capTicks).stream()
                .map(e -> new FoodProperties.PossibleEffect(() -> new MobEffectInstance(e), 1.0F))
                .toList();
        stack.set(DataComponents.FOOD, new FoodProperties(nutrition, saturationModifier * nutrition * 2.0F, true, eatSeconds,
                remainder != null ? Optional.of(new ItemStack(remainder)) : Optional.empty(), possible));
        return stack;
    }

    // ---------------------------------------------------------------- продукты-источники

    private static ResourceLocation sourceOf(ItemStack stack) {
        return JuiceHelper.sourceId(stack);
    }

    private static int nutritionOf(ItemStack stack) {
        FoodProperties food = BuiltInRegistries.ITEM.get(sourceOf(stack)).getDefaultInstance().get(DataComponents.FOOD);
        return food == null ? 1 : food.nutrition();
    }

    /** Эффекты продуктов-источников (как приготовленных: сырые риски не переходят) плюс эффекты ingredient_modifiers. */
    private static List<MobEffectInstance> effectsOf(List<ResourceLocation> sources) {
        List<MobEffectInstance> effects = new ArrayList<>();
        for (ResourceLocation id : sources) {
            Item item = BuiltInRegistries.ITEM.get(id);
            effects.addAll(FoodEffects.fromFood(item.getDefaultInstance().get(DataComponents.FOOD), 1.0F, true));
            for (MobEffectInstance effect : IngredientModifiers.server(item).effects()) {
                effects.add(new MobEffectInstance(effect));
            }
        }
        return effects;
    }

    private BreezeRecipes() {}
}
