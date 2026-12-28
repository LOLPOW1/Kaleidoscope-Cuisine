package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.advancement.ModAdvancements;
import com.example.kaleidoscopecuisine.cook.CookMethod;
import com.example.kaleidoscopecuisine.cook.FoodEffects;
import com.example.kaleidoscopecuisine.cook.CookingLore;
import com.example.kaleidoscopecuisine.data.AgedFood;
import com.example.kaleidoscopecuisine.data.CookStatus;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.QualityUtils;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import com.example.kaleidoscopecuisine.block.CellarJarBlock;
import com.example.kaleidoscopecuisine.block.CellarJarBlockEntity;
import com.example.kaleidoscopecuisine.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.example.kaleidoscopecuisine.util.CookeryQualityHelper;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Запечатанная банка с вареньем или консервами. Состав и способ приготовления лежат в DISH_INFO (название и цвет модели),
 * питательность — в стандартном FOOD, а вот эффектов у свежезапечатанной банки НЕТ: они хранятся в AGED_FOOD и выдаются
 * только после выдержки. Время созревания — MATURE_AT (игровое время): банка «зреет» где угодно, без тиков и без загрузки чанков.
 * После еды возвращается та банка, которой пользовались.
 */
public class CannedJarItem extends Item {
    /** Эффекты выдержанной банки: длительность выше на 50%. */
    public static final float AGED_EFFECT_BOOST = 1.5F;
    /** Доплата питательности и насыщения за выдержку (доля от базовых). */
    public static final float AGED_BONUS = 0.5F;
    /** Разброс времени созревания вокруг базового: ±15%. */
    public static final float MATURE_VARIANCE = 0.15F;

    public CannedJarItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        DishInfo info = stack.get(ModComponents.DISH_INFO.get());
        if (info == null || info.ingredients().isEmpty()) {
            return super.getName(stack);
        }
        return DishItem.describe(info);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Component quality = QualityLabels.of(stack); // единая строка уровня; у блюд с мастерством её добавляет TooltipEvents
        if (quality != null) {
            tooltip.add(quality);
        }
        DishInfo info = stack.get(ModComponents.DISH_INFO.get());
        if (info != null) {
            for (ResourceLocation id : info.ingredients()) {
                tooltip.add(Component.literal("• ").append(BuiltInRegistries.ITEM.get(id).getDescription())
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
            tooltip.addAll(CookingLore.describe(info, stack)); // одна фраза о состоянии блюда и по одной об ингредиентах
        }
        Long matureAt = stack.get(ModComponents.MATURE_AT.get());
        Level level = context.level();
        if (isUnsterilized(stack)) {
            tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.jar.unsterilized").withStyle(ChatFormatting.RED));
            tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.jar.unsterilized_hint").withStyle(ChatFormatting.DARK_GRAY));
        }
        if (matureAt != null && level != null) {
            if (isMature(stack, level)) {
                tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.jar.aged").withStyle(ChatFormatting.GREEN));
            } else {
                long minutes = Math.max(1L, (matureAt - level.getGameTime() + 1199L) / 1200L);
                tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.jar.maturing", minutes)
                        .withStyle(ChatFormatting.GOLD));
            }
        }
    }

