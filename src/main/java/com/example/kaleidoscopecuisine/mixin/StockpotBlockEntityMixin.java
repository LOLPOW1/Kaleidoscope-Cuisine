package com.example.kaleidoscopecuisine.mixin;

import com.example.kaleidoscopecuisine.advancement.ModAdvancements;
import com.example.kaleidoscopecuisine.cook.AdditiveBudget;
import com.example.kaleidoscopecuisine.cook.ChefSkill;
import com.example.kaleidoscopecuisine.item.SauceFactory;
import com.example.kaleidoscopecuisine.cook.DrinkDetector;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.example.kaleidoscopecuisine.cook.CookMethod;
import com.example.kaleidoscopecuisine.cook.CookScoring;
import com.example.kaleidoscopecuisine.cook.Effort;
import com.example.kaleidoscopecuisine.cook.CookingModel;
import com.example.kaleidoscopecuisine.cook.DishCaps;
import com.example.kaleidoscopecuisine.cook.SlotCooking;
import com.example.kaleidoscopecuisine.cook.CustomDish;
import com.example.kaleidoscopecuisine.cook.DishTraits;
import com.example.kaleidoscopecuisine.cook.FoodEffects;
import com.example.kaleidoscopecuisine.cook.Liquid;
import com.example.kaleidoscopecuisine.cook.LiquidEntry;
import com.example.kaleidoscopecuisine.cook.QualityWarmth;
import com.example.kaleidoscopecuisine.cook.Seasoning;
import com.example.kaleidoscopecuisine.cook.StuffyFuns;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.cook.LiquidFlavors;
import com.example.kaleidoscopecuisine.cook.LiquidKind;
import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.data.MixedInfo;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.item.CannedJarItem;
import com.example.kaleidoscopecuisine.item.CutFoodItem;
import com.example.kaleidoscopecuisine.item.SauceBottleItem;
import com.example.kaleidoscopecuisine.particle.JamBubbleOptions;
import com.example.kaleidoscopecuisine.modifier.IngredientModifiers;
import com.example.kaleidoscopecuisine.naming.Naming;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import com.example.kaleidoscopecuisine.util.SeasoningVessel;
import com.example.kaleidoscopecuisine.util.SafeNbt;
import com.example.kaleidoscopecuisine.util.StockpotData;
import com.example.kaleidoscopecuisine.util.WokFilter;
import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IStockpot;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.FlexStockpotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.StockpotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.StockpotVisuals;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.serializer.StockpotRecipeSerializer;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.soupbase.SoupBaseManager;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModSoupBases;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModSounds;
import com.github.ysbbbbbb.kaleidoscopecookery.init.registry.FoodBiteRegistry;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/**
 * Горшок для варки Kaleidoscope (StockpotBlockEntity) с нашей системой готовки.
 *
 * Варка идёт в процентах готовности (только на сервере; клиент знает ступень). Начинается, как в оригинале, когда
 * продукты положены и горшок накрыт крышкой, но дальше идёт и с открытой крышкой: под крышкой вода выкипает медленнее,
 * без неё быстрее. Вода выкипает слоями; пустой горшок подгорает. Индикатор готовности виден только при открытой крышке.
 * Блюдо снимается подходящей ёмкостью в любой момент после минимальной готовности; без рецепта получается своё блюдо
 * (текстура — по преобладающей категории продуктов), сгоревшее блюдо — обугленное своё (не «тёмная кулинария»).
 */
@Mixin(StockpotBlockEntity.class)
public abstract class StockpotBlockEntityMixin implements StockpotData, SeasoningVessel {
    /** Процент готовности, при котором ПОЛНЫЙ горшок высох бы при скорости выкипания 1. */
    @Unique private static final float DRY_AT_UNITS = 110.0F;
    /** Сколько тиков пустой горшок терпит до подгорания. */
    @Unique private static final int DRY_GRACE_TICKS = 60;
    /** Стерилизация банок: 30 секунд, не больше 2 банок за раз. */
    @Unique private static final int STERILIZE_TICKS = 30 * 20;
    @Unique private static final int STERILIZE_MAX_JARS = 2;
    /**
     * Демиглас: мясо + овощи в воде сначала варятся в обычный суп. Если суп не черпать и дальше уваривать, то через 7 реальных
     * минут он превращается в демиглас, а к 28 минутам сила соуса достигает максимума.
     */
    @Unique private static final int DEMI_MIN_TICKS = 7 * 60 * 20;
    @Unique private static final int DEMI_MAX_TICKS = 28 * 60 * 20;
    @Unique private static final int DEMI_BOTTLES = 2;
    /** Скорость варки без крышки относительно варки под крышкой (в 2 раза дольше). */
    @Unique private static final float UNCOVERED_RATE = 0.5F;
    /** Добавка варенью за каждую бутылку мёда. */
    @Unique private static final int JAM_HONEY_NUTRITION = 2;
    @Unique private static final float JAM_HONEY_SATURATION = 0.6F;

    @Shadow private NonNullList<ItemStack> inputs;
    @Shadow private ResourceLocation recipeId;
    @Shadow private ResourceLocation soupBaseId;
    @Shadow private ItemStack result;
    @Shadow private int status;
    @Shadow private int currentTick;
    @Shadow private int takeoutCount;
    @Shadow public StockpotVisuals visuals;
    @Shadow public Entity renderEntity;

    @Shadow protected abstract void spawnParticleWithLid(Level level);

    @Shadow protected abstract void spawnParticleWithoutLid(Level level);

    @Shadow protected abstract Either<RecipeHolder<StockpotRecipe>, RecipeHolder<FlexStockpotRecipe>> getRecipeById(Level level, ResourceLocation id);

    @Unique private float kcuisine$progress;
    /** Готовность каждого ингредиента отдельно; kcuisine$progress — их среднее (общая стадия блюда). */
    @Unique private final SlotCooking kcuisine$slots = new SlotCooking();
    /** Штраф питательности за пережаренный ингредиент в домашнем горшке: 2.5 голода (5 очков еды). */
    @Unique private static final float OVERCOOK_HUNGER_LOSS = 2.5F;
    /** Разбавление: полный горшок даёт 3 порции, но каждая беднее на 2.5 голода. */
    @Unique private static final int FULL_POT_PORTIONS = 2;
    @Unique private static final float DILUTION_HUNGER_LOSS = 2.5F;
    /** Нижний (последний) слой воды выкипает за 20 секунд. */
    @Unique private static final float LAST_LAYER_TICKS = 20 * 20.0F;    @Unique private int kcuisine$stage;
    @Unique private int kcuisine$lastStage;
    @Unique private int kcuisine$baseTicks = 800;
    @Unique private float kcuisine$cutRate = 1.0F;
    /** Слои воды; -1 = полный горшок (варка ещё не начиналась). */
    @Unique private int kcuisine$water = -1;
    /** Полный объём (слоёв), зафиксированный при наливе/старте: клиент не читает конфиг, у него могут быть другие значения. */
    @Unique private int kcuisine$maxWater = 5;
    @Unique private float kcuisine$evap;
    @Unique private int kcuisine$dry;
    @Unique private int kcuisine$scorch;
    @Unique private boolean kcuisine$custom;
    @Unique private boolean kcuisine$burnt;
    /** Варенье: 3 сахара + 1 мёд + до 3 ингредиентов. Режим выбирается при старте варки; на клиент не передаётся. */
    @Unique private boolean kcuisine$jam;
    /** Сколько банок уже набрано из этого горшка варенья (лимит stockpot.maxJamJarsPerPot); только сервер. */
    @Unique private int kcuisine$jars;
    /** Сколько тиков осталось остатку варенья в горшке после выдачи первой банки (-1 = таймер не идёт); не успел забрать, и оно подгорит. */
    @Unique private int kcuisine$jamLeftover = -1;
    /** Время на то, чтобы забрать остаток варенья: 100 тиков (5 секунд). */
    @Unique private static final int JAM_LEFTOVER_TICKS = 100;
    /** Стерилизация банок: 1-2 запечатанные банки кипят в воде 30 секунд. Только сервер. */
    @Unique private boolean kcuisine$sterilize;
    /** Банки уже стерилизованы и ждут, пока их заберут. */
    @Unique private boolean kcuisine$sterilized;
    /** Вода + мясо + овощи: суп можно уварить в демиглас (7-28 минут без черпания; чем дольше, тем сильнее соус). Только сервер. */
    @Unique private boolean kcuisine$demi;
    /** Тики готовки специальных режимов (стерилизация, увар демигласа). */
    @Unique private int kcuisine$ticks;
    /** Налитые пользовательские жидкости (слои): вкус, цвет и насыщенность блюда; они не выкипают. */
    @Unique private List<LiquidEntry> kcuisine$liquids;
    /** Нарезка (cut_food), временно заменённая исходным продуктом на время подбора рецепта. */
    @Unique private ItemStack[] kcuisine$swapped;

    // ------------------------------------------------------------ StockpotData

