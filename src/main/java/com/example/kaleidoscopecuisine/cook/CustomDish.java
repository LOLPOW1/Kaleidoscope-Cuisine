package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.CookStatus;
import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.data.IngredientCategory;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.modifier.IngredientModifiers;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.Quality;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.QualityUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Блюдо для комбинаций, на которые у Kaleidoscope нет рецепта. inputs — уже «развёрнутые» продукты (с cut_type).
 * Уровень 1: питательность и эффекты читаются из FoodProperties ингредиентов (золотое яблоко — регенерация,
 * гнилая плоть — голод и т.д.). Уровень 2: ingredient_modifiers (редкие ингредиенты).
 * Текстура блюда выбирается по преобладающей категории ингредиентов (DishCategory).
 */
public final class CustomDish {
    /** Запоминает признаки приготовления в DishInfo блюда (для описания вкуса в подсказке). */
    public static ItemStack withTraits(ItemStack dish, int traits) {
        DishInfo info = dish.get(ModComponents.DISH_INFO.get());
        if (info != null) {
            dish.set(ModComponents.DISH_INFO.get(), info.withTraits(traits | (info.traits() & (DishTraits.UNDERDONE | DishTraits.UNDERCOOKED))));
        }
        return dish;
    }

    /**
     * Свой способ приготовления: method задаёт название и особенности (фритюр: питательность ниже, насыщение заметно выше;
     * варенье: сахар даёт питательность и насыщение). fatLayers — слои жира в воке: 1-3 слоя заменяют масло и повышают
     * питательность блюда (+6% за слой).
     */
    public static ItemStack build(List<ItemStack> inputs, float progress, boolean oil,
                                  float technique, Technique tier, boolean charred, int nutritionCap,
                                  CookMethod method, int fatLayers) {
        return build(inputs, progress, oil, technique, tier, charred, nutritionCap, method, fatLayers, SlotCooking.Penalty.NONE);
    }

    /** То же, но со штрафом за порчу (сгоревшие ингредиенты, см. {@link SlotCooking#penalty}): минус голод, потолок и яд. */
    public static ItemStack build(List<ItemStack> inputs, float progress, boolean oil,
                                  float technique, Technique tier, boolean charred, int nutritionCap,
                                  CookMethod method, int fatLayers, SlotCooking.Penalty penalty) {
        float nutrition = 0.0F;
        float saturation = 0.0F;
        Technique dishTier = charred ? Technique.POOR : tier;
        // единый порог: приготовленный продукт не считается сырым ни для питательности, ни для эффектов
        boolean properlyCooked = progress >= CookingModel.COOKED_FROM;
        boolean undercookedMeat = false;
        // эффекты твёрдых ингредиентов (лимит maxIngredientEffects) отдельно от штрафов и бонуса мастерства
        List<MobEffectInstance> ingredientEffects = new ArrayList<>();
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        Set<ResourceLocation> baseIds = new LinkedHashSet<>(); // сахар и мёд варенья: в названии идут после плодов
        Set<ResourceLocation> hiddenIds = new LinkedHashSet<>(); // скрытые шуточные ингредиенты
        boolean stuffyEnabled = CuisineConfig.ENABLE_STUFFY_AND_FUNS.get();
        int hash = 0;

        for (ItemStack stack : inputs) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
            boolean jamBase = method == CookMethod.JAM && (stack.is(ModTags.JAM_SUGAR) || stack.is(ModTags.JAM_HONEY));
            if (stuffyEnabled && stack.is(ModTags.STUFFY)) {
                hiddenIds.add(id); // шуточные ингредиенты Stuffy'n'Funs не попадают в видимый состав, подсказку и название блюда
            } else {
                (jamBase ? baseIds : ids).add(id);
                hash += id.hashCode() * 31;
            }
            IngredientCategory category = IngredientRules.categoryOf(stack);
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (method == CookMethod.JAM && stack.is(ModTags.JAM_SUGAR)) {
                nutrition += 1.5F; // сахар сам не еда, но варенье из него сытнее
                saturation += 0.5F;
            }
            // сырое мясо и рыба идут в дело «как жареные», только если прожарились
            boolean raw = category == IngredientCategory.MEAT || category == IngredientCategory.FISH;
            float factor = (raw && !properlyCooked) ? 1.0F : category.nutritionFactor();
            float duration = durationFactor(stack.get(ModComponents.CUT_FORM.get()));
            if (food != null) {
                nutrition += food.nutrition() * 0.75F * factor;
                saturation += food.saturation() * 0.75F * factor;
                ingredientEffects.addAll(FoodEffects.fromFood(food, duration, properlyCooked)); // уровень 1: сырые риски только у сырого
            }
            if (FoodEffects.allowsModEffects(dishTier) || method == CookMethod.JAM) { // ingredient_modifiers: только «Отличное» и «Шедевр»; варенье наследует всегда
                for (MobEffectInstance effect : IngredientModifiers.server(stack.getItem()).effects()) { // уровень 2
                    ingredientEffects.add(FoodEffects.scale(effect, duration));
                }
            }
            if (raw && !properlyCooked) {
                undercookedMeat = true;
            }
        }
        ids.addAll(baseIds);
        if (ids.isEmpty()) {
            ids.addAll(hiddenIds); // блюдо целиком из шуточных ингредиентов: прятать нечем, иначе у названия не будет основы
        }
        // слоты твёрдых ингредиентов: не больше maxIngredientEffects разных эффектов (жидкости, специи и соусы считаются отдельно)
        List<MobEffectInstance> effects = new ArrayList<>(FoodEffects.limit(ingredientEffects, CuisineConfig.MAX_INGREDIENT_EFFECTS.get()));
        if (undercookedMeat) {
            effects.add(new MobEffectInstance(MobEffects.HUNGER, 200, 0));
        }
        if (charred) {
            nutrition *= 0.4F;
            saturation *= 0.4F;
            effects.add(new MobEffectInstance(MobEffects.HUNGER, 100, 0));
        } else if (tier == Technique.MASTERPIECE) {
            effects.add(new MobEffectInstance(MobEffects.REGENERATION, 100, 0));
        }

