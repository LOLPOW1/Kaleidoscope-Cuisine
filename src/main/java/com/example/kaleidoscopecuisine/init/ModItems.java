package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.data.SpiceType;
import com.example.kaleidoscopecuisine.item.ChoppedHerbsItem;
import com.example.kaleidoscopecuisine.item.MixedLiquidItem;
import com.example.kaleidoscopecuisine.item.BreezeItem;
import com.example.kaleidoscopecuisine.item.CannedJarItem;
import com.example.kaleidoscopecuisine.item.SpiceItem;
import com.example.kaleidoscopecuisine.item.SpicemillItem;
import com.example.kaleidoscopecuisine.item.WaffleItem;
import com.example.kaleidoscopecuisine.item.CutFoodItem;
import com.example.kaleidoscopecuisine.item.DishItem;
import com.example.kaleidoscopecuisine.item.FatBottleItem;
import com.example.kaleidoscopecuisine.item.GlassJarItem;
import com.example.kaleidoscopecuisine.item.SauceBottleItem;
import com.example.kaleidoscopecuisine.item.JuiceBottleItem;
import net.minecraft.world.item.BlockItem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KaleidoscopeCuisine.MODID);

    public static final DeferredItem<BlockItem> JUICER = ITEMS.register("juicer",
            () -> new BlockItem(ModBlocks.JUICER.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> COMMISSIONER_TABLE = ITEMS.registerSimpleBlockItem(ModBlocks.COMMISSIONER_TABLE);

    /** Смешанная жидкость: три ингредиента, настоянные в тазу с водой над огнём. */
    public static final DeferredItem<MixedLiquidItem> MIXED_LIQUID = ITEMS.register("mixed_liquid",
            () -> new MixedLiquidItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<JuiceBottleItem> JUICE_BOTTLE = ITEMS.register("juice_bottle",
            () -> new JuiceBottleItem(new Item.Properties().stacksTo(16)));

    /** Жир из мяса (соковыжималка). Льётся в вок слоями; пустая бутылка возвращается. */
    public static final DeferredItem<FatBottleItem> FAT_BOTTLE = ITEMS.register("fat_bottle",
            () -> new FatBottleItem(new Item.Properties().stacksTo(16)));

    /** Соусы (4 порции): овощной из соковыжималки, демиглас из горшка, бёр-монте из вока. Наносятся двойным ПКМ в инвентаре. */
    public static final DeferredItem<SauceBottleItem> VEGETABLE_SAUCE = ITEMS.register("vegetable_sauce",
            () -> new SauceBottleItem(new Item.Properties().stacksTo(1), false));
    public static final DeferredItem<SauceBottleItem> DEMI_GLACE = ITEMS.register("demi_glace",
            () -> new SauceBottleItem(new Item.Properties().stacksTo(1), true));
    public static final DeferredItem<SauceBottleItem> BEURRE_MONTE = ITEMS.register("beurre_monte",
            () -> new SauceBottleItem(new Item.Properties().stacksTo(1), true));

    /** Пустая стеклянная банка (входит в #c:glass_jars). */
    public static final DeferredItem<GlassJarItem> GLASS_JAR = ITEMS.register("glass_jar",
            () -> new GlassJarItem(new Item.Properties().component(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY)));

    /** Банка с вареньем или консервами; модель — два слоя: тонируемое содержимое и стекло с крышкой. */
    public static final DeferredItem<CannedJarItem> CANNED_JAR = ITEMS.register("canned_jar",
            () -> new CannedJarItem(new Item.Properties().stacksTo(16)));

    /** Блюдо из нашего вока без рецепта Kaleidoscope. Появляется только как результат готовки. */
    public static final DeferredItem<DishItem> DISH = ITEMS.register("dish",
            () -> new DishItem(new Item.Properties().stacksTo(16)));

    /** Рубленая зелень из листвы: добавляется в сосуд в самом конце готовки (CUT_SOURCE хранит лист, цвет задаёт ItemColor). */
    public static final DeferredItem<ChoppedHerbsItem> CHOPPED_HERBS = ITEMS.register("chopped_herbs",
            () -> new ChoppedHerbsItem(new Item.Properties()));

    /** Нарезка любого продукта: одна серая заготовка на форму, цвет задаёт продукт (ItemColor). */
    public static final DeferredItem<CutFoodItem> CUT_FOOD = ITEMS.register("cut_food",
            () -> new CutFoodItem(new Item.Properties()));

    // ---------------------------------------------------------------- вафли, специи, «Бриз»

    /** Вафельница: редстоун-прибор для вафель (2 яйца + мука + сахар). */
    public static final DeferredItem<BlockItem> PORT_GRILL = ITEMS.register("port_grill",
            () -> new BlockItem(ModBlocks.PORT_GRILL.get(), new Item.Properties()));

    /** Таз для выдавливания соков (блок). */
    public static final DeferredItem<BlockItem> JUICE_BASIN = ITEMS.register("juice_basin",
            () -> new BlockItem(ModBlocks.JUICE_BASIN.get(), new Item.Properties()));

    /** Жидкое тесто (2 яйца + мука + сахар): порции выкладываются на Порт-Гриль и превращаются в вафли. */
    public static final DeferredItem<Item> LIQUID_BATTER = ITEMS.register("liquid_batter",
            () -> new Item(new Item.Properties().stacksTo(16)));

    /** Сушёные ягоды (копчение ягод): закуска и ингредиент; в Мельнице дают чёрный перец. */
    public static final DeferredItem<Item> DRIED_BERRIES = ITEMS.register("dried_berries",
            () -> new Item(new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder()
                    .nutrition(2).saturationModifier(0.4F).build())));

    /** Палочка корицы (копчение тропического бревна): целиком кладётся в блюда, в Мельнице даёт молотую корицу. */
    public static final DeferredItem<Item> CINNAMON_STICK = ITEMS.register("cinnamon_stick",
            () -> new Item(new Item.Properties()));

    /** Вафля; намазанная на доске вареньем получает слой варенья (компонент JAM_LAYER). */
    public static final DeferredItem<WaffleItem> WAFFLE = ITEMS.register("waffle",
            () -> new WaffleItem(new Item.Properties().stacksTo(16)
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build())));

    /** Вафельный рожок: крафт из двух вафель по вертикали; тара для мороженого в «Бризе». */
    public static final DeferredItem<Item> WAFFLE_CONE = ITEMS.register("waffle_cone",
            () -> new Item(new Item.Properties().stacksTo(16)));

    /** Продукты «Бриза»: смузи, милкшейк, коктейль, слаш, газировка, фруктовый лёд и мороженое (у каждого своя модель). */
    public static final DeferredItem<BreezeItem> SMOOTHIE = ITEMS.register("smoothie",
            () -> new BreezeItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<BreezeItem> MILKSHAKE = ITEMS.register("milkshake",
            () -> new BreezeItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<BreezeItem> COCKTAIL = ITEMS.register("cocktail",
            () -> new BreezeItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<BreezeItem> SLUSH = ITEMS.register("slush",
            () -> new BreezeItem(new Item.Properties().stacksTo(16)));
    /** Газировка «Бриза»: модель soda_bottle + окрашиваемый слой soda_liquid. */
    public static final DeferredItem<BreezeItem> SODA = ITEMS.register("soda",
            () -> new BreezeItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<BreezeItem> POPSICLE = ITEMS.register("popsicle",
            () -> new BreezeItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<BreezeItem> ICE_CREAM = ITEMS.register("ice_cream",
            () -> new BreezeItem(new Item.Properties().stacksTo(16)));

    /** Спецмол: ставится в мир блоком; работает как мешок, но принимает только специи. */
    public static final DeferredItem<SpicemillItem> SPICEMILL = ITEMS.register("spicemill",
            () -> new SpicemillItem(ModBlocks.SPICEMILL.get(), new Item.Properties().stacksTo(1)
                    .component(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY)));

    /** Шесть своих специй Спецмола (рецептов пока нет); седьмая специя, сахар, это ванильный minecraft:sugar без своего предмета. */
    public static final Map<SpiceType, DeferredItem<SpiceItem>> SPICES = registerSpices();

    private static Map<SpiceType, DeferredItem<SpiceItem>> registerSpices() {
        Map<SpiceType, DeferredItem<SpiceItem>> spices = new EnumMap<>(SpiceType.class);
        for (SpiceType type : SpiceType.values()) {
            if (!type.hasOwnItem()) {
                continue; // сахар это ванильный предмет, своего у него нет
            }
            spices.put(type, ITEMS.register(type.id(), () -> new SpiceItem(new Item.Properties(), type)));
        }
        return spices;
    }

    private ModItems() {}
}