    /**
     * Shift + ПКМ по блоку ставит банку в мир (погреб): данные банки (содержимое, стерильность, срок выдержки, бренд) переходят
     * блоку и возвращаются в предмет при поломке. Без Shift срабатывает обычная еда.
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        // Shift + ПКМ по уже стоящей банке добавляет ещё одну в тот же блок (до 4, как свечи)
        if (CellarJarBlock.tryStack(level, context.getClickedPos(), player, context.getItemInHand())) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        BlockPlaceContext place = new BlockPlaceContext(context);
        BlockPos pos = place.getClickedPos();
        BlockState state = ModBlocks.CELLAR_JAR.get().defaultBlockState();
        if (!place.canPlace() || !state.canSurvive(level, pos)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof CellarJarBlockEntity cellarJar) {
                cellarJar.setJar(context.getItemInHand().copyWithCount(1));
            }
            level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (!player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Созревшая («Выдержано») банка в руках или инвентаре игрока: достижение «Запасы на зиму». */
    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (!level.isClientSide && level.getGameTime() % 100 == 0 && entity instanceof net.minecraft.server.level.ServerPlayer player
                && stack.has(ModComponents.AGED_FOOD.get()) && isMature(stack, level)) {
            ModAdvancements.award(player, ModAdvancements.WINTER_STOCK);
        }
    }

    /** Созрела ли банка (по игровому времени мира; у банок без метки созревания — нечему созревать). */
    public static boolean isMature(ItemStack stack, Level level) {
        if (isUnsterilized(stack)) {
            return false;
        }
        Long matureAt = stack.get(ModComponents.MATURE_AT.get());
        return matureAt != null && level.getGameTime() >= matureAt;
    }

    /**
     * Съедая банку: базовую питательность даёт оригинальная логика Item (в FOOD нет эффектов), а у созревшей банки сверху
     * выдаются усиленные эффекты и добавка к питательности и насыщению. Награду читаем ДО еды: после неё стек уменьшится.
     */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        AgedFood aged = isMature(stack, level) ? stack.get(ModComponents.AGED_FOOD.get()) : null;
        boolean unsterilized = isUnsterilized(stack);
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (unsterilized && !level.isClientSide) {
            // сырое содержимое: ботулизм
            entity.addEffect(new MobEffectInstance(MobEffects.POISON, 20 * 12, 0));
            entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20 * 15, 0));
        }
        if (aged != null && !level.isClientSide) {
            if (entity instanceof Player player) {
                player.getFoodData().eat(aged.nutrition(), aged.saturation());
            }
            for (FoodProperties.PossibleEffect effect : aged.effects()) {
                if (level.random.nextFloat() < effect.probability()) {
                    entity.addEffect(effect.effect());
                }
            }
        }
        return result;
    }

    /** Что можно положить в банку: любая съедобная вещь (продукты, готовые блюда) и любая нарезка, даже у продукта без FOOD. */
    public static boolean canCan(ItemStack source) {
        return !source.isEmpty() && !source.is(ModItems.CANNED_JAR.get()) && !source.is(ModItems.GLASS_JAR.get())
                && (source.has(DataComponents.FOOD) || IngredientRules.isCut(source));
    }

    /**
     * Еда содержимого. У нарезки продукта без FOOD (лапша и т.п.) берём еду исходного предмета, иначе минимальную:
     * нарезка всегда съедобна как консервы.
     */
    private static FoodProperties foodOf(ItemStack content) {
        FoodProperties food = content.get(DataComponents.FOOD);
        if (food != null) {
            return food;
        }
        FoodProperties source = CutFoodItem.resolve(content).getItem().getDefaultInstance().get(DataComponents.FOOD);
        return source != null ? source : new FoodProperties(1, 0.1F, false, 1.6F, Optional.empty(), List.of());
    }

    /**
     * Запечатывает содержимое в банку консервов. jarUsed — пустая банка, которую вернут после еды; portion — доля питательности
     * и насыщения на одну банку (варенье делится на несколько банок). Банка получает базовую питательность БЕЗ эффектов;
     * усиленные эффекты и добавка (AGED_FOOD) выдаются после выдержки, срок которой считается от игрового времени запечатывания.
     */
    public static ItemStack seal(List<ItemStack> contents, ItemStack jarUsed, CookMethod method, float portion, Level level,
                                 boolean sterilized) {
        int nutrition = 0;
        float saturation = 0.0F;
        boolean canAlwaysEat = false;
        float eatSeconds = 1.6F;
        int status = CookStatus.RAW.ordinal();
        int traits = 0;
        boolean charred = false;
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        List<FoodProperties.PossibleEffect> effects = new ArrayList<>();
        ItemStack qualitySource = ItemStack.EMPTY;

        for (ItemStack content : contents) {
            FoodProperties food = foodOf(content);
            int count = content.getCount();
            nutrition += food.nutrition() * count;
            saturation += food.saturation() * count;
            canAlwaysEat |= food.canAlwaysEat();
            eatSeconds = Math.max(eatSeconds, food.eatSeconds());
            for (FoodProperties.PossibleEffect effect : food.effects()) {
                effects.add(new FoodProperties.PossibleEffect(
                        () -> FoodEffects.scale(effect.effect(), AGED_EFFECT_BOOST), effect.probability()));
            }
            // добавка вкуса блюда (жидкости, жир, мёд варенья) тоже достаётся только созревшей банке
            LiquidFlavor flavor = content.get(ModComponents.LIQUID_FLAVOR.get());
            if (flavor != null) {
                nutrition += flavor.nutrition();
                saturation += flavor.saturation();
                for (MobEffectInstance effect : flavor.effects()) {
                    effects.add(new FoodProperties.PossibleEffect(() -> FoodEffects.scale(effect, AGED_EFFECT_BOOST), 1.0F));
                }
            }
            DishInfo info = content.get(ModComponents.DISH_INFO.get());
            ResourceLocation cutSource = content.get(ModComponents.CUT_SOURCE.get());
            if (info != null) {
                ids.addAll(info.ingredients());
                status = Math.max(status, info.status());
                traits |= info.traits();
                charred |= info.charred();
            } else if (cutSource != null) {
                ids.add(cutSource);
            } else {
                ids.add(BuiltInRegistries.ITEM.getKey(content.getItem()));
                status = Math.max(status, CookStatus.COOKED.ordinal());
            }
            if (qualitySource.isEmpty() && CookeryQualityHelper.hasQuality(content)) {
                qualitySource = content;
            }
        }
        if (ids.isEmpty()) {
            return ItemStack.EMPTY;
        }

        int baseNutrition = Math.max(1, Math.round(nutrition * portion));
        float baseSaturation = saturation * portion;
        ItemStack jar = new ItemStack(ModItems.CANNED_JAR.get());
        jar.set(ModComponents.DISH_INFO.get(), new DishInfo(List.copyOf(ids), status, charred, method, traits));
        // свежая банка: только питательность, эффектов нет
        jar.set(DataComponents.FOOD, new FoodProperties(baseNutrition, baseSaturation, canAlwaysEat, eatSeconds,
                Optional.of(jarUsed.copyWithCount(1)), List.of()));
        jar.set(ModComponents.AGED_FOOD.get(), new AgedFood(List.copyOf(effects),
                Math.max(1, Math.round(baseNutrition * AGED_BONUS)), baseSaturation * AGED_BONUS));
        if (!qualitySource.isEmpty()) {
            CookeryQualityHelper.setQuality(jar, CookeryQualityHelper.getQuality(qualitySource));
            copy(qualitySource, jar, ModComponents.TECHNIQUE.get());
        }
        if (sterilized) {
            sterilize(jar, level); // горячее варенье из горшка уже обработано: сразу стерильно и начинает выдерживаться
        } else {
            jar.set(ModComponents.STERILIZED.get(), false); // запечатано вручную: сырое содержимое, нужна стерилизация в горшке
        }
        return jar;
    }

    /**
     * Стерилизует банку (30 секунд в кипящем горшке или горячее варенье): снимает опасность и запускает выдержку. Срок
     * созревания: базовая длительность ±15%, момент фиксируется по игровому времени (идёт в любом контейнере).
     */
    public static void sterilize(ItemStack jar, Level level) {
        float variance = 1.0F + (level.random.nextFloat() * 2.0F - 1.0F) * MATURE_VARIANCE;
        long ticks = Math.round(CuisineConfig.JAR_MATURE_TICKS.get() * variance);
        jar.set(ModComponents.STERILIZED.get(), true);
        jar.set(ModComponents.MATURE_AT.get(), level.getGameTime() + ticks);
    }

    /** Опасна ли банка: запечатана вручную и ещё не стерилизована (у банок без метки, из старых версий, опасности нет). */
    public static boolean isUnsterilized(ItemStack jar) {
        Boolean sterilized = jar.get(ModComponents.STERILIZED.get());
        return sterilized != null && !sterilized;
    }

    private static <T> void copy(ItemStack from, ItemStack to, DataComponentType<T> type) {
        T value = from.get(type);
        if (value != null) {
            to.set(type, value);
        }
    }
}
