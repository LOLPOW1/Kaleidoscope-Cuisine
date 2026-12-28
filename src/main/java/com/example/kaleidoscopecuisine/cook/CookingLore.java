package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.CookStatus;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.Quality;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.QualityUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import com.example.kaleidoscopecuisine.util.CookeryQualityHelper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static java.util.Map.entry;

/**
 * Справочник «Кулинарные описания» в тултипе блюда (все описания берутся из него): одна строка о состоянии блюда (суп, баланда, варенье или жаркое в
 * сыром, недоготовленном, готовом и пережаренном виде) и по одной строке о каждом ингредиенте, которому нашлась запись.
 * Тексты лежат в lang (ключи lore.kaleidoscope_cuisine.ingredient.* и lore.kaleidoscope_cuisine.state.*, EN и RU) в виде двух
 * предложений. Строка делится по границам предложений, и показывается ровно одно: какое именно, решает стабильное зерно из
 * состава блюда на стеке (хеш DishInfo и ключа записи), поэтому при наведении оно не мигает и не меняется между кадрами.
 */
public final class CookingLore {
    private static final String INGREDIENT = "lore.kaleidoscope_cuisine.ingredient.";
    private static final String STATE = "lore.kaleidoscope_cuisine.state.";
    /** Сколько ингредиентов с описаниями показывать в одном тултипе, чтобы он не разрастался. */
    private static final int MAX_INGREDIENT_LINES = 5;