    /** Ингредиенты, приготовленные наполовину и больше, достать нельзя: только довести блюдо и подать его. */
    @Inject(method = "removeIngredient", at = @At("HEAD"), cancellable = true)
    private void kcuisine$lockHalfCooked(Level level, LivingEntity user, CallbackInfoReturnable<Boolean> cir) {
        if (this.kcuisine$slots.halfCooked(this.inputs)) {
            if (user instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.cooking.locked"), true);
            }
            cir.setReturnValue(false);
        }

    /**
     * Достать ингредиент можно и во время готовки, пока он не приготовлен наполовину (раньше оригинал принимал только
     * стадию закладки, и клик молча ничего не делал). На время вызова оригинальной логики статус становится
     * «закладка ингредиентов», потом возвращается: так сохраняются проверка тары, ожог от огня и достижения.
     */
    }
    @Inject(method = "removeIngredient", at = @At("HEAD"), cancellable = true)
    private void kcuisine$takeBackWhileCooking(Level level, LivingEntity user, CallbackInfoReturnable<Boolean> cir) {
        if (this.status != IStockpot.COOKING && !this.kcuisine$jam || this.kcuisine$inputsEmpty()
                || this.kcuisine$slots.halfCooked(this.inputs)) {
            return; // не готовка (или режим соуса, варенья), либо наполовину приготовлено (блокирует kcuisine$lockHalfCooked)
        }
        int index = -1;
        for (int i = this.inputs.size() - 1; i >= 0; i--) {
            if (!this.inputs.get(i).isEmpty()) {
                index = i;
                break;
            }
        }
        this.status = IStockpot.PUT_INGREDIENT;
        boolean removed = this.kcuisine$self().removeIngredient(level, user);
        if (removed && index >= 0 && this.inputs.get(index).isEmpty()) {
            this.kcuisine$slots.set(index, 0.0F); // у пустого слота нет прогресса и защиты томления
        }
        this.status = removed && this.kcuisine$inputsEmpty() ? IStockpot.PUT_INGREDIENT : IStockpot.COOKING;
        cir.setReturnValue(removed);
    }

