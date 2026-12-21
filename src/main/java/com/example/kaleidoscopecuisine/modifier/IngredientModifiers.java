package com.example.kaleidoscopecuisine.modifier;

import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import com.example.kaleidoscopecuisine.init.ModTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Реестр описаний ингредиентов. Сервер загружает JSON (IngredientModifierLoader), клиент получает копию по сети
 * (IngredientModifiersPayload). Подбор трёхступенчатый (предметы, теги, ключевые слова, см. resolve): цвет берёт первое подошедшее
 * описание по приоритету, мастерство суммируется, эффекты берутся с высшей ступени.
 */
public final class IngredientModifiers {
    public static final Resolved NONE = new Resolved(OptionalInt.empty(), OptionalInt.empty(), List.of(), 0.0F, false);

    /** Итог для одного предмета. elegant: хотя бы одно подошедшее описание (предмет, тег или ключевое слово) помечено "elegant": true. */
    public record Resolved(OptionalInt rawColor, OptionalInt cookedColor, List<MobEffectInstance> effects, float mastery, boolean elegant) {}

    private static volatile List<IngredientModifier> serverList = List.of();
    private static volatile List<IngredientModifier> clientList = List.of();
    private static final Map<Item, Resolved> SERVER_CACHE = new ConcurrentHashMap<>();
    private static final Map<Item, Resolved> CLIENT_CACHE = new ConcurrentHashMap<>();

    public static void setServer(List<IngredientModifier> list) {
        serverList = sorted(list);
        SERVER_CACHE.clear();
    }

    public static void setClient(List<IngredientModifier> list) {
        clientList = sorted(list);
        CLIENT_CACHE.clear();
    }

    public static List<IngredientModifier> serverEntries() {
        return serverList;
    }

    /** Теги могли обновиться — кэш сопоставления нужно пересчитать. */
    public static void clearCaches() {
        SERVER_CACHE.clear();
        CLIENT_CACHE.clear();
    }

    /** Свойства для сервера; при enableIngredientModifiers = false эффекты из описаний не выдаются (цвета остаются). */
    public static Resolved server(Item item) {
        Resolved resolved = SERVER_CACHE.computeIfAbsent(item, i -> resolve(serverList, i));
        if (!CuisineConfig.ENABLE_INGREDIENT_MODIFIERS.get() && !resolved.effects().isEmpty()) {
            return new Resolved(resolved.rawColor(), resolved.cookedColor(), List.of(), resolved.mastery(), resolved.elegant());
        }
        return resolved;
    }

    public static Resolved client(Item item) {
        return CLIENT_CACHE.computeIfAbsent(item, i -> resolve(clientList, i));
    }

    private static List<IngredientModifier> sorted(List<IngredientModifier> list) {
        List<IngredientModifier> copy = new ArrayList<>(list);
        copy.sort(Comparator.comparingInt(IngredientModifier::priority).reversed());
        return List.copyOf(copy);
    }

    /** Ступени подбора: чем меньше число, тем выше ступень. 0 = предмет не подходит. */
    private static final int TIER_ITEM = 1;
    private static final int TIER_TAG = 2;
    private static final int TIER_KEYWORD = 3;

    /**
     * Подбор для предмета. Цвета и мастерство собираются со всех подошедших описаний, как раньше. Эффекты берутся только с
     * высшей ступени, где они есть: точные предметы важнее тегов, теги важнее ключевых слов. На ступени ключевых слов
     * побеждает описание с самым длинным совпавшим словом, то есть самое точное. Эффекты фиксированные, без случайности.
     */
    private static Resolved resolve(List<IngredientModifier> list, Item item) {
        OptionalInt raw = OptionalInt.empty();
        OptionalInt cooked = OptionalInt.empty();
        float mastery = 0.0F;
        boolean any = false;
        boolean elegant = false;
        List<MobEffectInstance> itemEffects = new ArrayList<>();
        List<MobEffectInstance> tagEffects = new ArrayList<>();
        IngredientModifier keywordBest = null;
        int keywordLength = 0;
        boolean foodLike = isFoodLike(item);
        for (IngredientModifier modifier : list) {
            int tier = tierOf(modifier, item, foodLike);
            if (tier == 0) {
                continue;
            }
            any = true;
            elegant |= modifier.elegant(); // флаг действует с любой ступени подбора: предметы, теги и ключевые слова
            if (raw.isEmpty() && modifier.rawColor().isPresent()) {
                raw = OptionalInt.of(modifier.rawColor().get());
            }
            if (cooked.isEmpty() && modifier.cookedColor().isPresent()) {
                cooked = OptionalInt.of(modifier.cookedColor().get());
            }
            mastery += modifier.mastery();
            if (tier == TIER_ITEM) {
                itemEffects.addAll(modifier.effects());
            } else if (tier == TIER_TAG) {
                tagEffects.addAll(modifier.effects());
            } else {
                int length = longestKeyword(modifier, item);
                if (length > keywordLength && !modifier.effects().isEmpty()) {
                    keywordBest = modifier;
                    keywordLength = length;
                }
            }
        }
        List<MobEffectInstance> effects = !itemEffects.isEmpty() ? itemEffects
                : !tagEffects.isEmpty() ? tagEffects
                : keywordBest != null ? new ArrayList<>(keywordBest.effects()) : List.of();
        if (!any) {
            return NONE;
        }
        if (IngredientRules.isFlour(new net.minecraft.world.item.ItemStack(item))) {
            // мука (create:wheat_flour, #c:flours...): ключевое слово flour не должно давать ей эффекты и бонус мастерства
            effects = List.of();
            mastery = 0.0F;
        }
        return new Resolved(raw, cooked, List.copyOf(effects), mastery, elegant);
    }

    private static int tierOf(IngredientModifier modifier, Item item, boolean foodLike) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        boolean tag = false;
        for (String entry : modifier.items()) {
            if (entry.startsWith("#")) {
                tag |= isInTag(item, entry.substring(1));
            } else if (id.toString().equals(entry)) {
                return TIER_ITEM;
            }
        }
        for (String entry : modifier.tags()) {
            tag |= isInTag(item, entry.startsWith("#") ? entry.substring(1) : entry);
        }
        if (tag) {
            return TIER_TAG;
        }
        return foodLike && longestKeyword(modifier, item) > 0 ? TIER_KEYWORD : 0;
    }

    private static boolean isInTag(Item item, String tagName) {
        ResourceLocation tagId = ResourceLocation.tryParse(tagName);
        return tagId != null && item.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, tagId));
    }

    /** Длина самого длинного ключевого слова, встретившегося в пути id предмета (без учёта регистра); 0 = нет совпадения. */
    private static int longestKeyword(IngredientModifier modifier, Item item) {
        String path = BuiltInRegistries.ITEM.getKey(item).getPath().toLowerCase(Locale.ROOT);
        int best = 0;
        for (String keyword : modifier.keywords()) {
            String word = keyword.toLowerCase(Locale.ROOT);
            if (!word.isEmpty() && word.length() > best && path.contains(word)) {
                best = word.length();
            }
        }
        return best;
    }

    /** Ключевые слова действуют только на еду, напитки и кулинарные ингредиенты, а не на любые предметы. */
    private static boolean isFoodLike(Item item) {
        return item.components().has(DataComponents.FOOD) || item.builtInRegistryHolder().is(ModTags.WOK_INGREDIENTS)
                || item.builtInRegistryHolder().is(ModTags.FLAVORINGS) || item.builtInRegistryHolder().is(ModTags.MILK)
                || item.builtInRegistryHolder().is(ModTags.SPICES);
    }

    private IngredientModifiers() {}
}
