package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * Теги мода (data/kaleidoscope_cuisine/tags/item):
 * <pre>
 * vegetables, fruits, fungi, raw_meats  категории ингредиентов
 * choppable                             объединение категорий (что имеет смысл резать)
 * excluded                              исключения: зерно, готовое мясо, гнилая плоть (вычитаются в коде)
 * fat_sources, jam_sugar, jam_honey, water_buckets  жир, варенье, вёдра с водой
 * wok_ingredients                       что вообще можно положить в вок (кроме еды с компонентом FOOD и ингредиентов рецептов)
 * </pre>
 */
public final class ModTags {
    public static final TagKey<Item> VEGETABLES = tag("vegetables");
    public static final TagKey<Item> FRUITS = tag("fruits");
    public static final TagKey<Item> FUNGI = tag("fungi");
    public static final TagKey<Item> RAW_MEATS = tag("raw_meats");
    public static final TagKey<Item> FISH = tag("fish");
    public static final TagKey<Item> GRAINS = tag("grains");
    public static final TagKey<Item> CHOPPABLE = tag("choppable");
    public static final TagKey<Item> EXCLUDED = tag("excluded");
    public static final TagKey<Item> WOK_INGREDIENTS = tag("wok_ingredients");
    /** Шуточные ингредиенты модуля «Stuffy'n'Funs»: срабатывают при поедании блюда (отключается конфигом enableStuffyAndFuns). */
    public static final TagKey<Item> STUFFY = tag("stuffy_ingredients");
    /** Из чего в соковыжималке вытапливается жир (#c:meat, сырое и готовое мясо). */
    public static final TagKey<Item> FAT_SOURCES = tag("fat_sources");
    /** Сахар и мёд для варенья в горшке. */
    public static final TagKey<Item> JAM_SUGAR = tag("jam_sugar");
    /** Овощи для соусов: #c:vegetables в соковыжималке (овощной соус) и демиглас в горшке. */
    public static final TagKey<Item> SAUCE_VEGETABLES = tag("sauce_vegetables");
    /** Мука (#c:flour, #c:flours/wheat): загуститель овощного соуса в воке; сама по себе не еда. */
    public static final TagKey<Item> FLOUR = tag("flour");
    /** Яйца (ингредиент бёр-монте в воке; сами по себе не еда). */
    public static final TagKey<Item> EGGS = tag("eggs");
    public static final TagKey<Item> JAM_HONEY = tag("jam_honey");
    /** Вёдра с водой: ванильное, #c:buckets/water и #c:bucket_waters (вок и горшок). */
    public static final TagKey<Item> WATER_BUCKETS = tag("water_buckets");
    /**
     * Чёрный список ингредиентов: предметы отсюда нельзя положить на разделочную доску, в вок, горшок и котёл. Расширяется
     * датапаками (data/kaleidoscope_cuisine/tags/item/ingredient_blacklist.json), по умолчанию содержит кожу.
     */
    public static final TagKey<Item> INGREDIENT_BLACKLIST = tag("ingredient_blacklist");
    /** Специи для Спецмола (соль, перцы, паприки, чили, хмели-сунели, корица и специи из других модов). */
    public static final TagKey<Item> SPICES = tag("spices");
    /** Сахар для вафель и мороженого. */
    public static final TagKey<Item> SUGARS = tag("sugars");
    /** Молоко для смузи, мороженого и милкшейка (ведро молока и молоко из других модов). */
    public static final TagKey<Item> MILK = tag("milk");
    /** Лёд и снежки для слаша, фруктового льда и мороженого. */
    public static final TagKey<Item> FROZEN = tag("frozen");
    /** Что можно положить в слот начинки мороженого: фрукты, ягоды, сладости, шоколад, торты и напитки. */
    public static final TagKey<Item> TOPPINGS = tag("ice_cream_toppings");
    /** Фрукты и ягоды для смузи и фруктовых соков в «Бризе». */
    public static final TagKey<Item> FLAVORINGS = tag("flavorings");
    /** Стеклянные банки для консервации: наша glass_jar и банки из других модов (#c:glass_jars). */
    public static final TagKey<Item> GLASS_JARS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "glass_jars"));

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, KaleidoscopeCuisine.id(name));
    }

    private ModTags() {}
}