    /**
     * Возврат ингредиента игроку: сначала в уже лежащие стопки того же предмета, а не в пустую руку или пустой слот
     * (ItemHandlerHelper.giveItemToPlayer складывает в существующие стопки, остаток уходит в свободные слоты).
     */
    @Redirect(method = "removeIngredient", at = @At(value = "INVOKE",
            target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/util/ItemUtils;getItemToLivingEntity(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private void kcuisine$mergeIntoInventory(LivingEntity user, ItemStack stack) {
        if (user instanceof Player player) {
            ItemHandlerHelper.giveItemToPlayer(player, stack);
        } else {
            ItemUtils.getItemToLivingEntity(user, stack);
        }
    }

    @Override
    public boolean kcuisine$isJam() {
        return this.kcuisine$jam;
    }

    @Override
    public int kcuisine$getSlotProgress(int slot) {
        return this.status == IStockpot.COOKING ? Math.round(this.kcuisine$slots.get(slot)) : 0;
    }

    @Override
    public int kcuisine$getStage() {
        return this.status == IStockpot.COOKING || this.status == IStockpot.FINISHED ? this.kcuisine$stage : 0;
    }

    @Override
    public boolean kcuisine$isCooking() {
        return this.status == IStockpot.COOKING;
    }

    @Override
    public boolean kcuisine$isBurnt() {
        return this.status == IStockpot.FINISHED && this.kcuisine$burnt;
    }

    @Override
    public float kcuisine$getWaterFraction() {
        boolean filling = this.status == IStockpot.COOKING || this.status == IStockpot.PUT_INGREDIENT;
        if (!filling || !this.kcuisine$isWaterBase() || this.kcuisine$water < 0) {
            return 1.0F;
        }
        return Mth.clamp(this.kcuisine$volume() / (float) Math.max(1, this.kcuisine$maxWater), 0.0F, 1.0F);
    }

    @Override
    public int kcuisine$getWaterLayers() {
        if ((this.status == IStockpot.COOKING || this.status == IStockpot.PUT_INGREDIENT) && this.kcuisine$water >= 0) {
            return this.kcuisine$water;
        }
        return Math.max(0, this.kcuisine$maxWater - this.kcuisine$liquids().size());
    }

    @Override
    public List<LiquidEntry> kcuisine$getLiquids() {
        return Collections.unmodifiableList(this.kcuisine$liquids());
    }

    // ------------------------------------------------------------ подбор рецепта и старт варки

    /** Нарезка (cut_food) на время подбора рецепта становится исходным продуктом: рецепты Kaleidoscope видят оригиналы. */
    @Inject(method = "setRecipe", at = @At("HEAD"))
    private void kcuisine$beforeSetRecipe(Level level, CallbackInfo ci) {
        this.kcuisine$custom = false;
        this.kcuisine$jam = false;
        this.kcuisine$swapped = null;
        for (int i = 0; i < this.inputs.size(); i++) {
            ItemStack stack = this.inputs.get(i);
            if (stack.is(ModItems.CUT_FOOD.get())) {
                if (this.kcuisine$swapped == null) {
                    this.kcuisine$swapped = new ItemStack[this.inputs.size()];
                }
                this.kcuisine$swapped[i] = stack;
                this.inputs.set(i, CutFoodItem.resolve(stack));
            }
        }
        // варенье определяем по составу (сахар в слотах, мёд в слотах ИЛИ налит в жидкость) до любых рецептов Kaleidoscope
        boolean enabled = CuisineConfig.STOCKPOT_ENABLED.get();
        this.kcuisine$jam = enabled && this.kcuisine$isJamSet();
        this.kcuisine$sterilize = enabled && !this.kcuisine$jam && this.kcuisine$isSterilizeSet();
        this.kcuisine$demi = enabled && !this.kcuisine$jam && !this.kcuisine$sterilize && this.kcuisine$isDemiSet();
        this.kcuisine$sterilized = false;
        this.kcuisine$ticks = 0;
    }

    /** Нет рецепта: вместо «подозрительного рагу» варим своё блюдо. */
    @Inject(method = "applySuspiciousRecipe", at = @At("HEAD"), cancellable = true)
    private void kcuisine$customInsteadOfSuspicious(CallbackInfo ci) {
        if (!CuisineConfig.STOCKPOT_ENABLED.get()) {
            return;
        }
        this.kcuisine$markCustom();
        ci.cancel();
    }

    /** Своё блюдо вместо рецепта Kaleidoscope: заглушка, настоящее блюдо собирается при выдаче. */
    @Unique
    private void kcuisine$markCustom() {
        this.kcuisine$custom = true;
        this.recipeId = StockpotRecipeSerializer.EMPTY_ID;
        this.visuals = StockpotVisuals.DEFAULT;
        this.result = new ItemStack(ModItems.DISH.get());
        this.currentTick = StockpotRecipeSerializer.DEFAULT_TIME;
        this.takeoutCount = 1;
    }

    /**
     * Режим варенья: своё блюдо вместо любого найденного рецепта Kaleidoscope (в том числе «подозрительного рагу»).
     * 2 банки + по банке за каждый добавленный ингредиент (до 5); забирается только в стеклянную банку.
     */
    @Unique
    private void kcuisine$applyJam() {
        this.kcuisine$custom = true;
        this.recipeId = StockpotRecipeSerializer.EMPTY_ID;
        this.visuals = StockpotVisuals.DEFAULT;
        this.result = new ItemStack(ModItems.DISH.get());
        this.currentTick = StockpotRecipeSerializer.DEFAULT_TIME;
        this.takeoutCount = Mth.clamp(2 + this.kcuisine$jamExtras(), 2, 5);
    }

    /** Возвращаем нарезку на место и запускаем нашу модель варки (статус COOKING оригинал выставит сразу после). */
    @Inject(method = "setRecipe", at = @At("RETURN"))
    private void kcuisine$afterSetRecipe(Level level, CallbackInfo ci) {
        if (this.kcuisine$swapped != null) {
            for (int i = 0; i < this.kcuisine$swapped.length && i < this.inputs.size(); i++) {
                if (this.kcuisine$swapped[i] != null) {
                    this.inputs.set(i, this.kcuisine$swapped[i]);
                }
            }
            this.kcuisine$swapped = null;
        }
        if (!CuisineConfig.STOCKPOT_ENABLED.get()) {
            return;
        }
        if (this.kcuisine$jam) {
            this.kcuisine$applyJam();
        } else if (this.kcuisine$sterilize) {
            this.kcuisine$applySterilizeMode();
        }
        // время рецепта Kaleidoscope = относительная скорость блюда
        int recipeTime = this.kcuisine$custom ? StockpotRecipeSerializer.DEFAULT_TIME : this.currentTick;
        float timeFactor = Mth.clamp(recipeTime / (float) StockpotRecipeSerializer.DEFAULT_TIME, 0.5F, 3.0F);
        this.kcuisine$baseTicks = Math.max(200, Math.round((CuisineConfig.STOCKPOT_COOK_SECONDS.get() + CookingModel.extraSeconds(true)) * 20 * timeFactor));
        if (this.kcuisine$jam) {
            // каждая бутылка мёда сверх первой удлиняет варку варенья
            float extraHoney = Math.max(0, this.kcuisine$honeyBottles() - 1);
            this.kcuisine$baseTicks = Math.round(this.kcuisine$baseTicks
                    * (1.0F + CuisineConfig.STOCKPOT_JAM_HONEY_TIME_PERCENT.get() / 100.0F * extraHoney));
        }
        this.kcuisine$baseTicks += CookingModel.STATION_EXTRA_TICKS; // +8 секунд к любому рецепту горшка
        this.kcuisine$cutRate = 1.0F; // скорость нарезки и типа продукта учитывается по слотам (SlotCooking.speed)
        this.kcuisine$slots.clear();
        if (this.kcuisine$sterilize) {
            // фиксированное время, нарезка на него не влияет
            this.kcuisine$cutRate = 1.0F;
            this.kcuisine$baseTicks = STERILIZE_TICKS;
        }
        this.kcuisine$progress = 0.0F;
        this.kcuisine$stage = CookingModel.STAGE_RAW;
        this.kcuisine$lastStage = CookingModel.STAGE_RAW;
        // налитые жидкости занимают объём вместо воды
        this.kcuisine$maxWater = CuisineConfig.STOCKPOT_WATER_LAYERS.get();
        // воды столько, сколько налили (до старта «-1» = полный горшок), минус место под другие жидкости
        int room = Math.max(0, this.kcuisine$maxWater - this.kcuisine$liquids().size());
        this.kcuisine$water = this.kcuisine$water >= 0 ? Math.min(this.kcuisine$water, room) : room;
        this.kcuisine$evap = 0.0F;
        this.kcuisine$dry = 0;
        this.kcuisine$scorch = 0;
        this.kcuisine$burnt = false;
        this.currentTick = -1; // оригинальный таймер не используется
    }

    // ------------------------------------------------------------ приправы во время готовки (SeasoningVessel)

    /** Приправы, добавленные в горшок за эту варку (соусы, специи, рубленая зелень), переносятся в блюдо при выдаче. */
    @Unique private final Seasoning kcuisine$seasoning = new Seasoning();

    @Override
    public Seasoning kcuisine$seasoning() {
        return this.kcuisine$seasoning;
    }

    @Override
    public boolean kcuisine$canSeasonNow() {
        return this.status == IStockpot.COOKING && !this.kcuisine$jam && !this.kcuisine$sterilize && !this.kcuisine$demi && !this.kcuisine$inputsEmpty();
    }

    @Override
    public float kcuisine$cookProgress() {
        return this.kcuisine$slots.average(this.inputs);
    }

    @Override
    public boolean kcuisine$isSweetDish() {
        return this.kcuisine$jam || IngredientRules.isSweet(this.inputs);
    }

    @Override
    public boolean kcuisine$hasSeasoning() {
        return this.kcuisine$seasoning.countsAsEffort();
    }

    @Override
    public void kcuisine$seasoningChanged() {
        this.kcuisine$self().setChanged();
        this.kcuisine$self().refresh();
    }

    // ------------------------------------------------------------ тик

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void kcuisine$tick(Level level, CallbackInfo ci) {
        if (!CuisineConfig.STOCKPOT_ENABLED.get()) {
            return;
        }
        if (this.status == IStockpot.PUT_SOUP_BASE || this.status == IStockpot.PUT_INGREDIENT) {
            // остатки прошлой варки (после выдачи последней порции и т.п.); налитые жидкости до старта варки сохраняются
            boolean keepFill = this.status == IStockpot.PUT_INGREDIENT;
            if (this.kcuisine$dirty(keepFill)) {
                this.kcuisine$resetState(keepFill);
            }
            if (this.status == IStockpot.PUT_INGREDIENT && CuisineConfig.INSTANT_COOK_START.get()
                    && !this.kcuisine$self().hasLid() && this.kcuisine$self().hasHeatSource(level)
                    && level.getGameTime() % 5 == 0 && !this.kcuisine$inputsEmpty()) {
                // instantCookStart: варка начинается, как только в горшке над огнём лежит продукт, и без крышки
                this.kcuisine$self().setRecipe(level);
                this.status = IStockpot.COOKING;
                this.kcuisine$self().refresh();
                return;
            }
            return; // дальше — оригинальная логика (старт варки под крышкой)
        }
        if (this.status == IStockpot.FINISHED && this.kcuisine$jam && this.kcuisine$jamLeftover >= 0) {
            // остаток варенья после первой банки: не забрали за 5 секунд, и оно подгорает (угольный остаток, дым и шипение)
            if (this.kcuisine$jamLeftover <= 40 && this.kcuisine$jamLeftover % 8 == 0) {
                this.kcuisine$smoke(level); // за 2 секунды до подгорания дымок предупреждает
            }
            if (--this.kcuisine$jamLeftover < 0) {
                this.kcuisine$burn(level);
                this.kcuisine$self().refresh();
            }
            return;
        }
        if (this.status == IStockpot.FINISHED) {
            // сгоревшее блюдо дымит сразу и до тех пор, пока его не заберут
            if (this.kcuisine$burnt && level.getGameTime() % 4 == 0) {
                this.kcuisine$smoke(level);
            }
            return;
        }
        if (this.status != IStockpot.COOKING) {
            return;
        }
        ci.cancel(); // оригинальный таймер варки не выполняем
        this.kcuisine$tickCooking(level);
    }

    @Unique
    private void kcuisine$tickCooking(Level level) {
        StockpotBlockEntity self = this.kcuisine$self();
        if (this.kcuisine$inputsEmpty()) {
            // нерабочее состояние (варка без продуктов): сброс горшка
            this.status = IStockpot.PUT_SOUP_BASE;
            this.soupBaseId = ModSoupBases.WATER;
            this.recipeId = StockpotRecipeSerializer.EMPTY_ID;
            this.result = ItemStack.EMPTY;
            this.currentTick = -1;
            this.kcuisine$resetState(false);
            self.refresh();
            return;
        }
        if (!self.hasHeatSource(level)) {
            return; // без огня варка стоит
        }
        boolean lid = self.hasLid();
        long time = level.getGameTime();
        if (time % 15 == 0) {
            BlockPos pos = self.getBlockPos();
            float volume = lid ? 0.075F : 0.2F;
            float pitch = lid ? 0.1F + level.random.nextFloat() * 0.05F : 1.0F + level.random.nextFloat() * 0.1F;
            level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    ModSounds.BLOCK_STOCKPOT.get(), SoundSource.BLOCKS, volume, pitch);
        }
        if (lid) {
            this.spawnParticleWithLid(level);
        } else {
            this.spawnParticleWithoutLid(level);
        }

        if (this.kcuisine$jam && !lid && time % 3 == 0 && level instanceof ServerLevel serverLevel) {
            this.kcuisine$spawnJamBubbles(serverLevel);
        }

        if (this.kcuisine$sterilize) {
            this.kcuisine$tickSterilize(level);
            return;
        }

        // без крышки варка идёт вдвое дольше (пар уходит, жидкость греется хуже); вода при этом тоже выкипает медленнее
        float rate = 100.0F / this.kcuisine$baseTicks * (lid ? 1.0F : UNCOVERED_RATE);
        boolean waterBase = this.kcuisine$isWaterBase();
        boolean dryNow = waterBase && this.kcuisine$isDry();
        this.kcuisine$slots.advance(this.inputs, rate * (dryNow ? 1.6F : 1.0F));
        if (this.kcuisine$demi) {
            this.kcuisine$slots.limit(100.0F);
        }
        this.kcuisine$progress = this.kcuisine$slots.average(this.inputs);
        if (this.kcuisine$demi) {
            // суп из мяса и овощей не пригорает от времени (только от пустого горшка): готовность упирается в 100%,
            // дальше он уваривается; через DEMI_MIN_TICKS это уже демиглас
            this.kcuisine$ticks++;
            if (this.kcuisine$ticks == DEMI_MIN_TICKS) {
                this.kcuisine$demiReadyCue(level);
            }
        }

        if (waterBase) {
            int max = this.kcuisine$maxWater;
            if (this.kcuisine$water < 0) {
                this.kcuisine$water = Math.max(0, max - this.kcuisine$liquids().size());
            }
            this.kcuisine$water = Math.min(this.kcuisine$water, max);
            if (this.kcuisine$water > 0) {
                float factor = (lid ? CuisineConfig.STOCKPOT_CLOSED_EVAPORATION : CuisineConfig.STOCKPOT_OPEN_EVAPORATION).get().floatValue();
                // интервал выкипания слоя в тиках (расчётный) + прибавка; evap — доля текущего слоя 0..1
                // уваривающийся суп кипит медленно, рассчитано на DEMI_MIN_TICKS: воду нужно подливать, но не каждые 10 секунд
                float evapRate = this.kcuisine$demi ? 100.0F / DEMI_MIN_TICKS : rate;
                float layerTicks = (DRY_AT_UNITS / max) / (evapRate * factor)
                        + CuisineConfig.STOCKPOT_EVAPORATION_EXTRA_SECONDS.get() * 20.0F;
                if (this.kcuisine$water == 1) {
                    layerTicks = LAST_LAYER_TICKS; // последний слой воды выкипает за 20 секунд, дальше горшок пустой
                }
                this.kcuisine$evap += 1.0F / layerTicks;
                boolean changed = false;
                while (this.kcuisine$evap >= 1.0F && this.kcuisine$water > 0) {
                    this.kcuisine$evap -= 1.0F;
                    this.kcuisine$water--;
                    changed = true;
                }
                if (changed) {
                    level.playSound(null, self.getBlockPos(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 1.4F);
                    self.refresh(); // клиент перерисует уровень воды
                }
            }
            if (this.kcuisine$isDry()) {
                this.kcuisine$evap = 0.0F;
                this.kcuisine$dry++;
                this.kcuisine$scorch++;
                if (this.kcuisine$dry == 1) {
                    this.kcuisine$smoke(level);
                }
                if (this.kcuisine$dry >= DRY_GRACE_TICKS) {
                    this.kcuisine$burn(level); // выкипело досуха — подгорело
                    return;
                }
            } else {
                this.kcuisine$dry = 0;
            }
        }

        if (!this.kcuisine$demi && this.kcuisine$slots.penaltyFor(this.inputs, false, this.kcuisine$seasoning.burnForgiveness(SlotCooking.filled(this.inputs))).ruined()) {
            this.kcuisine$burn(level);
            return;
        }
        if (time % 10 == 0) {
            this.kcuisine$updateDoneness();
            self.refresh(); // цвет нарезки в горшке и индикаторы готовности по слотам у прицела
        }
        int stage = CookingModel.stage(this.kcuisine$progress);
        if (stage != this.kcuisine$lastStage) {
            this.kcuisine$lastStage = stage;
            this.kcuisine$stage = stage;
            if (stage == CookingModel.STAGE_PERFECT) {
                level.playSound(null, self.getBlockPos(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.0F, 1.6F);
            } else if (stage == CookingModel.STAGE_OVER) {
                level.playSound(null, self.getBlockPos(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0F, 0.6F);
            }
            self.refresh();
        }
        // «индикаторы» в мире: видны только когда крышка снята
        if (!lid && time % 10 == 0 && level instanceof ServerLevel serverLevel) {
            BlockPos pos = self.getBlockPos();
            double x = pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.5;
            double z = pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.5;
            double y = pos.getY() + 0.5;
            if (stage == CookingModel.STAGE_PERFECT) {
                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 1, 0.1, 0.1, 0.1, 0.0);
            } else if (stage == CookingModel.STAGE_OVER) {
                serverLevel.sendParticles(ParticleTypes.SMOKE, x, y, z, 2, 0.1, 0.05, 0.1, 0.02);
            }
        }
    }

    /** Окраска нарезки в горшке по готовности (ступенями по 4%); true = что-то изменилось. */
    @Unique
    private boolean kcuisine$updateDoneness() {
        boolean changed = false;
        for (int i = 0; i < this.inputs.size(); i++) {
            ItemStack stack = this.inputs.get(i);
            int doneness = Math.round(this.kcuisine$slots.get(i) / 4.0F) * 4;
            if (stack.is(ModItems.CUT_FOOD.get())) {
                Integer current = stack.get(ModComponents.DONENESS.get());
                if (current == null || current != doneness) {
                    stack.set(ModComponents.DONENESS.get(), doneness);
                    changed = true;
                }
            }
        }
        return changed;
    }

    // ------------------------------------------------------------ сгорание

    /** Сгорание (перегрев или выкипание): сразу готовое обугленное блюдо, которое можно забрать миской, и дым без ожидания. */
    @Unique
    private void kcuisine$burn(Level level) {
        StockpotBlockEntity self = this.kcuisine$self();
        this.kcuisine$slots.fill(CookingModel.BURN_AT);
        this.kcuisine$progress = Math.max(this.kcuisine$progress, CookingModel.BURN_AT);
        this.kcuisine$stage = CookingModel.STAGE_BURNT;
        this.kcuisine$updateDoneness();
        this.kcuisine$custom = true;
        this.kcuisine$jam = false;
        this.kcuisine$jamLeftover = -1;
        this.recipeId = StockpotRecipeSerializer.EMPTY_ID;
        this.visuals = StockpotVisuals.DEFAULT;
        this.takeoutCount = 1;
        this.kcuisine$burnt = true;
        this.kcuisine$finalize(level, true);
        level.playSound(null, self.getBlockPos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.6F);
        this.kcuisine$smoke(level);
    }

    @Unique
    private void kcuisine$smoke(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            BlockPos pos = this.kcuisine$self().getBlockPos();
            serverLevel.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    10, 0.1, 0.0, 0.1, 0.05);
        }
    }

    // ------------------------------------------------------------ вода и жидкости

    /**
     * Налив в горшок с водяной основой при снятой крышке в любой момент: до закладки, при любых ингредиентах и на любой
     * стадии варки. Вода (бутылка = слой, ведро = полный горшок) доливается как раньше; любые другие жидкости (мёд, соки
     * соковыжималки, напитки «Бриза», бульоны, молоко, масло и всё из data map liquid) идут в тот же конвейер, что и в воке:
     * слои меняют цвет и вкус блюда, а эффекты и питательность жидкости переходят в блюдо. Предел один: число слоёв горшка.
     */
    @Inject(method = "addSoupBase", at = @At("HEAD"), cancellable = true)
    private void kcuisine$pourIntoPot(Level level, LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!CuisineConfig.STOCKPOT_ENABLED.get() || stack.isEmpty()
                || (this.status != IStockpot.COOKING && this.status != IStockpot.PUT_INGREDIENT)
                || !this.kcuisine$isWaterBase() || this.kcuisine$self().hasLid()) {
            return;
        }
        boolean bucket = stack.is(ModTags.WATER_BUCKETS);
        Liquid liquid = bucket ? null : Liquid.fromStack(stack);
        if (!bucket && liquid == null) {
            return;
        }
        cir.setReturnValue(true); // клик обработан в любом случае
        int max = this.status == IStockpot.COOKING ? this.kcuisine$maxWater : CuisineConfig.STOCKPOT_WATER_LAYERS.get();
        this.kcuisine$maxWater = max;
        boolean pouredWater = bucket || liquid.kind() == LiquidKind.WATER;
        int layers = bucket ? max : liquid.data().layers();
        if (pouredWater) {
            // воды помещается до полного объёма за вычетом налитых жидкостей; до старта варки вода и так полная
            int capacity = max - this.kcuisine$liquids().size();
            int current = this.kcuisine$water < 0 ? capacity : this.kcuisine$water;
            if (current >= capacity) {
                this.kcuisine$notify(user, "message.kaleidoscope_cuisine.pot.liquid_full");
                return;
            }
            this.kcuisine$water = Math.min(capacity, current + layers);
            this.kcuisine$dry = 0;
        } else {
            int cap = max; // любые жидкости наполняют горшок до полных слоёв (по умолчанию 5), вода для этого не нужна
            List<LiquidEntry> liquids = this.kcuisine$liquids();
            if (liquids.size() + layers > cap) {
                this.kcuisine$notify(user, "message.kaleidoscope_cuisine.pot.liquid_full");
                return;
            }
            for (int i = 0; i < layers; i++) {
                liquids.add(LiquidEntry.of(liquid));
            }
            if (this.kcuisine$water >= 0) {
                // жидкость занимает место воды: общий объём не превышает максимума (до и во время варки)
                this.kcuisine$water = Math.max(0, Math.min(this.kcuisine$water, max - liquids.size()));
                this.kcuisine$dry = 0;
            }
        }
        // пустую тару определяем ДО shrink: у опустевшего стека getItem() — воздух
        ItemStack container = kcuisine$containerOf(stack, bucket);
        if (!(user instanceof Player player && player.getAbilities().instabuild)) {
            stack.shrink(1);
            if (!container.isEmpty()) {
                ItemUtils.getItemToLivingEntity(user, container);
            }
        }
        level.playSound(null, this.kcuisine$self().getBlockPos(), SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        this.kcuisine$self().refresh();
    }

    @Unique
    private static ItemStack kcuisine$containerOf(ItemStack stack, boolean bucket) {
        Item container = ItemUtils.getContainerItem(stack);
        if (container == Items.AIR) {
            // ведро из мода возвращает пустое ведро; напиток из любого мода и бутылка воды — свою тару
            container = bucket ? Items.BUCKET : DrinkDetector.container(stack).getItem();
        }
        return container == Items.AIR ? ItemStack.EMPTY : container.getDefaultInstance();
    }

    /**
     * Пустой горшок и вода: ведро из тегов #c:buckets/water, #c:bucket_waters (которое оригинал не узнаёт, например ведро из
     * другого мода) наполняет его целиком, бутылка воды задаёт водяную основу с одним слоем, дальше доливается бутылками.
     * Вызывается до оригинального addSoupBase; если какая-то основа Kaleidoscope узнаёт предмет, оставляем оригинал.
     */
    @Inject(method = "addSoupBase", at = @At("HEAD"), cancellable = true)
    private void kcuisine$waterAsBase(Level level, LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!CuisineConfig.STOCKPOT_ENABLED.get() || this.status != IStockpot.PUT_SOUP_BASE || stack.isEmpty()
                || this.kcuisine$self().hasLid()) {
            return;
        }
        boolean bucket = stack.is(ModTags.WATER_BUCKETS);
        Liquid liquid = bucket ? null : Liquid.fromStack(stack);
        boolean bottle = liquid != null && liquid.kind() == LiquidKind.WATER;
        boolean otherLiquid = liquid != null && !bottle; // сок, напиток, бульон, масло и т. д. в пустой горшок
        if ((!bucket && !bottle && !otherLiquid)
                || SoupBaseManager.getAllSoupBases().values().stream().anyMatch(base -> base.isSoupBase(stack))) {
            return;
        }
        if (otherLiquid && liquid.data().layers() > CuisineConfig.STOCKPOT_WATER_LAYERS.get()) {
            this.kcuisine$notify(user, "message.kaleidoscope_cuisine.pot.liquid_full");
            cir.setReturnValue(true);
            return;
        }
        ItemStack container = kcuisine$containerOf(stack, bucket);
        this.soupBaseId = ModSoupBases.WATER;
        this.status = IStockpot.PUT_INGREDIENT;
        this.kcuisine$maxWater = CuisineConfig.STOCKPOT_WATER_LAYERS.get();
        if (otherLiquid) {
            // жидкость в пустой горшок: воды нет, весь объём занимают слои этой жидкости
            this.kcuisine$water = 0;
            for (int i = 0; i < liquid.data().layers(); i++) {
                this.kcuisine$liquids().add(LiquidEntry.of(liquid));
            }
        } else {
            // ведро — полный горшок (-1), бутылка — столько слоёв, сколько она даёт
            this.kcuisine$water = bucket ? -1 : Math.min(this.kcuisine$maxWater, liquid.data().layers());
        }
        if (!(user instanceof Player player && player.getAbilities().instabuild)) {
            stack.shrink(1);
            if (!container.isEmpty()) {
                ItemUtils.getItemToLivingEntity(user, container);
            }
        }
        level.playSound(null, this.kcuisine$self().getBlockPos(),
                bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        this.kcuisine$self().refresh();
        cir.setReturnValue(true);
    }

    /** Короткое сообщение игроку над хотбаром (например, «Больше жидкости не влезет»). */
    @Unique
    private void kcuisine$notify(LivingEntity user, String translationKey) {
        if (user instanceof Player player) {
            player.displayClientMessage(Component.translatable(translationKey), true);
        }
    }

    // ------------------------------------------------------------ выдача блюда

    /**
     * Блюдо можно снять в любой момент варки (крышка снята) подходящей ёмкостью. Перед оригинальной выдачей
     * собираем итоговый результат и переводим горшок в FINISHED, дальше всё делает Kaleidoscope.
     */
    @Inject(method = "takeOutProduct", at = @At("HEAD"), cancellable = true)
    private void kcuisine$beforeTakeOut(Level level, LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!CuisineConfig.STOCKPOT_ENABLED.get() || level.isClientSide || this.kcuisine$self().hasLid()) {
            return;
        }
        if (this.kcuisine$tryWipeJam(level, stack, cir)) {
            return;
        }
        if (this.status == IStockpot.COOKING && this.kcuisine$sterilize) {
            this.kcuisine$takeOutSterilized(level, user, cir);
            return;
        }
        if (this.status == IStockpot.COOKING && this.kcuisine$demi && this.kcuisine$ticks >= DEMI_MIN_TICKS) {
            this.kcuisine$takeOutDemi(level, user, stack, cir);
            return;
        }
        if (this.kcuisine$jam && (this.status == IStockpot.COOKING || this.status == IStockpot.FINISHED)) {
            this.kcuisine$takeOutJam(level, user, stack, cir);
            return;
        }
        if (this.status != IStockpot.COOKING) {
            return;
        }
        Ingredient carrier = this.kcuisine$carrier(level);
        // неподходящий предмет в руке не должен случайно завершать блюдо
        boolean validTool = carrier.isEmpty() ? user.isShiftKeyDown() : carrier.test(stack);
        if (!validTool) {
            return;
        }
        if (this.kcuisine$progress < CookingModel.MIN_SERVABLE) {
            if (user instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.pot.too_early"), true);
            }
            return;
        }
        this.kcuisine$finalize(level, false);
        if (user instanceof ServerPlayer player) {
            ChefSkill.applyDishBonus(this.result, player); // бонус навыка шефа и опыт за приготовленное блюдо
            ChefSkill.addXp(player, 5);
        }
    }

    @Unique
    private Ingredient kcuisine$carrier(Level level) {
        if (this.recipeId.equals(StockpotRecipeSerializer.EMPTY_ID)) {
            return StockpotRecipeSerializer.DEFAULT_CARRIER;
        }
        Either<RecipeHolder<StockpotRecipe>, RecipeHolder<FlexStockpotRecipe>> recipe = this.getRecipeById(level, this.recipeId);
        if (recipe == null) {
            return StockpotRecipeSerializer.DEFAULT_CARRIER;
        }
        return recipe.map(left -> left.value().carrier(), right -> right.value().carrier());
    }

    /**
     * Штраф домашнего горшка: -2.5 голода за каждый пережаренный ингредиент; полный горшок воды при выдаче даёт 2 порции,
     * но разбавляет каждую на 2.5 голода. Варенье и стерилизация не штрафуются.
     */
    /**
     * Автоматизация Kaleidoscope 1.8.0 (воронка, раздатчик) кладёт ингредиенты в обход addIngredient с нашим строгим фильтром:
     * тот же фильтр действует и для неё. require = 0: если в сборке метода нет, миксин молча пропускается.
     */
    @Inject(method = "canInsertIngredient", at = @At("RETURN"), cancellable = true, require = 0)
    private void kcuisine$filterAutomation(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Level level = this.kcuisine$self().getLevel();
        if (cir.getReturnValueZ() && CuisineConfig.WOK_ENABLED.get() && level != null && !WokFilter.isAllowed(level, stack)) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private SlotCooking.Penalty kcuisine$penalty() {
        int forgiven = this.kcuisine$seasoning.burnForgiveness(SlotCooking.filled(this.inputs)); // сахар прощает до 2 сгоревших
        SlotCooking.Penalty spoiled = this.kcuisine$slots.servingPenalty(this.inputs, false, forgiven);
        if (spoiled.ruined()) {
            return spoiled;
        }
        float loss = this.kcuisine$slots.overcooked(this.inputs) * OVERCOOK_HUNGER_LOSS;
        if (!this.kcuisine$jam && this.kcuisine$isWaterBase() && this.kcuisine$water >= this.kcuisine$maxWater) {
            loss += DILUTION_HUNGER_LOSS;
            this.takeoutCount = FULL_POT_PORTIONS;
        }
        return this.kcuisine$jam ? SlotCooking.Penalty.NONE : spoiled.plusLoss(loss);
    }

    @Unique
    private void kcuisine$finalize(Level level, boolean charred) {
        StockpotBlockEntity self = this.kcuisine$self();
        List<ItemStack> filled = this.kcuisine$filled();
        // качество строго по скрытому «усилию» повара (Effort): число нигде не показывается; жир, масло и фритюр в горшке не бывают
        Technique tier = Effort.tier(new Effort.Input(filled, this.inputs, this.kcuisine$slots, this.kcuisine$liquids(),
                this.kcuisine$seasoning, false, false, 0, this.kcuisine$jam, level.getGameTime()));
        float technique = Effort.scoreOf(tier);

        if (this.kcuisine$custom) {
            SlotCooking.Penalty penalty = this.kcuisine$penalty();
            charred |= penalty.ruined();
            this.result = CustomDish.build(filled, this.kcuisine$slots.averageForgiving(this.inputs,
                    this.kcuisine$seasoning.burnForgiveness(SlotCooking.filled(this.inputs))), false, technique, tier, charred, -1,
                    this.kcuisine$jam ? CookMethod.JAM : CookMethod.BOILED, 0, penalty);
            CustomDish.withTraits(this.result, DishTraits.of(filled, true, false, !this.kcuisine$liquids().isEmpty()));
        } else {
            ItemStack dish = this.result.copy();
            dish.set(ModComponents.TECHNIQUE.get(), tier);
            StuffyFuns.attach(dish, filled); // скрытый состав шуточных ингредиентов (Stuffy'n'Funs)
            this.result = dish;
        }
        this.kcuisine$applyFlavor(this.result, filled);
        this.kcuisine$seasoning.applyTo(this.result, this.kcuisine$self().getLevel().getGameTime()); // соусы, специи и зелень, добавленные во время варки
        FoodEffects.rewardMasterBudget(this.result); // «Шедевр» с полным бюджетом добавок: «Сытый щит»
        QualityWarmth.apply(this.result); // «Тепло» за два высших уровня качества

        if (this.kcuisine$jam) {
            this.kcuisine$applyHoneyBonus(this.result, this.kcuisine$honeyBottles());
            this.result.setCount(this.takeoutCount); // уровень в горшке считается по числу порций (результат x порции)
        }
        this.inputs.clear(); // как в оригинале: продуктов больше нет (иначе они выпали бы при разрушении блока)
        this.status = IStockpot.FINISHED;
        this.currentTick = -1;
        self.refresh();
    }

    /**
     * Добавка вкуса, как в воке: бонусные эффекты редких ингредиентов блюд по рецептам Kaleidoscope (у своих блюд они уже
     * внутри FOOD, не больше maxIngredientEffects) + эффекты, питательность и насыщение налитых жидкостей (применяются при
     * употреблении, LiquidFlavorEvents). Жидкости делят скрытый бюджет добавок (AdditiveBudget): по одному эффекту на жидкость.
     */
    /** Смешанная жидкость в «Шедевре» раскрывает потолок эффектов до 15 секунд; у остальных ступеней работают обычные потолки. */
    @Unique
    private static int kcuisine$mixedCeiling(ItemStack dish, boolean hasMixed) {
        return hasMixed && dish.get(ModComponents.TECHNIQUE.get()) == Technique.MASTERPIECE ? MixedInfo.STORED_TICKS : 0;
    }

    @Unique
    private void kcuisine$applyFlavor(ItemStack dish, List<ItemStack> filled) {
        List<MobEffectInstance> effects = new ArrayList<>();
        if (!this.kcuisine$custom) {
            List<MobEffectInstance> ingredientEffects = new ArrayList<>();
            Technique dishTier = dish.get(ModComponents.TECHNIQUE.get());
            for (ItemStack ingredient : filled) { // обычные эффекты ingredient_modifiers идут любому блюду, эффекты мода только «Отличному» и «Шедевру»
                ingredientEffects.addAll(FoodEffects.allowedFor(dishTier, IngredientModifiers.server(ingredient.getItem()).effects()));
            }
            effects.addAll(FoodEffects.limit(ingredientEffects, CuisineConfig.MAX_INGREDIENT_EFFECTS.get()));
        }
        AdditiveBudget.LiquidTotals liquid = AdditiveBudget.ofLiquids(this.kcuisine$liquids(), dish.get(ModComponents.TECHNIQUE.get()));
        effects.addAll(liquid.effects());
        if (!effects.isEmpty() || liquid.nutrition() != 0 || liquid.saturation() != 0.0F || liquid.extraSaturation() > 0.0F
                || liquid.points() > 0) {
            dish.set(ModComponents.LIQUID_FLAVOR.get(), new LiquidFlavor(FoodEffects.merge(effects), liquid.nutrition(),
                    liquid.saturation(), -1, liquid.extraSaturation(), liquid.points(), kcuisine$mixedCeiling(dish, liquid.hasMixed())));
        }
        DishCaps.enforce(dish); // твёрдая часть и добавки вместе не выше потолка ступени (11 / 16 / 25)
    }

    /** Перед выдачей блюда игроку предлагаем дать название. */
    @ModifyArgs(method = "takeOutProduct",
            at = @At(value = "INVOKE",
                    target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/util/ItemUtils;getItemToLivingEntity("
                            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private void kcuisine$nameDish(Args args) {
        this.kcuisine$offerName(args.get(0), args.get(1));
    }

    @Unique
    private void kcuisine$offerName(LivingEntity user, ItemStack dish) {
        if (!CuisineConfig.STOCKPOT_ENABLED.get() || !(user instanceof ServerPlayer player)) {
            return;
        }
        if (dish.isEmpty() || dish.is(FoodBiteRegistry.getItem(FoodBiteRegistry.DARK_CUISINE))) {
            return;
        }
        if (dish.is(ModItems.DISH.get())) {
            ModAdvancements.award(player, ModAdvancements.OWN_MENU); // своё блюдо, не из готового рецепта
        }
        if (dish.is(ModItems.DISH.get()) || dish.is(ModItems.CANNED_JAR.get()) || dish.getItem() instanceof SauceBottleItem
                || CuisineConfig.NAME_RECIPE_DISHES.get()) {
            Naming.beginNaming(player, dish, "");
        }
    }

    // ------------------------------------------------------------ варенье

    /**
     * 3 сахара в слотах + хотя бы 1 бутылка мёда + не более 3 других ингредиентов (одинаковых или разных). Мёд засчитывается
     * и в слоте, и налитым в горшок: бутылка мёда — жидкость (она оказывается среди слоёв жидкостей, а не среди ингредиентов).
     * Чем больше бутылок мёда, тем дольше варится варенье и тем сытнее оно получается.
     */
    @Unique
    private boolean kcuisine$isJamSet() {
        int sugar = 0;
        int others = 0;
        for (ItemStack stack : this.inputs) {
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ModTags.JAM_SUGAR)) {
                sugar++;
            } else if (!stack.is(ModTags.JAM_HONEY)) {
                others++;
            }
        }
        return sugar == 3 && others <= 3 && this.kcuisine$honeyBottles() >= 1;
    }

    /** Всего бутылок мёда в горшке: в слотах и налитых жидкостью. */
    @Unique
    private int kcuisine$honeyBottles() {
        int inSlots = 0;
        for (ItemStack stack : this.inputs) {
            if (!stack.isEmpty() && stack.is(ModTags.JAM_HONEY)) {
                inSlots++;
            }
        }
        return inSlots + this.kcuisine$honeyBottlesPoured();
    }

    /** Больше мёда: выше питательность и насыщение варенья (за каждую бутылку). */
    @Unique
    private static void kcuisine$applyHoneyBonus(ItemStack jam, int honeyBottles) {
        FoodProperties food = jam.get(DataComponents.FOOD);
        if (food == null || honeyBottles <= 0) {
            return;
        }
        jam.set(DataComponents.FOOD, new FoodProperties(food.nutrition() + JAM_HONEY_NUTRITION * honeyBottles,
                food.saturation() + JAM_HONEY_SATURATION * honeyBottles, food.canAlwaysEat(), food.eatSeconds(),
                food.usingConvertsTo(), food.effects()));
    }

    /** Сколько бутылок мёда налито в горшок как жидкость (слои делятся на число слоёв одной бутылки). */
    @Unique
    private int kcuisine$honeyBottlesPoured() {
        int layers = 0;
        int perBottle = 1;
        for (LiquidEntry entry : this.kcuisine$liquids()) {
            if (!entry.isFat() && BuiltInRegistries.ITEM.get(entry.key()).getDefaultInstance().is(ModTags.JAM_HONEY)) {
                layers++;
                Liquid liquid = Liquid.fromEntry(entry);
                perBottle = liquid == null ? 1 : Math.max(1, liquid.data().layers());
            }
        }
        return layers / perBottle;
    }

    @Unique
    private int kcuisine$jamExtras() {
        int extras = 0;
        for (ItemStack stack : this.inputs) {
            if (!stack.isEmpty() && !stack.is(ModTags.JAM_SUGAR) && !stack.is(ModTags.JAM_HONEY)) {
                extras++;
            }
        }
        return extras;
    }

    /** Преобладающий ингредиент варенья (по числу; иначе мёд): задаёт цвет пузырей. */
    @Unique
    private ResourceLocation kcuisine$jamItem() {
        Map<ResourceLocation, Integer> counts = new HashMap<>();
        ResourceLocation honey = null;
        ResourceLocation best = null;
        for (ItemStack stack : this.inputs) {
            if (stack.isEmpty() || stack.is(ModTags.JAM_SUGAR)) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(CutFoodItem.resolve(stack).getItem());
            if (stack.is(ModTags.JAM_HONEY)) {
                honey = id;
                continue;
            }
            int count = counts.merge(id, 1, Integer::sum);
            if (best == null || count > counts.get(best)) {
                best = id;
            }
        }
        if (best == null && honey == null) {
            for (LiquidEntry entry : this.kcuisine$liquids()) {
                if (!entry.isFat() && BuiltInRegistries.ITEM.get(entry.key()).getDefaultInstance().is(ModTags.JAM_HONEY)) {
                    honey = entry.key(); // только мёд в жидкости и сахар: пузыри цвета мёда
                }
            }
        }
        return best != null ? best : honey;
    }

    /** Густые пузыри варенья всплывают у поверхности и лопаются; цвет клиент берёт по предмету из единого конвейера цветов. */
    @Unique
    private void kcuisine$spawnJamBubbles(ServerLevel level) {
        ResourceLocation item = this.kcuisine$jamItem();
        if (item == null) {
            return;
        }
        BlockPos pos = this.kcuisine$self().getBlockPos();
        double y = pos.getY() + 0.065 + 0.315 * this.kcuisine$getWaterFraction();
        double x = pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.5;
        double z = pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.5;
        level.sendParticles(new JamBubbleOptions(item), x, y, z, 1, 0.02, 0.0, 0.02, 0.0);
    }

    /**
     * Выдача варенья: только в стеклянную банку (#c:glass_jars), по одной банке за клик, но не больше
     * stockpot.maxJamJarsPerPot с одного горшка. Как только набрана последняя банка, горшок сразу и сам очищается
     * (остаток варенья не остаётся и ничем убирать его не нужно). Оригинальную выдачу (миска) для варенья не используем.
     */
    @Unique
    private void kcuisine$takeOutJam(Level level, LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (this.kcuisine$tryWipeJam(level, stack, cir)) {
            return;
        }
        cir.setReturnValue(false); // оригинальную выдачу (миска) для варенья не выполняем
        if (!stack.is(ModTags.GLASS_JARS)) {
            if (stack.is(Items.BOWL) && user instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("tip.kaleidoscope_cookery.pot.need_carrier",
                        ModItems.GLASS_JAR.get().getDescription()), true);
            }
            return;
        }
        if (this.status == IStockpot.COOKING) {
            if (this.kcuisine$progress < CookingModel.MIN_SERVABLE) {
                this.kcuisine$notify(user, "message.kaleidoscope_cuisine.pot.too_early");
                return;
            }
            this.kcuisine$finalize(level, false);
        }
        // каждая банка собирается из готового блюда-заготовки с той банкой, которой пользуются (её вернут после еды);
        // варенье сразу запечатано: выдержка стартует от игрового времени выдачи
        ItemStack jar = CannedJarItem.seal(List.of(this.result.copyWithCount(1)), stack, CookMethod.JAM, 0.6F, level, true);
        if (jar.isEmpty()) {
            return;
        }
        stack.shrink(1);
        this.kcuisine$offerName(user, jar);
        ItemUtils.getItemToLivingEntity(user, jar);
        this.kcuisine$jars++;
        this.takeoutCount--;
        if (this.takeoutCount <= 0 || this.kcuisine$jars >= CuisineConfig.STOCKPOT_MAX_JAM_JARS.get()) {
            this.kcuisine$emptyPot();
        } else if (this.kcuisine$jamLeftover < 0) {
            this.kcuisine$jamLeftover = JAM_LEFTOVER_TICKS; // первая банка забрана: оставшееся варенье начинает подгорать
        }
        this.kcuisine$self().refresh();
        cir.setReturnValue(true);
    }

    // ------------------------------------------------------------ стерилизация банок

    /** Только нестерильные запечатанные банки (1-2) и водяная основа. */
    @Unique
    private boolean kcuisine$isSterilizeSet() {
        int jars = 0;
        for (ItemStack stack : this.inputs) {
            if (stack.isEmpty()) {
                continue;
            }
            if (!stack.is(ModItems.CANNED_JAR.get()) || !CannedJarItem.isUnsterilized(stack)) {
                return false;
            }
            jars++;
        }
        return jars >= 1 && jars <= STERILIZE_MAX_JARS && this.kcuisine$isWaterBase();
    }

    @Unique
    private void kcuisine$tickSterilize(Level level) {
        if (this.kcuisine$sterilized) {
            return; // банки готовы и ждут, пока их заберут
        }
        this.kcuisine$ticks++;
        this.kcuisine$progress = Math.min(100.0F, 100.0F * this.kcuisine$ticks / STERILIZE_TICKS);
        if (this.kcuisine$ticks >= STERILIZE_TICKS) {
            for (ItemStack stack : this.inputs) {
                if (stack.is(ModItems.CANNED_JAR.get())) {
                    CannedJarItem.sterilize(stack, level); // снимает опасность и запускает выдержку
                }
            }
            this.kcuisine$sterilized = true;
            this.kcuisine$stage = CookingModel.STAGE_PERFECT;
            this.kcuisine$lastStage = CookingModel.STAGE_PERFECT;
            level.playSound(null, this.kcuisine$self().getBlockPos(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.0F, 1.6F);
            this.kcuisine$self().refresh();
        }
    }

    /** Забрать банки (пустой рукой или чем угодно): только после стерилизации. */
    @Unique
    private void kcuisine$takeOutSterilized(Level level, LivingEntity user, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
        if (!this.kcuisine$sterilized) {
            this.kcuisine$notify(user, "message.kaleidoscope_cuisine.pot.sterilizing");
            return;
        }
        for (ItemStack stack : this.inputs) {
            if (!stack.isEmpty()) {
                ItemUtils.getItemToLivingEntity(user, stack.copy());
            }
        }
        this.kcuisine$emptyPot();
        this.kcuisine$self().refresh();
        cir.setReturnValue(true);
    }

    // ------------------------------------------------------------ демиглас

    /** Вода + хотя бы одно мясо + хотя бы один овощ, и больше ничего. */
    @Unique
    private boolean kcuisine$isDemiSet() {
        boolean meat = false;
        boolean vegetable = false;
        for (ItemStack stack : this.inputs) {
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack source = CutFoodItem.resolve(stack);
            if (source.is(ModTags.FAT_SOURCES)) {
                meat = true;
            } else if (source.is(ModTags.SAUCE_VEGETABLES)) {
                vegetable = true;
            } else {
                return false;
            }
        }
        return meat && vegetable && this.kcuisine$isWaterBase();
    }

    /** Стерилизация банок: свой режим вместо подбора рецептов; блюдо-заготовка не создаётся. */
    @Unique
    private void kcuisine$applySterilizeMode() {
        this.kcuisine$custom = true;
        this.recipeId = StockpotRecipeSerializer.EMPTY_ID;
        this.visuals = StockpotVisuals.DEFAULT;
        this.result = new ItemStack(ModItems.DISH.get());
        this.currentTick = StockpotRecipeSerializer.DEFAULT_TIME;
        this.takeoutCount = 1;
    }

    /** Суп дошёл до демигласа: звон, пар и «золотые» искры; с этого момента он забирается только стеклянной бутылкой. */
    @Unique
    private void kcuisine$demiReadyCue(Level level) {
        this.takeoutCount = DEMI_BOTTLES; // уваренный суп даёт 2 бутылки демигласа независимо от числа порций обычного супа
        BlockPos pos = this.kcuisine$self().getBlockPos();
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.0F, 0.8F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                    12, 0.25, 0.1, 0.25, 0.0);
            serverLevel.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                    10, 0.2, 0.05, 0.2, 0.02);
        }
    }