    /** Запись справочника -> слова в id предметов, которые к ней относятся (по границам слов). */
    private static final Map<String, List<String>> STEMS = Map.ofEntries(
            entry("chicken", List.of("chicken", "chickens")),
            entry("beef", List.of("beef", "beefs", "steak")),
            entry("pork", List.of("pork", "porkchop", "porks")),
            entry("lamb", List.of("lamb", "lambs", "mutton")),
            entry("venison", List.of("venison", "venisons")),
            entry("duck", List.of("duck", "ducks")),
            entry("turkey", List.of("turkey", "turkeys")),
            entry("rabbit", List.of("rabbit", "rabbits")),
            entry("goose", List.of("goose", "gooses")),
            entry("quail", List.of("quail", "quails")),
            entry("trout", List.of("trout", "trouts")),
            entry("lobster", List.of("lobster", "lobsters")),
            entry("salmon", List.of("salmon", "salmons")),
            entry("shrimp", List.of("prawn", "shrimp", "shrimps")),
            entry("crab", List.of("crab", "crabs")),
            entry("mussels", List.of("mussel", "mussels")),
            entry("oysters", List.of("oyster", "oysters")),
            entry("squid", List.of("glow_squid", "squid", "squids")),
            entry("cod", List.of("cod", "cods")),
            entry("tuna", List.of("tuna", "tunas")),
            entry("potato", List.of("potato", "potatoes", "potatos")),
            entry("carrot", List.of("carrot", "carrots")),
            entry("onion", List.of("onion", "onions")),
            entry("garlic", List.of("garlic", "garlics")),
            entry("tomato", List.of("tomato", "tomatoes", "tomatos")),
            entry("cucumber", List.of("cucumber", "cucumbers")),
            entry("cabbage", List.of("cabbage", "cabbages")),
            entry("broccoli", List.of("broccoli", "broccolis")),
            entry("cauliflower", List.of("cauliflower", "cauliflowers")),
            entry("spinach", List.of("spinach", "spinachs")),
            entry("pumpkin", List.of("pumpkin", "pumpkins")),
            entry("zucchini", List.of("zucchini", "zucchinis")),
            entry("eggplant", List.of("eggplant", "eggplants")),
            entry("bell_pepper", List.of("bell_pepper", "bell_peppers", "sweet_pepper")),
            entry("chili", List.of("chile", "chili", "chilis", "chilli", "green_chili", "red_chili")),
            entry("corn", List.of("corn", "corns", "maize")),
            entry("peas", List.of("pea", "peas")),
            entry("beans", List.of("bean", "beans")),
            entry("lentils", List.of("lentil", "lentils")),
            entry("mushroom", List.of("mushroom", "mushrooms")),
            entry("coconut", List.of("coconut", "coconuts")),
            entry("apple", List.of("apple", "apples")),
            entry("pear", List.of("pear", "pears")),
            entry("peach", List.of("peach", "peachs")),
            entry("apricot", List.of("apricot", "apricots")),
            entry("plum", List.of("plum", "plums")),
            entry("cherry", List.of("cherries", "cherry")),
            entry("grape", List.of("grape", "grapes")),
            entry("orange", List.of("orange", "oranges")),
            entry("lemon", List.of("lemon", "lemons")),
            entry("lime", List.of("lime", "limes")),
            entry("banana", List.of("banana", "bananas")),
            entry("mango", List.of("mango", "mangos")),
            entry("pineapple", List.of("pineapple", "pineapples")),
            entry("watermelon", List.of("watermelon", "watermelons")),
            entry("melon", List.of("melon", "melon_slice", "melons")),
            entry("kiwi", List.of("kiwi", "kiwis")),
            entry("pomegranate", List.of("pomegranate", "pomegranates")),
            entry("fig", List.of("fig", "figs")),
            entry("date", List.of("date", "dates")),
            entry("avocado", List.of("avocado", "avocados")),
            entry("strawberry", List.of("strawberries", "strawberry")),
            entry("raspberry", List.of("raspberries", "raspberry")),
            entry("blueberry", List.of("blueberries", "blueberry")),
            entry("blackberry", List.of("blackberries", "blackberry")),
            entry("cranberry", List.of("cranberries", "cranberry")),
            entry("elderberry", List.of("elderberries", "elderberry")),
            entry("currant", List.of("currant", "currants")),
            entry("gooseberry", List.of("gooseberries", "gooseberry")),
            entry("lingonberry", List.of("lingonberries", "lingonberry")),
            entry("walnut", List.of("walnut", "walnuts")),
            entry("almond", List.of("almond", "almonds")),
            entry("hazelnut", List.of("hazelnut", "hazelnuts")),
            entry("pistachio", List.of("pistachio", "pistachios")),
            entry("peanut", List.of("peanut", "peanuts")),
            entry("cashew", List.of("cashew", "cashews")),
            entry("sesame", List.of("sesame", "sesames")),
            entry("sunflower_seed", List.of("sunflower_seed", "sunflower_seeds")),
            entry("basil", List.of("basil", "basils")),
            entry("rosemary", List.of("rosemaries", "rosemary")),
            entry("thyme", List.of("thyme", "thymes")),
            entry("mint", List.of("mint", "mints")),
            entry("cinnamon", List.of("cinnamon", "cinnamon_stick", "cinnamons")),
            entry("vanilla", List.of("vanilla", "vanillas")),
            entry("ginger", List.of("ginger", "gingers")),
            entry("saffron", List.of("saffron", "saffrons")),
            entry("black_pepper", List.of("black_pepper", "black_peppers", "peppercorn")),
            entry("nutmeg", List.of("nutmeg", "nutmegs"))
    );

    private CookingLore() {}

    /**
     * Строки справочника для тултипа блюда или банки. Строка состояния (готовность блюда) показывается всегда, а описания ингредиентов (поэтическое
     * «лоре») только у блюд ступени «Хорошее» и выше, которые не сгорели и не пережарены. У сгоревшего, пережаренного и
     * «Обычного» блюда остаются одни строки состояния.
     */
    public static List<Component> describe(DishInfo info, ItemStack stack) {
        return describe(info, ingredientLoreAllowed(info, stack));
    }

    /** Можно ли показывать описания ингредиентов: «Хорошее» и выше, не сгорело и не пережарено. */
    public static boolean ingredientLoreAllowed(DishInfo info, ItemStack stack) {
        CookStatus status = CookStatus.byOrdinal(info.status());
        if (info.charred() || status == CookStatus.BURNT || status == CookStatus.OVERCOOKED) {
            return false;
        }
        Technique technique = stack.get(ModComponents.TECHNIQUE.get());
        if (technique != null) {
            return technique.ordinal() >= Technique.GOOD.ordinal();
        }
        // блюдо без мастерства (старое сохранение, банка): судим по качеству Kaleidoscope, без него считаем «Обычным»
        return CookeryQualityHelper.hasQuality(stack) && CookeryQualityHelper.getQuality(stack) != Quality.POOR;
    }