        if (!charred && CookScoring.cutBonus(inputs) > 0.0F) {
            nutrition *= 1.1F; // бонус за контраст форм или однородную мелкую нарезку
        }
        if (!charred && method == CookMethod.FRIED && fatLayers > 0) {
            nutrition *= 1.0F + 0.06F * Math.min(fatLayers, CookingModel.DEEP_FRY_LAYERS - 1); // жир как лучшая замена маслу
        }
        if (!charred && method == CookMethod.FRIED && !oil && fatLayers == 0) {
            // без масла и жира: небольшой, но ощутимый штраф (-1.5 питательности и -1.0 насыщения), еда остаётся годной
            nutrition = Math.max(1.0F, nutrition - 1.5F);
            saturation = Math.max(0.0F, saturation - 1.0F);
        }
        if (method == CookMethod.DEEP_FRIED) {
            // фритюр: питательность сильно ниже обычного жаркого, зато насыщение высокое (еда в дорогу)
            nutrition *= 0.35F;
            saturation *= 1.6F;
        }
        if (penalty.toxic()) {
            effects.add(new MobEffectInstance(MobEffects.CONFUSION, 120, 0)); // недолгая тошнота (56-70% порчи)
        }
        nutrition = penalty.apply(nutrition);
        int finalNutrition = Mth.clamp(Math.round(nutrition), 1, 20);
        float finalSaturation = Math.max(0.1F, saturation);
        List<FoodProperties.PossibleEffect> possible = new ArrayList<>();
        for (MobEffectInstance effect : FoodEffects.merge(effects)) {
            possible.add(new FoodProperties.PossibleEffect(() -> effect, 1.0F));
        }
        FoodProperties raw = new FoodProperties(finalNutrition, finalSaturation, false, 1.6F,
                Optional.of(new ItemStack(Items.BOWL)), possible);

        Quality quality = CookScoring.qualityOf(dishTier); // качество строго по ступени мастерства (сгоревшее блюдо уже POOR)
        FoodProperties scaled = QualityUtils.modifyFoodProperties(raw, quality);
        // эффекты всегда срабатывают, длительность ограничена ступенью (6/10/10/14 с), эффекты мода только от «Отличного»
        scaled = new FoodProperties(scaled.nutrition(), scaled.saturation(), scaled.canAlwaysEat(), scaled.eatSeconds(),
                scaled.usingConvertsTo(), method == CookMethod.JAM ? FoodEffects.forTier(scaled.effects(), dishTier, Math.min(FoodEffects.maxTicksFor(dishTier), FoodEffects.SWEET_MAX_TICKS), true)
                        : FoodEffects.forTier(scaled.effects(), dishTier));
        if (nutritionCap >= 0 && scaled.nutrition() > nutritionCap) {
            // слишком мало помешивали: питательность ограничена
            scaled = new FoodProperties(nutritionCap, scaled.saturation(), scaled.canAlwaysEat(), scaled.eatSeconds(),
                    scaled.usingConvertsTo(), scaled.effects());
        }

        ItemStack dish = new ItemStack(ModItems.DISH.get());
        int traits = penalty.flavorNote() ? DishTraits.UNDERDONE : 0; // до 25% порчи: только лёгкая заметка во вкусе
        if (CookStatus.fromProgress(progress) == CookStatus.RAW && progress >= CookingModel.RAW_BELOW) {
            traits |= DishTraits.UNDERCOOKED; // сырое в целом, но уже не совсем сырое
        }
        dish.set(ModComponents.DISH_INFO.get(), new DishInfo(new ArrayList<>(ids), CookStatus.fromProgress(progress).ordinal(), charred, method, traits));
        dish.set(DataComponents.FOOD, scaled);
        dish.set(ModComponents.TECHNIQUE.get(), dishTier);
        StuffyFuns.attach(dish, inputs); // скрытый состав шуточных ингредиентов (Stuffy'n'Funs)
        dish.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(DishCategory.modelData(inputs, hash, method)));
        QualityUtils.setQuality(dish, quality);
        return dish;
    }

    /** Мелкая нарезка быстрее отдаёт вкус эффектам, целые продукты — медленнее. */
    private static float durationFactor(@Nullable CutForm cut) {
        if (cut == null) return 0.8F;
        return switch (cut) {
            case CHUNKS -> 0.9F;
            case STRIPS -> 0.95F;
            case SLICES -> 1.0F;
            case JULIENNE -> 1.05F;
            case DICED -> 1.15F;
            case MINCED -> 1.3F;
        };
    }

    private CustomDish() {}
}