    /**
     * Уваренный суп (после 7 минут) стал демигласом: забирается пустыми стеклянными бутылками (4 порции в каждой, всего 2),
     * сила зависит от того, сколько он уваривался.
     */
    @Unique
    private void kcuisine$takeOutDemi(Level level, LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
        if (!stack.is(Items.GLASS_BOTTLE)) {
            if (stack.is(Items.BOWL)) {
                this.kcuisine$notify(user, "message.kaleidoscope_cuisine.pot.demi_needs_bottle");
            }
            return;
        }
        if (user instanceof Player player && !ChefSkill.canMakeChefSauces(player)) {
            this.kcuisine$notify(user, "message.kaleidoscope_cuisine.sauce.locked");
            return;
        }
        float potency = 1.0F + (Mth.clamp(this.kcuisine$ticks, DEMI_MIN_TICKS, DEMI_MAX_TICKS) - DEMI_MIN_TICKS)
                / (float) (DEMI_MAX_TICKS - DEMI_MIN_TICKS);
        stack.shrink(1);
        ItemUtils.getItemToLivingEntity(user, SauceFactory.demiGlace(potency));
        if (user instanceof ServerPlayer player) {
            ChefSkill.addXp(player, 15);
        }
        this.takeoutCount--;
        if (this.takeoutCount <= 0) {
            this.kcuisine$emptyPot();
        }
        this.kcuisine$self().refresh();
        cir.setReturnValue(true);
    }

