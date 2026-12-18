package com.example.kaleidoscopecuisine.juice;

import com.example.kaleidoscopecuisine.cook.FoodEffects;
import com.example.kaleidoscopecuisine.data.JuiceData;
import com.example.kaleidoscopecuisine.data.JuiceInfo;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModDataMaps;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.item.SauceFactory;
import com.example.kaleidoscopecuisine.modifier.IngredientModifiers;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import net.minecraft.world.level.Level;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JuiceHelper {
    /** Итог для сока. color == 0 — «не определён»: клиент возьмёт цвет из JSON-описания или по текстуре продукта. */
    public record Resolved(int color, int nutrition, float saturation, List<MobEffectInstance> effects) {}

    /**
     * Что можно выжимать: ЛЮБОЙ ингредиент (то же правило, что у вока и доски). Запись в data map juice.json — это только
     * переопределение (например, lethal у иглобрюха); без неё всё определяется автоматически. null = предмет не принимается.
     */
    @Nullable
    public static JuiceData accept(Level level, ItemStack stack) {
        // Stuffy'n'Funs (кроме плода хоруса) не выжимается: эти предметы только целиком идут в сосуд
        if (IngredientRules.isStuffyRestricted(stack)) {
            return null;
        }
        // иглобрюх: Kaleidoscope держит его в чёрном списке ингредиентов вока, но в тазу он снова выжимается (смертельный сок)
        boolean pufferfish = stack.is(Items.PUFFERFISH) && !stack.is(ModTags.INGREDIENT_BLACKLIST);
        if (!pufferfish && !IngredientRules.isIngredient(level, stack)) {
            return null;
        }
        JuiceData data = get(stack);
        return data != null ? data : JuiceData.DEFAULT;
    }

    /** Предмет-источник сока: у нарезки (cut_food) — исходный продукт. */
    public static ResourceLocation sourceId(ItemStack stack) {
        ResourceLocation cutSource = stack.get(ModComponents.CUT_SOURCE.get());
        return cutSource != null ? cutSource : BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    /** Свойства сока для предмета из data map (переопределение) или null. */
    @Nullable
    public static JuiceData get(ItemStack stack) {
        return stack.isEmpty() ? null : BuiltInRegistries.ITEM.getHolder(sourceId(stack)).map(h -> h.getData(ModDataMaps.JUICE)).orElse(null);
    }

    @Nullable
    public static JuiceData get(ResourceLocation itemId) {
        return BuiltInRegistries.ITEM.getHolder(itemId).map(h -> h.getData(ModDataMaps.JUICE)).orElse(null);
    }

    /** Данные сока по id предмета-источника: переопределение из data map либо значения по умолчанию. */
    public static JuiceData dataFor(ResourceLocation itemId) {
        JuiceData data = get(itemId);
        return data != null ? data : JuiceData.DEFAULT;
    }

    /**
     * Единый конвейер с нарезкой: цвет — ingredient_modifiers (raw_color); питательность и эффекты — автоматически из
     * FoodProperties продукта (уровень 1) + эффекты записи сока + эффекты ingredient_modifiers (уровень 2).
     */
    public static Resolved resolve(ResourceLocation source, JuiceData data) {
        Item item = BuiltInRegistries.ITEM.get(source);
        IngredientModifiers.Resolved modifier = IngredientModifiers.server(item);
        FoodProperties food = item.getDefaultInstance().get(DataComponents.FOOD);

        int color = data.color().orElse(modifier.rawColor().orElse(0)) & 0xFFFFFF;
        int nutrition = data.nutrition() >= 0 ? data.nutrition() : (food != null ? Math.max(1, Math.round(food.nutrition() * 0.8F)) : 2);
        float saturation = data.saturation() >= 0.0F ? data.saturation() : (food != null ? food.saturation() * 0.8F : 0.2F);

        List<MobEffectInstance> effects = new ArrayList<>();
        for (MobEffectInstance effect : data.effects()) {
            effects.add(new MobEffectInstance(effect));
        }
        effects.addAll(FoodEffects.fromFood(food, 1.0F));
        for (MobEffectInstance effect : modifier.effects()) {
            effects.add(new MobEffectInstance(effect));
        }
        return new Resolved(color, nutrition, saturation, FoodEffects.merge(effects));
    }

    /** Золотисто-кремовый цвет жира по умолчанию (переопределяется color в data map juice для конкретного мяса). */
    public static final int FAT_COLOR = 0xF4E1A1;

    /** Жир вытапливается из #kaleidoscope_cuisine:fat_sources (#c:meat, сырое и готовое мясо). */
    public static boolean isFatSource(ResourceLocation id) {
        return BuiltInRegistries.ITEM.getHolder(id).map(h -> h.is(ModTags.FAT_SOURCES)).orElse(false);
    }

    /**
     * Свойства жира из мяса: цвет золотисто-кремовый, эффекты и питательность — из того же конвейера FoodEffects, что у сока
     * (вытопленный жир считается приготовленным: сырые риски еды в него не переходят), питательность небольшая, насыщение высокое.
     */
    public static Resolved resolveFat(ResourceLocation source, JuiceData data) {
        Item item = BuiltInRegistries.ITEM.get(source);
        IngredientModifiers.Resolved modifier = IngredientModifiers.server(item);
        FoodProperties food = item.getDefaultInstance().get(DataComponents.FOOD);

        int color = data.color().orElse(FAT_COLOR) & 0xFFFFFF;
        int nutrition = food != null ? Math.max(1, Math.round(food.nutrition() * 0.4F)) : 1;
        float saturation = food != null ? food.saturation() * 1.2F : 0.3F;

        List<MobEffectInstance> effects = new ArrayList<>();
        for (MobEffectInstance effect : data.effects()) {
            effects.add(new MobEffectInstance(effect));
        }
        effects.addAll(FoodEffects.fromFood(food, 1.0F, true));
        for (MobEffectInstance effect : modifier.effects()) {
            effects.add(new MobEffectInstance(effect));
        }
        return new Resolved(color, nutrition, saturation, FoodEffects.merge(effects));
    }

    /** Овощи (#kaleidoscope_cuisine:sauce_vegetables, в том числе #c:vegetables). */
    public static boolean isVegetable(ResourceLocation id) {
        return BuiltInRegistries.ITEM.getHolder(id).map(h -> h.is(ModTags.SAUCE_VEGETABLES)).orElse(false);
    }

    /** Цвет овощного соуса, если у сока нет собственного цвета (иначе бутылка получилась бы чёрной). */
    private static final int VEGETABLE_SAUCE_COLOR = 0x8DB04A;

    /**
     * Овощной соус для вока: из одного или нескольких овощных соков. Цвет — среднее цветов соков, питательность и насыщение —
     * половина суммы (порция соуса меньше бутылки сока), эффекты складываются тем же конвейером, что у сока.
     */
    public static ItemStack makeVegetableSauce(List<ResourceLocation> sources) {
        int r = 0, g = 0, b = 0, colored = 0;
        int nutrition = 0;
        float saturation = 0.0F;
        List<MobEffectInstance> effects = new ArrayList<>();
        for (ResourceLocation source : sources) {
            Resolved resolved = resolve(source, dataFor(source));
            if (resolved.color() != 0) {
                r += resolved.color() >> 16 & 0xFF;
                g += resolved.color() >> 8 & 0xFF;
                b += resolved.color() & 0xFF;
                colored++;
            }
            nutrition += resolved.nutrition();
            saturation += resolved.saturation();
            resolved.effects().forEach(effect -> effects.add(new MobEffectInstance(effect)));
        }
        int color = colored == 0 ? VEGETABLE_SAUCE_COLOR : (r / colored) << 16 | (g / colored) << 8 | b / colored;
        return SauceFactory.vegetableSauce(color, Math.max(1, nutrition / 2), saturation * 0.5F, FoodEffects.merge(effects), sources);
    }

    /** Бутылка жира: не пьётся, содержит источник и цвет (для модели и вока). */
    public static ItemStack makeFatBottle(ResourceLocation source, JuiceData data) {
        ItemStack bottle = new ItemStack(ModItems.FAT_BOTTLE.get());
        bottle.set(ModComponents.JUICE_INFO.get(), new JuiceInfo(source, resolveFat(source, data).color()));
        return bottle;
    }

    /**
     * Собирает бутылку сока. Питательность и эффекты кладутся в стандартный компонент FOOD,
     * поэтому выпить её умеет сама игра, а пустая бутылка возвращается автоматически.
     */
    public static ItemStack makeBottle(ResourceLocation source, JuiceData data) {
        if (isFatSource(source)) {
            return makeFatBottle(source, data); // мясо в соковыжималке даёт жир, а не сок
        }
        Resolved resolved = resolve(source, data);
        ItemStack bottle = new ItemStack(ModItems.JUICE_BOTTLE.get());
        bottle.set(ModComponents.JUICE_INFO.get(), new JuiceInfo(source, resolved.color()));
        List<FoodProperties.PossibleEffect> effects = resolved.effects().stream()
                .map(e -> new FoodProperties.PossibleEffect(() -> new MobEffectInstance(e), 1.0F))
                .toList();
        bottle.set(DataComponents.FOOD, new FoodProperties(
                resolved.nutrition(), resolved.saturation(), true, 1.6F,
                Optional.of(new ItemStack(Items.GLASS_BOTTLE)), effects));
        return bottle;
    }

    private JuiceHelper() {}
}