    /** Все строки справочника: состояние и описания ингредиентов (для кода, которому не нужны подсказки по ступени). */
    public static List<Component> describe(DishInfo info) {
        return describe(info, true);
    }

    private static List<Component> describe(DishInfo info, boolean withIngredients) {
        List<Component> lines = new ArrayList<>();
        int seed = Objects.hash(info.ingredients(), info.status(), info.method(), info.traits());
        String stateKey = stateKey(info);
        if (stateKey != null) {
            Component line = sentence(STATE + stateKey, seed, ChatFormatting.DARK_GRAY); // описание состояния: тёмно-серое
            if (line != null) {
                lines.add(line);
            }
        }
        if (!withIngredients) {
            return lines; // «Обычное», сгоревшее и пережаренное блюдо: только состояние, без описаний ингредиентов
        }
        Set<String> slugs = new LinkedHashSet<>();
        for (ResourceLocation id : info.ingredients()) {
            String slug = slugOf(id);
            if (slug != null) {
                slugs.add(slug);
            }
        }
        int shown = 0;
        for (String slug : slugs) {
            if (shown++ >= MAX_INGREDIENT_LINES) {
                break;
            }
            Component line = sentence(INGREDIENT + slug, seed, ChatFormatting.GRAY); // описание ингредиента: светло-серое
            if (line != null) {
                lines.add(line);
            }
        }
        return lines;
    }

    /** soup | balanda | jam | roast и состояние: raw | undercooked | done | overcooked; сгоревшему блюду описания нет. */
    private static String stateKey(DishInfo info) {
        String dish;
        if (DishTraits.has(info.traits(), DishTraits.GRUEL)) {
            dish = "balanda";
        } else if (info.method() == CookMethod.JAM) {
            dish = "jam";
        } else if (info.method() == CookMethod.BOILED) {
            dish = "soup";
        } else {
            dish = "roast";
        }
        String state = switch (CookStatus.values()[Math.min(info.status(), CookStatus.values().length - 1)]) {
            case RAW -> DishTraits.has(info.traits(), DishTraits.UNDERCOOKED) ? "undercooked" : "raw";
            case COOKED -> "done";
            case OVERCOOKED -> "overcooked";
            default -> null;
        };
        return state == null ? null : dish + "." + state;
    }

    /** Запись справочника для ингредиента по id предмета: побеждает самое длинное совпавшее слово («pineapple», а не «apple»). */
    static String slugOf(ResourceLocation id) {
        String path = "_" + id.getPath().replace('/', '_') + "_";
        String best = null;
        int bestLength = 0;
        for (Map.Entry<String, List<String>> entry : STEMS.entrySet()) {
            for (String stem : entry.getValue()) {
                if (stem.length() > bestLength && path.contains("_" + stem + "_")) {
                    best = entry.getKey();
                    bestLength = stem.length();
                }
            }
        }
        return best;
    }

    /** Одно предложение записи (lang хранит два): делит по «. », берёт по зерну, кончает точкой. null, если записи нет. */
    private static Component sentence(String key, int seed, ChatFormatting color) {
        Language language = Language.getInstance();
        if (!language.has(key)) {
            return null;
        }
        String[] parts = language.getOrDefault(key).trim().split("\\.\\s+");
        String text = parts[Math.floorMod(Objects.hash(seed, key), parts.length)].trim();
        while (text.endsWith(".")) {
            text = text.substring(0, text.length() - 1).trim();
        }
        if (text.isEmpty()) {
            return null;
        }
        // только само предложение, без префикса «Ингредиент: »
        return Component.literal(text + ".").withStyle(color, ChatFormatting.ITALIC);
    }
}
