package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.block.CellarJarBlock;
import com.example.kaleidoscopecuisine.block.CellarJarBlockEntity;
import com.example.kaleidoscopecuisine.data.CookStatus;
import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.data.BreezeInfo;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.data.MixedInfo;
import com.example.kaleidoscopecuisine.data.SauceData;
import com.example.kaleidoscopecuisine.data.JuiceInfo;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.example.kaleidoscopecuisine.init.ModBlocks;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModMenus;
import com.example.kaleidoscopecuisine.init.ModParticles;
import com.example.kaleidoscopecuisine.init.ModTags;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    /** Цвет содержимого банки без данных (пустая или без состава). */
    private static final int JAR_DEFAULT_COLOR = 0xFFC8A060;
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        // Сок: слой 1 модели бутылки. Цвет задан при розливе; 0 = не определён — берём единым конвейером (JSON -> текстура).
        event.register((stack, tintIndex) -> {
            if (tintIndex != 1) {
                return -1;
            }
            JuiceInfo info = stack.get(ModComponents.JUICE_INFO.get());
            if (info == null) {
                return -1;
            }
            int rgb = info.color() != 0 ? info.color() : IngredientColors.raw(BuiltInRegistries.ITEM.get(info.source()));
            return 0xFF000000 | (rgb & 0xFFFFFF);
        }, ModItems.JUICE_BOTTLE.get(), ModItems.FAT_BOTTLE.get()); // жир красится тем же слоем жидкости (золотисто-кремовый)

        // Смешанная жидкость из таза: слой жидкости красится средним цветом трёх продуктов настоя
        event.register((stack, tintIndex) -> {
            MixedInfo info = stack.get(ModComponents.MIXED_INFO.get());
            if (tintIndex != 1 || info == null) {
                return -1;
            }
            return 0xFF000000 | (info.color() != 0 ? info.color() & 0xFFFFFF : IngredientColors.blend(info.sources()));
        }, ModItems.MIXED_LIQUID.get());

        // Специи: слой 0 (серый порошок seasons) красится цветом специи, слой 1 (мешочек seasons_bag) остаётся без окраски (-1)
        for (var entry : ModItems.SPICES.entrySet()) {
            int color = 0xFF000000 | entry.getKey().color();
            event.register((stack, tintIndex) -> tintIndex == 0 ? color : -1, entry.getValue().get());
        }

        // Вафля: слой 1 (варенье) красится цветом банки; без варенья слой прозрачен и цвет не важен
        event.register((stack, tintIndex) -> {
            DishInfo jam = stack.get(ModComponents.JAM_LAYER.get());
            return tintIndex == 1 && jam != null ? dishInfoColor(jam) : -1;
        }, ModItems.WAFFLE.get());

        // Бриз: слой жидкости (слой 1: смузи, милкшейк, коктейль, слаш, фруктовый лёд) красится по источникам вкуса или заданным цветом
        event.register((stack, tintIndex) -> {
            BreezeInfo info = stack.get(ModComponents.BREEZE_INFO.get());
            return tintIndex == 1 && info != null ? 0xFF000000 | breezeColor(info) : -1;
        }, ModItems.SMOOTHIE.get(), ModItems.MILKSHAKE.get(), ModItems.COCKTAIL.get(), ModItems.SLUSH.get(), ModItems.POPSICLE.get());

        // Мороженое: каждый шарик (слой 1 снизу, до слоя 3) красится своим цветом
        event.register((stack, tintIndex) -> {
            BreezeInfo info = stack.get(ModComponents.BREEZE_INFO.get());
            return tintIndex >= 1 && info != null ? 0xFF000000 | scoopColor(info, tintIndex - 1) : -1;
        }, ModItems.ICE_CREAM.get());

        // Газировка: окрашиваемый слой soda_liquid на tintindex 0, цвет из продукта-источника (конвейер SpriteColors и ingredient_modifiers)
        event.register((stack, tintIndex) -> {
            BreezeInfo info = stack.get(ModComponents.BREEZE_INFO.get());
            return tintIndex == 0 && info != null ? 0xFF000000 | breezeColor(info) : -1;
        }, ModItems.SODA.get());

        // Соусы: слой 1 (жидкость) красится цветом соуса
        event.register((stack, tintIndex) -> {
            SauceData sauce = stack.get(ModComponents.SAUCE_DATA.get());
            return tintIndex == 1 && sauce != null ? 0xFF000000 | sauce.color() : 0xFFFFFFFF;
        }, ModItems.VEGETABLE_SAUCE.get(), ModItems.DEMI_GLACE.get(), ModItems.BEURRE_MONTE.get());

        // Банка: слой 0 (jar_content) — серый шаблон, красится цветом содержимого; слой 1 (jar_overlay) — стекло и крышка без окраски.
        event.register((stack, tintIndex) -> tintIndex == 0 ? jarContentColor(stack) : 0xFFFFFFFF, ModItems.CANNED_JAR.get());

        // Рубленая зелень: серый шаблон «крошки», цвет берётся у листа (цвет листвы из BlockColors/ItemColors, иначе зелёный)
        event.register((stack, tintIndex) -> tintIndex == 0 ? herbColor(stack) : -1, ModItems.CHOPPED_HERBS.get());

        // Нарезка: единственный слой шаблона красится цветом продукта; в воке — по готовности (сырое -> готовое -> чёрное).
        event.register((stack, tintIndex) -> {
            ResourceLocation source = stack.get(ModComponents.CUT_SOURCE.get());
            if (tintIndex != 0 || source == null) {
                return -1;
            }
            Integer doneness = stack.get(ModComponents.DONENESS.get());
            int rgb = IngredientColors.forDoneness(BuiltInRegistries.ITEM.get(source), doneness == null ? 0 : doneness);
            return 0xFF000000 | (rgb & 0xFFFFFF);
        }, ModItems.CUT_FOOD.get());
    }

    /**
     * Цвет содержимого банки по составу и готовности (единый конвейер IngredientColors). Сахар варенья в расчёт не берётся:
     * он белый и обесцвечивал бы ягоды.
     */
    private static int jarContentColor(ItemStack stack) {
        DishInfo info = stack.get(ModComponents.DISH_INFO.get());
        return dishInfoColor(info);
    }

    /** Цвет слоя «Бриза»: заданный при розливе, иначе средний цвет продуктов-источников (как у соков). */
    private static int breezeColor(BreezeInfo info) {
        if (info.color() != 0) {
            return info.color() & 0xFFFFFF;
        }
        if (info.sources().isEmpty()) {
            return 0xF3E5B5;
        }
        long r = 0, g = 0, b = 0;
        for (ResourceLocation id : info.sources()) {
            int color = IngredientColors.raw(BuiltInRegistries.ITEM.get(id));
            r += (color >> 16) & 0xFF;
            g += (color >> 8) & 0xFF;
            b += color & 0xFF;
        }
        int n = info.sources().size();
        return (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    /** Цвет рубленой зелени: цвет листа-источника (HerbColors), с альфой для ItemColor. */
    private static int herbColor(ItemStack stack) {
        return 0xFF000000 | HerbColors.of(stack.get(ModComponents.CUT_SOURCE.get()));
    }

    /**
     * Цвет шарика мороженого по номеру снизу: заданный цвет, а ноль означает «цвет очередного продукта из sources» (для
     * шариков с начинкой). Мороженое старого образца без списка шариков красится как один шарик.
     */
    private static int scoopColor(BreezeInfo info, int index) {
        if (info.scoops().isEmpty()) {
            return breezeColor(info);
        }
        if (index >= info.scoops().size()) {
            return 0xF3E5B5;
        }
        int color = info.scoops().get(index) & 0xFFFFFF;
        if (color != 0) {
            return color;
        }
        int flavored = 0; // сколько шариков с начинкой было ниже этого
        for (int i = 0; i < index; i++) {
            if ((info.scoops().get(i) & 0xFFFFFF) == 0) {
                flavored++;
            }
        }
        if (flavored >= info.sources().size()) {
            return 0xF3E5B5;
        }
        return IngredientColors.raw(BuiltInRegistries.ITEM.get(info.sources().get(flavored)));
    }

    /** Цвет по составу блюда или банки (общий для банки и слоя варенья на вафле). */
    static int dishInfoColor(DishInfo info) {
        if (info == null || info.ingredients().isEmpty()) {
            return JAR_DEFAULT_COLOR;
        }
        int doneness = switch (CookStatus.values()[Math.min(info.status(), CookStatus.values().length - 1)]) {
            case RAW -> 20;
            case COOKED -> 100;
            case OVERCOOKED -> 125;
            case BURNT -> 150;
        };
        List<Item> items = new ArrayList<>();
        for (ResourceLocation id : info.ingredients()) {
            Item item = BuiltInRegistries.ITEM.get(id);
            if (!item.getDefaultInstance().is(ModTags.JAM_SUGAR)) {
                items.add(item);
            }
        }
        if (items.isEmpty()) {
            return JAR_DEFAULT_COLOR;
        }
        long r = 0, g = 0, b = 0;
        for (Item item : items) {
            int color = IngredientColors.forDoneness(item, doneness);
            r += (color >> 16) & 0xFF;
            g += (color >> 8) & 0xFF;
            b += color & 0xFF;
        }
        int n = items.size();
        return 0xFF000000 | ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (b / n);
    }

    /**
     * Блок банки: грани содержимого (tintindex 0 в models/block/glass_jar.json) красятся цветом содержимого банки из
     * CellarJarBlockEntity (непрозрачный, альфа 0xFF); стекло и пробка (без tintindex) остаются белыми (-1).
     */
    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> {
            if (tintIndex < 0 || tintIndex >= CellarJarBlock.MAX_JARS || level == null || pos == null) {
                return -1;
            }
            // tintindex = номер банки в блоке: каждая красится цветом своего содержимого
            int rgb = level.getBlockEntity(pos) instanceof CellarJarBlockEntity jar && !jar.getJar(tintIndex).isEmpty()
                    ? jarContentColor(jar.getJar(tintIndex)) : JAR_DEFAULT_COLOR;
            return 0xFF000000 | (rgb & 0xFFFFFF);
        }, ModBlocks.CELLAR_JAR.get());

        // Жидкость в Тазе для соков: вода или сок, окрашенный по ингредиентам (tintindex 0 слоёв жидкости)
        event.register((state, level, pos, tintIndex) -> level != null && pos != null
                ? BasinTint.liquidColor(level, pos) : -1, ModBlocks.JUICE_BASIN.get());

        // Вода ванильного котла: цвет ингредиентов в котле (слой воды модели имеет tintindex 0)
        event.register((state, level, pos, tintIndex) -> level != null && pos != null
                ? CauldronTint.waterColor(level, pos) : -1, net.minecraft.world.level.block.Blocks.WATER_CAULDRON);
    }

    @SubscribeEvent
    public static void registerTooltipComponents(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(BrandTooltipData.class, BrandClientTooltip::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.FIELD_CAULDRON.get(), context -> new FieldCauldronRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.PORT_GRILL.get(), context -> new PortGrillRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.JUICE_BASIN.get(), context -> new JuiceBasinRenderer());
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.BRAND.get(), BrandScreen::new);
        event.register(ModMenus.JUICER.get(), JuicerScreen::new);
    }

    @SubscribeEvent
    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.JAM_BUBBLE.get(), JamBubbleParticle.Provider::new);
    }

    /** Свойство модели «форма нарезки»: cut_food.json выбирает шаблон по CutForm (старые данные мигрируют через кодек). */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.CUT_FOOD.get(), KaleidoscopeCuisine.id("cut_form"),
                (stack, level, entity, seed) -> {
                    CutForm form = stack.get(ModComponents.CUT_FORM.get());
                    return form == null ? 0.0F : form.ordinal();
                }));
    }

    /** Кэш цветов пересчитывается при перезагрузке ресурсов (текстуры могли поменяться). */
    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> IngredientColors.clear());
    }

    /** Индикатор готовности вока Kaleidoscope. */
    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(KaleidoscopeCuisine.id("wok_hud"), PotHud::render);
    }

    private ClientSetup() {}
}