    /** Пустой горшок без основы (как после выдачи последней порции); остальное состояние сбросит тик. */
    /**
     * Миска не забирает варенье: ею вытирают остатки. Готовое варенье в горшке (по признаку варенья или по самому блюду,
     * чтобы потерянный признак не превращал остатки в 6 порций) очищается целиком, ничего не выдаётся. true = клик обработан.
     */
    @Unique
    private boolean kcuisine$tryWipeJam(Level level, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!stack.is(Items.BOWL) || this.status != IStockpot.FINISHED) {
            return false;
        }
        DishInfo info = this.result.get(ModComponents.DISH_INFO.get());
        if (!this.kcuisine$jam && (info == null || info.method() != CookMethod.JAM)) {
            return false;
        }
        if (!level.isClientSide) {
            this.kcuisine$emptyPot();
            this.kcuisine$self().refresh();
            level.playSound(null, this.kcuisine$self().getBlockPos(), SoundEvents.BUCKET_EMPTY_FISH, SoundSource.BLOCKS, 0.6F, 0.8F);
        }
        cir.setReturnValue(true);
        return true;
    }

    private void kcuisine$emptyPot() {
        this.kcuisine$jamLeftover = -1;
        this.status = IStockpot.PUT_SOUP_BASE;
        this.inputs.clear();
        this.recipeId = StockpotRecipeSerializer.EMPTY_ID;
        this.soupBaseId = ModSoupBases.WATER;
        this.result = ItemStack.EMPTY;
        this.currentTick = -1;
        this.renderEntity = null;
    }

    // ------------------------------------------------------------ строгий фильтр ингредиентов

    /**
     * Ингредиенты можно добавлять и во время варки (при снятой крышке): медленные кладут первыми, быстрые позже, чтобы всё
     * сварилось одновременно. Новый слот начинает с сырого. Не работает для варенья и стерилизации банок.
     */
    @Inject(method = "addIngredient", at = @At("HEAD"), cancellable = true)
    private void kcuisine$addWhileCooking(Level level, LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!CuisineConfig.STOCKPOT_ENABLED.get() || this.status != IStockpot.COOKING || stack.isEmpty()
                || this.kcuisine$self().hasLid() || this.kcuisine$jam || this.kcuisine$sterilize
                || stack.is(ModItems.CANNED_JAR.get()) || !stack.has(DataComponents.FOOD) && !stack.is(ModTags.WOK_INGREDIENTS)) {
            return;
        }
        for (int i = 0; i < this.inputs.size(); i++) {
            if (!this.inputs.get(i).isEmpty()) {
                continue;
            }
            this.inputs.set(i, stack.split(1));
            this.kcuisine$slots.set(i, 0.0F);
            if (!this.kcuisine$custom) {
                this.kcuisine$markCustom(); // рецепт с новым составом уже не рецепт: дальше своё блюдо
            }
            level.playSound(null, user.getX(), user.getY() + 0.5, user.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F, 1.4F);
            this.kcuisine$self().refresh();
            cir.setReturnValue(true);
            return;
        }
        cir.setReturnValue(false);
    }

    @Inject(method = "addIngredient", at = @At("HEAD"), cancellable = true)
    private void kcuisine$filterIngredient(Level level, LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!CuisineConfig.STOCKPOT_ENABLED.get() || this.status != IStockpot.PUT_INGREDIENT || stack.isEmpty()) {
            return;
        }
        boolean hasJars = this.inputs.stream().anyMatch(s -> s.is(ModItems.CANNED_JAR.get()));
        if (stack.is(ModItems.CANNED_JAR.get())) {
            // банка идёт только на стерилизацию: нестерильная, не больше 2 и без других продуктов
            long jars = this.inputs.stream().filter(s -> s.is(ModItems.CANNED_JAR.get())).count();
            boolean others = this.inputs.stream().anyMatch(s -> !s.isEmpty() && !s.is(ModItems.CANNED_JAR.get()));
            if (!CannedJarItem.isUnsterilized(stack) || jars >= STERILIZE_MAX_JARS || others) {
                this.kcuisine$notify(user, "message.kaleidoscope_cuisine.pot.jar_rejected");
                cir.setReturnValue(false);
            }
            return;
        }
        if (hasJars) {
            this.kcuisine$notify(user, "message.kaleidoscope_cuisine.pot.jar_only");
            cir.setReturnValue(false);
            return;
        }
        if (!WokFilter.isAllowed(level, stack) && !stack.is(ModTags.JAM_SUGAR) && !stack.is(ModTags.JAM_HONEY)) {
            if (user instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.pot.not_food"), true);
            }
            cir.setReturnValue(false);
        }
    }

    // ------------------------------------------------------------ сохранение

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void kcuisine$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        this.kcuisine$seasoning.save(tag);
        tag.putFloat("KcuProgress", this.kcuisine$progress);
        tag.putIntArray("KcuSlots", this.kcuisine$slots.toPercents());
        tag.putInt("KcuBaseTicks", this.kcuisine$baseTicks);
        tag.putFloat("KcuCutRate", this.kcuisine$cutRate);
        tag.putFloat("KcuEvap", this.kcuisine$evap);
        tag.putInt("KcuDry", this.kcuisine$dry);
        tag.putInt("KcuScorch", this.kcuisine$scorch);
        tag.putBoolean("KcuCustom", this.kcuisine$custom);
        tag.putInt("KcuStage", this.kcuisine$stage);
        tag.putInt("KcuWater", this.kcuisine$water);
        tag.putInt("KcuWaterMax", this.kcuisine$maxWater);
        tag.putBoolean("KcuBurnt", this.kcuisine$burnt);
        tag.putBoolean("KcuJam", this.kcuisine$jam);
        tag.putInt("KcuJars", this.kcuisine$jars);
        tag.putInt("KcuJamLeftover", this.kcuisine$jamLeftover);
        tag.putBoolean("KcuSteril", this.kcuisine$sterilize);
        tag.putBoolean("KcuSterilDone", this.kcuisine$sterilized);
        tag.putBoolean("KcuDemi", this.kcuisine$demi);
        tag.putInt("KcuTicks", this.kcuisine$ticks);
        ListTag list = new ListTag();
        for (LiquidEntry entry : this.kcuisine$liquids()) {
            list.add(entry.save());
        }
        tag.put("KcuLiquids", list);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void kcuisine$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        // чтение никогда не роняет загрузку чанка: в сосуде могут лежать жидкости и продукты удалённых модов
        SafeNbt.run("состояние горшка", () -> this.kcuisine$loadState(tag));
    }

    @Unique
    private void kcuisine$loadState(CompoundTag tag) {
        SafeNbt.run("приправы", () -> this.kcuisine$seasoning.load(tag));
        this.kcuisine$baseTicks = tag.contains("KcuBaseTicks") ? Math.max(1, tag.getInt("KcuBaseTicks")) : 800;
        this.kcuisine$cutRate = tag.contains("KcuCutRate") ? tag.getFloat("KcuCutRate") : 1.0F;
        this.kcuisine$evap = Mth.clamp(tag.getFloat("KcuEvap"), 0.0F, 0.999F); // старые сохранения хранили единицы готовности
        this.kcuisine$dry = tag.getInt("KcuDry");
        this.kcuisine$scorch = tag.getInt("KcuScorch");
        this.kcuisine$custom = tag.getBoolean("KcuCustom");
        this.kcuisine$stage = tag.getInt("KcuStage");
        this.kcuisine$lastStage = this.kcuisine$stage;
        this.kcuisine$water = tag.contains("KcuWater") ? tag.getInt("KcuWater") : -1;
        this.kcuisine$burnt = tag.getBoolean("KcuBurnt");
        this.kcuisine$jam = tag.getBoolean("KcuJam");
        this.kcuisine$jars = tag.getInt("KcuJars");
        this.kcuisine$jamLeftover = tag.contains("KcuJamLeftover") ? tag.getInt("KcuJamLeftover") : -1;
        this.kcuisine$sterilize = tag.getBoolean("KcuSteril");
        this.kcuisine$sterilized = tag.getBoolean("KcuSterilDone");
        this.kcuisine$demi = tag.getBoolean("KcuDemi");
        this.kcuisine$ticks = tag.getInt("KcuTicks");
        this.kcuisine$maxWater = tag.contains("KcuWaterMax") ? Math.max(1, tag.getInt("KcuWaterMax")) : 5;
        // проценты есть только в данных с диска; по сети приходит лишь ступень
        this.kcuisine$progress = tag.contains("KcuProgress") ? tag.getFloat("KcuProgress") : 0.0F;
        this.kcuisine$slots.load(tag.getIntArray("KcuSlots")); // готовность слотов нужна и клиенту (индикаторы у прицела)
        List<LiquidEntry> liquids = this.kcuisine$liquids();
        liquids.clear();
        for (Tag element : tag.getList("KcuLiquids", Tag.TAG_COMPOUND)) {
            LiquidEntry entry = element instanceof CompoundTag compound ? LiquidEntry.load(compound) : null;
            if (entry != null) {
                liquids.add(entry);
            }
        }
    }

    // ------------------------------------------------------------ контейнеры предметов в горшке

    /**
     * Как и в воке: контейнер предмета (банка, миска) не выдаётся при закладке и не требуется при извлечении. Иначе банку
     * на стерилизацию нельзя было достать пустой рукой, а при закладке игрок получал лишнюю пустую банку.
     */
    @Redirect(method = {"addIngredient", "containerIsMatch"},
            at = @At(value = "INVOKE",
                    target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/util/ItemUtils;getContainerItem("
                            + "Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/Item;"))
    private Item kcuisine$noContainerSwap(ItemStack stack) {
        return CuisineConfig.STOCKPOT_ENABLED.get() ? Items.AIR : ItemUtils.getContainerItem(stack);
    }

    // ------------------------------------------------------------ helpers

    /** Есть ли остатки состояния; до старта варки (keepFill) налитая вода и жидкости остатками не считаются. */
    @Unique
    private boolean kcuisine$dirty(boolean keepFill) {
        return this.kcuisine$progress != 0.0F || this.kcuisine$stage != 0
                || this.kcuisine$evap != 0.0F || this.kcuisine$dry != 0 || this.kcuisine$scorch != 0
                || this.kcuisine$custom || this.kcuisine$burnt || this.kcuisine$jam || this.kcuisine$jars != 0
                || this.kcuisine$sterilize || this.kcuisine$demi || this.kcuisine$ticks != 0
                || (!keepFill && (this.kcuisine$water != -1 || !this.kcuisine$liquids().isEmpty()));
    }

    @Unique
    private void kcuisine$resetState(boolean keepFill) {
        this.kcuisine$seasoning.clear();
        this.kcuisine$progress = 0.0F;
        this.kcuisine$slots.clear();
        this.kcuisine$stage = 0;
        this.kcuisine$lastStage = 0;
        this.kcuisine$evap = 0.0F;
        this.kcuisine$dry = 0;
        this.kcuisine$scorch = 0;
        this.kcuisine$custom = false;
        this.kcuisine$burnt = false;
        this.kcuisine$jam = false;
        this.kcuisine$jars = 0;
        this.kcuisine$jamLeftover = -1;
        this.kcuisine$sterilize = false;
        this.kcuisine$sterilized = false;
        this.kcuisine$demi = false;
        this.kcuisine$ticks = 0;
        if (!keepFill) {
            this.kcuisine$water = -1;
            this.kcuisine$liquids().clear();
        }
    }

    /** Общий объём: слои воды + налитые жидкости. */
    @Unique
    private int kcuisine$volume() {
        return Math.max(0, this.kcuisine$water) + this.kcuisine$liquids().size();
    }

    /** Пустой горшок: ни воды, ни налитых жидкостей (жидкости не выкипают и держат блюдо от подгорания). */
    @Unique
    private boolean kcuisine$isDry() {
        return this.kcuisine$water == 0 && this.kcuisine$liquids().isEmpty();
    }

    @Unique
    private List<LiquidEntry> kcuisine$liquids() {
        if (this.kcuisine$liquids == null) {
            this.kcuisine$liquids = new ArrayList<>();
        }
        return this.kcuisine$liquids;
    }

    @Unique
    private boolean kcuisine$isWaterBase() {
        return ModSoupBases.WATER.equals(this.soupBaseId);
    }

    @Unique
    private boolean kcuisine$inputsEmpty() {
        for (ItemStack stack : this.inputs) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Продукты для итоговой оценки: нарезка -> исходный продукт с cut_type. */
    @Unique
    private List<ItemStack> kcuisine$filled() {
        List<ItemStack> filled = new ArrayList<>();
        for (ItemStack stack : this.inputs) {
            if (!stack.isEmpty()) {
                filled.add(CutFoodItem.resolve(stack));
            }
        }
        return filled;
    }

    @Unique
    private StockpotBlockEntity kcuisine$self() {
        return (StockpotBlockEntity) (Object) this;
    }
}
