package com.example.kaleidoscopecuisine.mixin;

import com.example.kaleidoscopecuisine.advancement.ModAdvancements;
import com.example.kaleidoscopecuisine.cook.MixedLiquid;
import com.example.kaleidoscopecuisine.cook.AdditiveBudget;
import com.example.kaleidoscopecuisine.cook.ChefSkill;
import com.example.kaleidoscopecuisine.cook.DrinkDetector;
import com.example.kaleidoscopecuisine.item.SauceFactory;
import net.minecraft.core.registries.BuiltInRegistries;
import com.example.kaleidoscopecuisine.cook.DishCaps;
import com.example.kaleidoscopecuisine.cook.CookMethod;
import com.example.kaleidoscopecuisine.cook.CookScoring;
import com.example.kaleidoscopecuisine.cook.Effort;
import com.example.kaleidoscopecuisine.cook.CookingModel;
import com.example.kaleidoscopecuisine.cook.SimmeringLogic;
import com.example.kaleidoscopecuisine.cook.SlotCooking;
import com.example.kaleidoscopecuisine.cook.CustomDish;
import com.example.kaleidoscopecuisine.cook.DishTraits;
import com.example.kaleidoscopecuisine.cook.Liquid;
import com.example.kaleidoscopecuisine.cook.LiquidEntry;
import com.example.kaleidoscopecuisine.cook.QualityWarmth;
import com.example.kaleidoscopecuisine.cook.Seasoning;
import com.example.kaleidoscopecuisine.cook.StuffyFuns;
import com.example.kaleidoscopecuisine.data.CookStatus;
import com.example.kaleidoscopecuisine.cook.LiquidKind;
import com.example.kaleidoscopecuisine.cook.LiquidFlavors;
import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.data.MixedInfo;
import com.example.kaleidoscopecuisine.data.SauceData;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.item.CutFoodItem;
import com.example.kaleidoscopecuisine.item.SauceBottleItem;
import com.example.kaleidoscopecuisine.juice.JuiceHelper;
import com.example.kaleidoscopecuisine.cook.FoodEffects;
import com.example.kaleidoscopecuisine.modifier.IngredientModifiers;
import net.minecraft.world.level.block.Block;
import com.example.kaleidoscopecuisine.block.CoveredWokBlock;
import com.example.kaleidoscopecuisine.naming.Naming;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import com.example.kaleidoscopecuisine.util.PotData;
import com.example.kaleidoscopecuisine.util.SafeNbt;
import com.example.kaleidoscopecuisine.util.SeasoningVessel;
import com.example.kaleidoscopecuisine.util.SauceHud;
import com.example.kaleidoscopecuisine.util.WokFilter;
import org.jetbrains.annotations.Nullable;
import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IPot;
import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.PotBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModParticles;
import com.github.ysbbbbbb.kaleidoscopecookery.init.registry.FoodBiteRegistry;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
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
import java.util.List;

/**
 * Вок Kaleidoscope Cookery (PotBlockEntity) с нашей системой готовки.
 *
 * Проценты готовности считаются ТОЛЬКО на сервере: клиент получает ступень (сырое/готово/пережарено/сгорело).
 * Рецепты Kaleidoscope (pot / flex_pot) определяют, КАКОЕ блюдо получится; сгоревшее блюдо по рецепту остаётся
 * тёмной кулинарией. Для остальных комбинаций получается своё блюдо. Масло, жидкости, фильтр ингредиентов — здесь же.
 */
@Mixin(PotBlockEntity.class)
public abstract class PotBlockEntityMixin implements PotData, SeasoningVessel {
    @Shadow private NonNullList<ItemStack> inputs;
    @Shadow private Ingredient carrier;
    @Shadow private ItemStack result;
    @Shadow private int status;
    @Shadow private int currentTick;
    @Shadow private int stirFryCount;

    @Shadow private void startCooking(Level level) { }

    @Unique private float kcuisine$progress;
    /** Готовность каждого ингредиента отдельно; kcuisine$progress — их среднее (общая стадия блюда). */
    @Unique private final SlotCooking kcuisine$slots = new SlotCooking();
    /** Крышка на воке (томление под крышкой). Переживает приготовление: снимается рукой. */
    /** Нагрев вока: обычный (горячий) или раскалённый. Состояние хранится в BlockEntity и в интерфейсе нигде не показывается. */
    @Unique private static final int HEAT_HOT = 1;
    @Unique private static final int HEAT_RED = 2;
    /** Сколько раскалённость держится на огне (90 секунд) и сколько очков еды добавляет блюдо (+3 голода). */
    /** Шипение раскалённого вока во время готовки: раз в 2 секунды. */
    @Unique private static final int KCUISINE_SIZZLE_INTERVAL = 40;
    @Unique private static final int RED_HOT_TICKS = 90 * 20;
    @Unique private static final int RED_HOT_BONUS_POINTS = 6;
    @Unique private int kcuisine$heat = HEAT_HOT;
    @Unique private int kcuisine$redLeft;
    /** Блюдо в воке приготовлено на раскалённом воке и ещё не выдано (для достижения). */
    @Unique private boolean kcuisine$redHotDish;
    /** Крышка из старого сохранения (до «Покрытого вока»): при первом тике превращается в блок с крышкой. */
    @Unique private boolean kcuisine$legacyLid;
    /** Сколько тиков блюдо уже томится под крышкой (глубина вкуса растёт до SIMMER_TARGET_TICKS). */
    @Unique private int kcuisine$simmerTicks;
    /** Томление в воке: 2 минуты и ещё 20 секунд. */
    @Unique private static final int SIMMER_TARGET_TICKS = 2400 + 20 * 20;
    /** Раз в столько тиков под крышкой выкипает один слой воды (на 4 слоя как раз около 2 минут). */
    @Unique private static final int SIMMER_EVAPORATION_TICKS = 700;
    /** Томление даёт до +30% насыщения и +10% питательности. */
    @Unique private static final float SIMMER_SATURATION_BONUS = 0.3F;
    @Unique private static final float SIMMER_NUTRITION_BONUS = 0.1F;
    @Unique private int kcuisine$stage;
    @Unique private int kcuisine$baseTicks = 480;
    @Unique private float kcuisine$cutRate = 1.0F;
    @Unique private int kcuisine$sinceFlip;
    @Unique private int kcuisine$flips;
    @Unique private int kcuisine$scorch;
    @Unique private int kcuisine$totalTicks;
    @Unique private boolean kcuisine$custom;
    /** Эмульсия бёр-монте: 1 слой воды + 2 масла + 3 яйца, готова после 5 верно выдержанных помешиваний (как и овощной соус). */
    @Unique private boolean kcuisine$beurre;
    @Unique private static final int BEURRE_EGGS = 3;
    @Unique private static final int BEURRE_OIL_LAYERS = 2;
    @Unique private static final int BEURRE_WATER_LAYERS = 1;
    /** Овощной соус: 1 слой воды + овощной сок + мука; густеет от помешиваний. Только сервер. */
    @Unique private boolean kcuisine$sauce;
    /** Соус загустел («Готово»): его нужно успеть зачерпнуть бутылкой за SAUCE_WINDOW_TICKS, иначе он сгорит (общее для обоих соусов). */
    @Unique private boolean kcuisine$sauceReady;
    /** Сколько тиков загустевший соус уже ждёт, пока его зачерпнут. */
    @Unique private int kcuisine$sauceTicks;
    /** Верно выдержанные помешивания соуса (0..SAUCE_STIRS). Прогресс растёт только от них. */
    @Unique private int kcuisine$sauceStirs;
    /** Тиков с начала текущего окна помешивания (после паузы окно открывается заново). */
    @Unique private int kcuisine$sauceSince;
    /** Помешиваний, сделанных в текущем окне (0..5). */
    @Unique private int kcuisine$sauceCycle;
    /** Сколько тиков осталось паузе «эмульгирования» (0 = окно помешивания открыто). */
    @Unique private int kcuisine$sauceRest;
    /** Сколько тиков ещё мигает красным индикатор после ошибки (ошибка показывается кратко, а не навсегда). */
    @Unique private int kcuisine$sauceFlash;
    /** Длительность красной вспышки ошибки: 1 секунда. */
    @Unique private static final int SAUCE_FLASH_TICKS = 20;
    /** Накопленная порча соуса в тиках: при SAUCE_SPOIL_TICKS соус сгорает дотла (круг на HUD темнеет до чёрного). */
    @Unique private int kcuisine$sauceSpoil;
    /** Всего верных помешиваний соуса: 4 цикла по 5, каждое даёт 5% прогресса. */
    @Unique private static final int SAUCE_STIRS = 20;
    /** Помешиваний в одном окне (цикле). */
    @Unique private static final int SAUCE_CYCLE_STIRS = 5;
    /** Пауза «эмульгирования» после 5-го, 10-го и 15-го помешивания: 5 секунд (как интервал помешивания). */
    @Unique private static final int SAUCE_REST_TICKS = 5 * 20;
    /** Окно цикла: за 10 секунд нужно успеть сделать 5 помешиваний. */
    @Unique private static final int SAUCE_WINDOW_LENGTH = 10 * 20;
    /** Мягкий штраф порчи за каждое недостающее помешивание, когда окно истекло (чуть опоздали или недомешали). */
    @Unique private static final int SAUCE_MISSED_PENALTY = 25;
    /** Штраф порчи за помешивание сверх пяти в окне (или во время паузы): заметно тяжелее мягкого. */
    @Unique private static final int SAUCE_OVERSTIR_PENALTY = 60;
    /** Сколько порчи нужно, чтобы соус сгорел дотла (15 секунд). */
    @Unique private static final int SAUCE_SPOIL_TICKS = 15 * 20;
    /** Время на то, чтобы зачерпнуть готовый соус (4 секунды). */
    @Unique private static final int SAUCE_WINDOW_TICKS = 4 * 20;
    /** Цвет иконки овощного соуса на HUD, если у соков нет своего цвета (как у готового соуса). */
    @Unique private static final int SAUCE_ICON_COLOR = 0x8DB04A;
    /** Высота жидкости в воке над нижней гранью блока: пар и пузырьки рождаются здесь, а не в воздухе над воком. */
    @Unique private static final double SAUCE_SURFACE_Y = 0.2D;
    /** Бульканье соуса: раз в 5 секунд. */
    @Unique private static final int SAUCE_SOUND_TICKS = 100;
    @Unique private int kcuisine$lastStage;
    @Unique private List<LiquidEntry> kcuisine$liquids;
    /** Нарезка (cut_food), временно заменённая исходным продуктом на время подбора рецепта. */
    @Unique private ItemStack[] kcuisine$swapped;

    // ------------------------------------------------------------ PotData

    @Override
    public int kcuisine$getSlotProgress(int slot) {
        return this.status == IPot.COOKING ? Math.round(this.kcuisine$slots.get(slot)) : 0;
    }

    @Override
    public int kcuisine$getStage() {
        return this.status == IPot.BURNT ? CookingModel.STAGE_BURNT : this.kcuisine$stage;
    }

    @Override
    public boolean kcuisine$isCooking() {
        return this.status == IPot.COOKING;
    }

    @Override
    public List<LiquidEntry> kcuisine$getLiquids() {
        return Collections.unmodifiableList(this.kcuisine$liquids());
    }

    /** Сгоревшее блюдо можно убрать вручную (Shift + пустая рука), если оно мешает: полный сброс и уголь. */
    @Override
    public boolean kcuisine$clearBurnt(Level level, Player player) {
        if (this.status != IPot.BURNT || level.isClientSide) {
            return this.status == IPot.BURNT; // на клиенте просто «обработано»
        }
        this.kcuisine$repair(level, "burnt dish cleared by player");
        return true;
    }

    /** Налить жидкость (один предмет = его число слоёв) как ингредиент: до начала готовки и во время неё. */
    /**
     * Пустая стеклянная бутылка забирает из вока последний слой сока (или смешанной жидкости) обратно в бутылку с тем же
     * вкусом, цветом и эффектами. Соус в воке (бутылкой его зачерпывают при готовности), вода, масло и жир не затрагиваются:
     * если подходящего слоя нет, возвращается false, и клик обрабатывается как обычно.
     */
    @Unique
    private boolean kcuisine$scoopJuice(Level level, Player player, ItemStack bottle) {
        if (this.kcuisine$sauce || this.kcuisine$beurre) {
            return false;
        }
        List<LiquidEntry> list = this.kcuisine$liquids();
        int index = -1;
        for (int i = list.size() - 1; i >= 0; i--) {
            LiquidEntry entry = list.get(i);
            boolean mixed = entry.custom() != null && entry.custom().sources().size() >= 2;
            if (entry.kind() == LiquidKind.JUICE || mixed) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            return false;
        }
        LiquidEntry entry = list.remove(index);
        ItemStack filled;
        if (entry.custom() != null && entry.custom().sources().size() >= 2) {
            filled = MixedLiquid.fromData(entry.custom(), entry.color()).toBottle();
        } else {
            filled = JuiceHelper.makeBottle(entry.key(), JuiceHelper.dataFor(entry.key()));
        }
        if (!player.getAbilities().instabuild) {
            bottle.shrink(1);
        }
        ItemHandlerHelper.giveItemToPlayer(player, filled);
        level.playSound(null, this.kcuisine$self().getBlockPos(), SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        this.kcuisine$self().refresh();
        return true;
    }

    @Override
    public boolean kcuisine$pourLiquid(Level level, Player player, ItemStack stack) {
        if (!CuisineConfig.WOK_ENABLED.get() || (this.status != IPot.PUT_INGREDIENT && this.status != IPot.COOKING)) {
            return false;
        }
        if (stack.is(Items.GLASS_BOTTLE)) {
            return this.kcuisine$scoopJuice(level, player, stack); // пустая бутылка забирает слой сока обратно
        }
        Liquid liquid = Liquid.fromStack(stack);
        if (liquid == null) {
            return false;
        }
        // масло: в сухом воке это жарочный катализатор (оригинальная логика), а если вода уже налита, то жидкий ингредиент
        if (stack.is(TagMod.OIL) && !this.kcuisine$hasWaterEntry()) {
            return false;
        }
        // когда в воке масло для жарки, несовместимые с ним жидкости (по умолчанию вода) не льются
        if (this.kcuisine$blockOil() && CuisineConfig.OILUSE_FLUID_BLACKLIST.get().contains(liquid.key().toString())) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.pot.oil_blocks_liquid"), true);
            }
            return true;
        }
        List<LiquidEntry> list = this.kcuisine$liquids();
        boolean fat = liquid.kind() == LiquidKind.FAT;
        // жир лежит отдельным пулом слоёв (до 5): он не занимает место воды и сока и не прибавляет времени на готовку
        boolean firstLiquid = !fat && !this.kcuisine$hasWaterLiquid();
        int layers = liquid.data().layers();
        int sameKind = (int) list.stream().filter(e -> e.isFat() == fat).count();
        if (sameKind + layers > (fat ? CuisineConfig.MAX_FAT_LAYERS.get() : CuisineConfig.MAX_LIQUIDS.get())) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.pot.liquid_full"), true);
            }
            return true;
        }
        for (int i = 0; i < layers; i++) {
            list.add(LiquidEntry.of(liquid));
        }
        Item container = ItemUtils.getContainerItem(stack);
        if (container == Items.AIR && stack.is(ModTags.WATER_BUCKETS)) {
            container = Items.BUCKET; // ведро из мода с водой возвращает пустое ведро
        }
        if (container == Items.AIR) {
            container = DrinkDetector.container(stack).getItem(); // тара напитка из любого мода
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
            if (container != Items.AIR) {
                ItemUtils.getItemToLivingEntity(player, container.getDefaultInstance());
            }
        }
        if (firstLiquid && this.status == IPot.COOKING) {
            this.kcuisine$baseTicks += kcuisine$liquidBonusSeconds() * 20;
        }
        level.playSound(null, this.kcuisine$self().getBlockPos(), SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        this.kcuisine$self().refresh();
        return true;
    }

    // ------------------------------------------------------------ тик: готовка без масла

    /** Без масла вок ждёт ингредиентов бесконечно (в оригинале без масла тикера нет вообще). */
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void kcuisine$guardTick(Level level, CallbackInfo ci) {
        if (!CuisineConfig.WOK_ENABLED.get()) {
            return;
        }
        if (this.status == IPot.BURNT && this.currentTick > 50 && level.getGameTime() % 4 == 0) {
            this.kcuisine$smoke(level); // дальше (последние 2,5 с) дымит оригинал
        }
        if (this.kcuisine$convertLegacyLid(level)) {
            ci.cancel(); // блок заменён покрытым воком: эта BlockEntity больше не действует
            return;
        }
        this.kcuisine$tickHeat(level);
        if (this.kcuisine$watchdog(level)) {
            ci.cancel(); // состояние было нерабочим и сброшено
            return;
        }
        if (this.status == IPot.BURNT && this.carrier.test(new ItemStack(Items.GLASS_BOTTLE))) {
            this.carrier = Ingredient.of(Items.BOWL); // забытый на огне соус сгорает обычной миской, а не бутылкой
        }
        if (this.status == IPot.PUT_INGREDIENT && !this.kcuisine$blockOil()) {
            this.kcuisine$autoStart(level);
            ci.cancel();
        } else if (this.status == IPot.PUT_INGREDIENT && CuisineConfig.INSTANT_COOK_START.get()) {
            this.kcuisine$autoStart(level); // вок с маслом: при instantCookStart готовка стартует без удара лопаткой
            if (this.status == IPot.COOKING) {
                ci.cancel();
            }
        }
    }

    /**
     * Самозапуск готовки без удара лопаткой. Срабатывает, когда над огнём лежит хотя бы один ингредиент и выполняется одно из:
     * фритюр (4-5 слоёв жира, помешивать нечего), крышка, положенная на вок с водой (томление начинается сразу), или включён
     * конфиг instantCookStart. Обычная жарка на масле по-прежнему стартует ударом лопатки (если конфиг выключен).
     */
    @Unique
    private void kcuisine$autoStart(Level level) {
        boolean deep = this.kcuisine$deepFrying();
        boolean simmer = SimmeringLogic.wokSimmers(SimmeringLogic.liquidLayers(this.kcuisine$liquids()), this.kcuisine$hasLid());
        if (!(deep || simmer || CuisineConfig.INSTANT_COOK_START.get()) || !this.kcuisine$self().hasHeatSource(level)) {
            return;
        }
        for (ItemStack stack : this.inputs) {
            if (!stack.isEmpty()) {
                this.startCooking(level);
                if (this.status == IPot.COOKING && !deep) {
                    this.kcuisine$flips = 1; // как первый удар лопаткой: следующие удары уже считаются помешиваниями
                    this.kcuisine$sinceFlip = 0;
                }
                return;
            }
        }
    }

    // ------------------------------------------------------------ приправы во время готовки (SeasoningVessel)

    /** Приправы, добавленные в вок за эту готовку (соусы, специи, рубленая зелень), переносятся в блюдо при выдаче. */
    @Unique private final Seasoning kcuisine$seasoning = new Seasoning();

    @Override
    public Seasoning kcuisine$seasoning() {
        return this.kcuisine$seasoning;
    }

    @Override
    public boolean kcuisine$canSeasonNow() {
        return this.status == IPot.COOKING && !this.kcuisine$sauce && !this.kcuisine$beurre && !this.kcuisine$inputsEmpty();
    }

    @Override
    public float kcuisine$cookProgress() {
        return this.kcuisine$slots.average(this.inputs);
    }

    @Override
    public boolean kcuisine$isSweetDish() {
        return IngredientRules.isSweet(this.inputs);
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

    // ------------------------------------------------------------ старт готовки

    @Inject(method = "startCooking", at = @At("HEAD"))
    private void kcuisine$beforeStart(Level level, CallbackInfo ci) {
        this.kcuisine$custom = false;
        // нарезка нашего мода (cut_food) на время подбора рецепта становится исходным продуктом с cut_type:
        // рецепты и оценка набора ингредиентов Kaleidoscope видят оригиналы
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
    }

    /** После подбора рецепта возвращаем нарезку на место: в воке она красится по готовности. */
    @Inject(method = "startCooking", at = @At("RETURN"))
    private void kcuisine$restoreCutFood(Level level, CallbackInfo ci) {
        if (this.kcuisine$swapped == null) {
            return;
        }
        for (int i = 0; i < this.kcuisine$swapped.length && i < this.inputs.size(); i++) {
            if (this.kcuisine$swapped[i] != null) {
                this.inputs.set(i, this.kcuisine$swapped[i]);
            }
        }
        this.kcuisine$swapped = null;
    }

    /** Нет рецепта: вместо «подозрительного жаркого» готовим своё блюдо. */
    @Inject(method = "applySuspiciousRecipe", at = @At("HEAD"), cancellable = true)
    private void kcuisine$customInsteadOfSuspicious(CallbackInfo ci) {
        if (!CuisineConfig.WOK_ENABLED.get()) {
            return;
        }
        this.kcuisine$markCustom();
        ci.cancel();
    }

    /** Своё блюдо вместо рецепта Kaleidoscope: заглушка в миске, настоящее блюдо собирается при выдаче. */
    @Unique
    private void kcuisine$markCustom() {
        this.kcuisine$custom = true;
        this.carrier = Ingredient.of(Items.BOWL);
        this.result = new ItemStack(ModItems.DISH.get());
        this.currentTick = 200;
        this.stirFryCount = 0;
        this.status = IPot.COOKING;
        this.kcuisine$self().refresh();
    }

    @Inject(method = "startCooking", at = @At("RETURN"))
    private void kcuisine$afterStart(Level level, CallbackInfo ci) {
        if (!CuisineConfig.WOK_ENABLED.get() || this.status != IPot.COOKING) {
            return;
        }
        this.kcuisine$beurre = false;
        this.kcuisine$sauce = false;
        this.kcuisine$sauceReady = false;
        this.kcuisine$sauceTicks = 0;
        this.kcuisine$sauceStirs = 0;
        this.kcuisine$sauceSince = 0;
        this.kcuisine$sauceCycle = 0;
        this.kcuisine$sauceRest = 0;
        this.kcuisine$sauceFlash = 0;
        this.kcuisine$sauceSpoil = 0;
        this.kcuisine$detectSpecialMode();
        // KC записал в currentTick время рецепта: используем его как относительную скорость блюда
        int recipeTime = this.kcuisine$custom ? 200 : this.currentTick;
        float timeFactor = Mth.clamp(recipeTime / 200.0F, 0.5F, 2.0F);
        int bonusSeconds = this.kcuisine$hasOil() ? CuisineConfig.OIL_BONUS_SECONDS.get() : CuisineConfig.NO_OIL_BONUS_SECONDS.get();
        if (this.kcuisine$hasWaterLiquid()) {
            bonusSeconds += kcuisine$liquidBonusSeconds();
        }
        int seconds = CuisineConfig.COOK_SECONDS.get() + bonusSeconds + CuisineConfig.TIME_ADJUST_SECONDS.get()
                + CookingModel.extraSeconds(!this.kcuisine$liquids().isEmpty());
        this.kcuisine$baseTicks = Math.max(100, Math.round(seconds * 20 * timeFactor)) + CookingModel.STATION_EXTRA_TICKS;

        // скорость = среднее по формам нарезки, взвешенное сытностью продукта
        this.kcuisine$cutRate = 1.0F; // скорость нарезки и типа продукта учитывается по слотам (SlotCooking.speed)
        this.kcuisine$slots.clear();

        this.kcuisine$progress = 0.0F;
        this.kcuisine$sinceFlip = 0;
        this.kcuisine$flips = 0;
        this.kcuisine$scorch = 0;
        this.kcuisine$totalTicks = 0;
        this.kcuisine$lastStage = CookingModel.STAGE_RAW;
        this.kcuisine$stage = CookingModel.STAGE_RAW;
        this.stirFryCount = 0;
        this.currentTick = CookingModel.KEEP_ALIVE_TICKS;
        this.kcuisine$self().refresh();
    }

    // ------------------------------------------------------------ готовка в процентах (только сервер)

    @Inject(method = "tickCooking", at = @At("HEAD"), cancellable = true)
    private void kcuisine$tickCooking(Level level, RandomSource random, CallbackInfo ci) {
        if (!CuisineConfig.WOK_ENABLED.get()) {
            return;
        }
        ci.cancel(); // оригинальный таймер и проверку переворотов не выполняем

        if (this.currentTick < 40) {
            this.currentTick = CookingModel.KEEP_ALIVE_TICKS;
        }
        this.kcuisine$totalTicks++;
        if (!this.kcuisine$beurre && !this.kcuisine$sauce) {
            this.kcuisine$detectSpecialMode(); // последний слой могли долить уже после первого удара лопаткой
        }
        this.kcuisine$sinceFlip++; // интервал между ударами считается и у соусов, иначе помешивания перестанут засчитываться
        if (this.kcuisine$sauce || this.kcuisine$beurre) {
            this.kcuisine$tickSauce(level);
            return;
        }
        // во фритюре продукты погружены в жир целиком: переворачивать и помешивать не нужно, перегрева нет, нагрев быстрее
        boolean deep = this.kcuisine$deepFrying();
        int window = CuisineConfig.FLIP_WINDOW_SECONDS.get() * 20;
        if (!deep && this.kcuisine$sinceFlip > window) {
            this.kcuisine$scorch++;
        }
        // чем дольше не переворачивали, тем сильнее перегрев (до x2)
        float stress = deep ? 1.0F : 1.0F + Mth.clamp((this.kcuisine$sinceFlip - window) / 100.0F, 0.0F, 1.0F);
        boolean oil = this.kcuisine$hasOil();
        float oilRate = oil ? CuisineConfig.OIL_HEAT.get().floatValue() : CuisineConfig.NO_OIL_HEAT.get().floatValue();
        if (deep) {
            oilRate *= 1.15F;
        }
        // каждое помешивание немного замедляет нагрев (не ниже 60%)
        float stirSlow = deep ? 1.0F : Math.max(0.6F, 1.0F - 0.05F * this.kcuisine$stirs());

        // томление (SimmeringLogic): ровно один слой жидкости и крышка; греется в 2.5 раза медленнее обычной готовки с жидкостью,
        // вода выкипает, помешивать не нужно. Как только условия нарушены (крышку сняли, слой долили или выкипел), готовка обычная
        boolean simmering = SimmeringLogic.wokSimmers(SimmeringLogic.liquidLayers(this.kcuisine$liquids()), this.kcuisine$hasLid());
        if (simmering) {
            this.kcuisine$simmer(level);
        }
        float lidRate = simmering ? SimmeringLogic.SPEED_FACTOR : 1.0F;
        // каждый ингредиент греется со своей скоростью (нарезка, тип продукта), общая стадия — среднее по слотам
        // слот, дошедший под крышкой до «готово», получает 5 секунд защиты (держится на месте, и под крышкой, и после её снятия)
        // без масла и меньше минимума помешиваний еда не прожаривается с обеих сторон: после «готово» она быстро подгорает до
        // полусгоревшего состояния (а не мгновенно сгорает), чтобы игрок видел, зачем переворачивать. Не касается томлёного:
        // слоты, прошедшие томление под крышкой, после снятия крышки идут к пережарке постепенно
        boolean unstirred = !oil && !deep && !simmering && this.kcuisine$stirs() < CuisineConfig.MIN_STIRS.get()
                && !this.kcuisine$slots.anySimmered(this.inputs);
        this.kcuisine$slots.advance(this.inputs, 100.0F / this.kcuisine$baseTicks * oilRate * stress * stirSlow * lidRate,
                simmering ? CookingModel.SIMMER_MEAT_GRACE_SECONDS * 20 : 0, simmering, unstirred);
        this.kcuisine$progress = this.kcuisine$slots.average(this.inputs);

        // всё блюдо пропало, когда доля порченого перевалила за 70%: отдельный сгоревший слот лишь снижает питательность
        if (this.kcuisine$slots.penaltyFor(this.inputs, oil || this.kcuisine$fatLayers() > 0, this.kcuisine$burnForgiveness()).ruined()) {
            this.kcuisine$burn(level);
            return;
        }
        if (this.kcuisine$totalTicks % 5 == 0) {
            this.kcuisine$updateDoneness();
        }
        if (this.kcuisine$totalTicks % 10 == 0) {
            this.kcuisine$self().refresh(); // индикаторы готовности по слотам у прицела
        }
        int stage = CookingModel.stage(this.kcuisine$progress);
        if (stage != this.kcuisine$lastStage) {
            this.kcuisine$lastStage = stage;
            this.kcuisine$stage = stage;
            if (stage == CookingModel.STAGE_PERFECT) {
                level.playSound(null, this.kcuisine$self().getBlockPos(), SoundEvents.NOTE_BLOCK_CHIME.value(),
                        SoundSource.BLOCKS, 1.0F, 1.6F);
            } else if (stage == CookingModel.STAGE_OVER) {
                level.playSound(null, this.kcuisine$self().getBlockPos(), SoundEvents.NOTE_BLOCK_BASS.value(),
                        SoundSource.BLOCKS, 1.0F, 0.6F);
            }
            this.kcuisine$self().refresh();
        }
        if (this.kcuisine$totalTicks % 10 == 0 && level instanceof ServerLevel serverLevel) {
            this.kcuisine$particles(serverLevel, random, stage);
        }
    }

    /**
     * Для окраски нарезки (сырое -> готовое -> чёрное) каждой cut_food в воке выставляется степень готовности
     * ступенями по 4%; это не отображается как число — только как цвет предмета.
     */
    @Unique
    private void kcuisine$updateDoneness() {
        for (int i = 0; i < this.inputs.size(); i++) {
            ItemStack stack = this.inputs.get(i);
            int doneness = Math.round(this.kcuisine$slots.get(i) / 4.0F) * 4;
            if (stack.is(ModItems.CUT_FOOD.get())) {
                Integer current = stack.get(ModComponents.DONENESS.get());
                if (current == null || current != doneness) {
                    stack.set(ModComponents.DONENESS.get(), doneness);
                }
            }
        }
    }

    /** Помешивания без учёта первого удара лопаткой (он только запускает готовку). */
    @Unique
    private int kcuisine$stirs() {
        return Math.max(0, this.kcuisine$flips - 1);
    }

    @Unique
    private void kcuisine$burn(Level level) {
        PotBlockEntity self = this.kcuisine$self();
        this.kcuisine$updateDoneness();
        // сгоревшее — всегда своё обугленное блюдо в миске (никогда «тёмная кулинария»), в том числе у блюд по рецепту
        this.kcuisine$custom = true;
        this.carrier = Ingredient.of(Items.BOWL);
        this.status = IPot.BURNT;
        this.kcuisine$stage = CookingModel.STAGE_BURNT;
        this.currentTick = CookingModel.BURNT_TICKS;
        level.playSound(null, self.getBlockPos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.6F);
        BlockState state = level.getBlockState(self.getBlockPos());
        level.setBlockAndUpdate(self.getBlockPos(), state.setValue(PotBlock.SHOW_OIL, false));
        this.kcuisine$smoke(level);
        self.refresh();
    }

    /**
     * Дым сгоревшего блюда с полной силой сразу, а не только в последние секунды таймера (как в оригинале:
     * там число частиц растёт по мере истечения currentTick). Забрать блюдо миской можно в любой момент.
     */
    @Unique
    private void kcuisine$smoke(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            BlockPos pos = this.kcuisine$self().getBlockPos();
            serverLevel.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5,
                    10, 0.0, 0.0, 0.0, 0.05);
        }
    }

    @Unique
    private void kcuisine$particles(ServerLevel level, RandomSource random, int stage) {
        BlockPos pos = this.kcuisine$self().getBlockPos();
        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
        double y = pos.getY() + 0.25;
        switch (stage) {
            case CookingModel.STAGE_PERFECT -> level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 1, 0.1, 0.1, 0.1, 0.0);
            case CookingModel.STAGE_OVER -> level.sendParticles(ParticleTypes.SMOKE, x, y, z, 2, 0.1, 0.05, 0.1, 0.02);
            default -> level.sendParticles(ModParticles.COOKING.get(), x, y, z, 1, 0.1, 0.05, 0.1, 0.0);
        }
    }

    // ------------------------------------------------------------ переворот лопаткой

    /** seed вока на входе в onShovelHit: Kaleidoscope 1.8.0 меняет его при каждом удачном ударе и не меняет, если удар отменён событием. */
    @Unique private long kcuisine$seedBeforeHit;

    @Inject(method = "onShovelHit", at = @At("HEAD"))
    private void kcuisine$rememberSeed(Level level, LivingEntity user, ItemStack shovel, CallbackInfo ci) {
        this.kcuisine$seedBeforeHit = this.kcuisine$self().seed;
    }

    @Inject(method = "onShovelHit", at = @At("RETURN"))
    private void kcuisine$countFlip(Level level, LivingEntity user, ItemStack shovel, CallbackInfo ci) {
        if (!level.isClientSide && this.kcuisine$self().seed == this.kcuisine$seedBeforeHit) {
            return; // удар отменён PotShovelHitEvent.Pre (чужой мод): переворота не было, не считаем
        }
        this.kcuisine$registerFlip(level, user);
    }

    /**
     * Переворот от редстоуна (Kaleidoscope 1.8.0: stirFryByRedstone, воронки и поршни без игрока) считается так же, как удар
     * лопаткой: помешивания идут в зачёт готовки, соусы и бёр-монте реагируют на них.
     */
    @Inject(method = "stirFryByRedstone", at = @At("RETURN"))
    private void kcuisine$countRedstoneFlip(Level level, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            this.kcuisine$registerFlip(level, null);
        }
    }

    /**
     * Автоматизация Kaleidoscope 1.8.0 (воронка, раздатчик: canInsertIngredient / absorbIngredient / insertIngredient) кладёт
     * ингредиенты в обход addIngredient, где стоит наш строгий фильтр: тот же фильтр действует и для неё.
     */
    @Inject(method = "canInsertIngredient", at = @At("RETURN"), cancellable = true, require = 0)
    private void kcuisine$filterAutomation(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Level level = this.kcuisine$self().getLevel();
        if (cir.getReturnValueZ() && CuisineConfig.WOK_ENABLED.get() && level != null && !WokFilter.isAllowed(level, stack)) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private void kcuisine$registerFlip(Level level, @Nullable LivingEntity user) {
        if (!CuisineConfig.WOK_ENABLED.get() || this.status != IPot.COOKING) {
            return;
        }
        if (this.kcuisine$flips > 0 && this.kcuisine$sinceFlip < CookingModel.MIN_FLIP_INTERVAL) {
            return; // слишком часто — не считается
        }
        this.kcuisine$flips++;
        this.kcuisine$sinceFlip = 0;
        this.kcuisine$scorch = Math.max(0, this.kcuisine$scorch - 20);
        if (!this.kcuisine$beurre && !this.kcuisine$sauce) {
            this.kcuisine$detectSpecialMode();
        }
        if (this.kcuisine$sauce || this.kcuisine$beurre) {
            this.kcuisine$onSauceStir(level, user);
        }
    }

    // ------------------------------------------------------------ выдача блюда

    /**
     * Блюдо можно снять в любой момент готовки подходящей ёмкостью. Перед оригинальной логикой выдачи
     * собираем итоговый результат и переводим вок в FINISHED, дальше всё делает Kaleidoscope.
     *
     * Выдача атомарна: итог фиксируется только если уже проверено всё, что проверит оригинал (ёмкость и её количество).
     * Раньше при нехватке мисок вок необратимо переходил в «готово» и без выдачи доживал таймер (40 с готово + 20 с
     * сгорело) — то самое «не даёт зачерпнуть около минуты». Клиент ничего не предсказывает: оригинальное предсказание
     * (reset(), смена состояния блока, уменьшение стека) расходилось с сервером, когда тот отказывал.
     */
    @Inject(method = "takeOutProduct", at = @At("HEAD"), cancellable = true)
    private void kcuisine$beforeTakeOut(Level level, LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!CuisineConfig.WOK_ENABLED.get()) {
            return;
        }
        if ((this.kcuisine$sauce || this.kcuisine$beurre) && this.status == IPot.COOKING) {
            this.kcuisine$takeOutSauce(level, user, stack, cir);
            return;
        }
        boolean cooking = this.status == IPot.COOKING;
        boolean burnt = this.status == IPot.BURNT;
        boolean finished = this.status == IPot.FINISHED;
        if (!cooking && !burnt && !finished) {
            return;
        }
        // блюдо с водой или другой жидкостью (под крышкой и без неё) всегда набирается миской, какая бы тара ни была записана
        boolean scoopsLiquid = stack.is(Items.BOWL) && !this.kcuisine$liquids().isEmpty();
        // Рецепт Kaleidoscope без тары (один кусок мяса, рыбы, яйцо...) отдаётся только лопаткой, а миска раньше принималась лишь
        // после добавления лишнего ингредиента (он превращал блюдо в своё). Теперь миска берёт любое блюдо с ингредиентами в воке.
        boolean recipeBowl = cooking && !this.kcuisine$custom && this.carrier.isEmpty() && stack.is(Items.BOWL)
                && !this.kcuisine$inputsEmpty();
        boolean validTool = scoopsLiquid || recipeBowl || (this.carrier.isEmpty()
                ? (stack.is(TagMod.KITCHEN_SHOVEL) && (!(user instanceof Player p) || p.isSecondaryUseActive()))
                : this.carrier.test(stack));
        if (level.isClientSide) {
            if (validTool) {
                cir.setReturnValue(true); // исход решает сервер; здесь только взмах руки
            }
            return;
        }
        if (scoopsLiquid && !this.carrier.test(stack)) {
            this.carrier = Ingredient.of(Items.BOWL); // дальше и наш сборщик, и оригинал видят миску как верную тару
        }
        // готовое блюдо (FINISHED) и обычное сгоревшее выдаёт оригинал; нашего сборщика требуют только COOKING и свой BURNT
        if (!validTool || finished || (burnt && !this.kcuisine$custom)) {
            return;
        }
        // Клик подходящей тарой всегда поглощается: если блюдо нельзя выдать сейчас, оно продолжает готовиться, а клик не
        // «проваливается» в добавление ингредиента (миска не ингредиент, сообщение об этом затирало бы подсказку).
        if (cooking && this.kcuisine$progress < CookingModel.MIN_SERVABLE) {
            if (user instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.pot.too_early"), true);
            }
            cir.setReturnValue(true);
            return;
        }
        if (!this.carrier.isEmpty() && cooking && stack.getCount() < this.result.getCount()) {
            if (user instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("tip.kaleidoscope_cookery.pot.carrier_count_not_enough",
                        this.result.getCount(), this.carrier.getItems()[0].getHoverName()), true);
            }
            cir.setReturnValue(true); // ничего не фиксируем: блюдо продолжает готовиться
            return;
        }
        if (recipeBowl) {
            this.kcuisine$convertRecipeToCustom(); // миска: рецепт без тары становится своим блюдом в миске (после проверки «рано»)
        }
        this.kcuisine$finalize(level, burnt);
        if (!burnt && user instanceof ServerPlayer player) {
            ChefSkill.applyDishBonus(this.result, player); // бонус навыка шефа и опыт за приготовленное блюдо
            ChefSkill.addXp(player, 5);
        }
    }

    /** Сколько сгоревших ингредиентов прощает сахар из приправ этой готовки (до 2, если ингредиентов меньше 5), иначе 0. */
    @Unique
    private int kcuisine$burnForgiveness() {
        return this.kcuisine$seasoning.burnForgiveness(SlotCooking.filled(this.inputs));
    }

    /** Блюдо по рецепту без тары переходит в своё блюдо в миске; готовность, жидкости и ингредиенты остаются как есть. */
    @Unique
    private void kcuisine$convertRecipeToCustom() {
        this.kcuisine$custom = true;
        this.carrier = Ingredient.of(Items.BOWL);
        this.result = new ItemStack(ModItems.DISH.get());
        this.stirFryCount = 0;
        this.kcuisine$self().setChanged();
    }

    @Unique
    private void kcuisine$finalize(Level level, boolean charred) {
        PotBlockEntity self = this.kcuisine$self();
        List<ItemStack> filled = new ArrayList<>();
        for (ItemStack stack : this.inputs) {
            if (!stack.isEmpty()) {
                filled.add(CutFoodItem.resolve(stack)); // нарезка -> исходный продукт с cut_type
            }
        }
        boolean oil = this.kcuisine$hasOil();
        // порча по сгоревшим ингредиентам: минус голод, потолок, яд или полная порча (уголь)
        int forgiven = this.kcuisine$burnForgiveness(); // сахар прощает до 2 сгоревших ингредиентов при составе меньше 5
        SlotCooking.Penalty penalty = this.kcuisine$slots.servingPenalty(this.inputs, oil || this.kcuisine$fatLayers() > 0, forgiven);
        charred |= penalty.ruined();
        // качество строго по скрытому «усилию» повара (Effort): число нигде не показывается
        boolean deepFried = this.kcuisine$deepFrying();
        Technique tier = Effort.tier(new Effort.Input(filled, this.inputs, this.kcuisine$slots, this.kcuisine$liquids(),
                this.kcuisine$seasoning, oil, deepFried, this.kcuisine$fatLayers(), false, level.getGameTime()));
        float technique = Effort.scoreOf(tier);
        int fat = this.kcuisine$fatLayers();

        if (this.kcuisine$custom) {
            CookMethod method = this.kcuisine$deepFrying() ? CookMethod.DEEP_FRIED : CookMethod.FRIED;
            this.result = CustomDish.build(filled, this.kcuisine$slots.averageForgiving(this.inputs, forgiven), oil, technique, tier, charred,
                    this.kcuisine$nutritionCap(oil), method, fat, penalty);
            boolean understirred = !this.kcuisine$deepFrying() && this.kcuisine$stirs() < CuisineConfig.MIN_STIRS.get();
            CustomDish.withTraits(this.result, DishTraits.of(filled, oil, understirred, this.kcuisine$hasWaterLiquid()));
            this.kcuisine$applySimmerBonus(this.result);
            this.carrier = Ingredient.of(Items.BOWL);
        } else {
            ItemStack dish = this.result.copy();
            dish.set(ModComponents.TECHNIQUE.get(), tier);
            StuffyFuns.attach(dish, filled); // скрытый состав шуточных ингредиентов (Stuffy'n'Funs)
            this.result = dish;
        }
        this.kcuisine$applyFlavor(this.result, filled);
        this.kcuisine$seasoning.applyTo(this.result, level.getGameTime()); // соусы, специи и зелень, добавленные во время готовки
        FoodEffects.rewardMasterBudget(this.result); // «Шедевр» с полным бюджетом добавок: «Сытый щит»
        QualityWarmth.apply(this.result); // «Тепло» за два высших уровня качества
        this.kcuisine$applyRedHotBonus(this.result, penalty, charred);

        this.status = IPot.FINISHED;
        this.currentTick = CookingModel.TAKEOUT_TICKS;
        BlockState state = level.getBlockState(self.getBlockPos());
        level.setBlockAndUpdate(self.getBlockPos(), state.setValue(PotBlock.SHOW_OIL, false));
        self.setChanged();
    }

    /** С маслом, но меньше минимума помешиваний — питательность не выше заданного предела (иначе без предела: -1). */
    @Unique
    private int kcuisine$nutritionCap(boolean oil) {
        return oil && !this.kcuisine$deepFrying() && this.kcuisine$stirs() < CuisineConfig.MIN_STIRS.get()
                ? CuisineConfig.UNDERSTIRRED_NUTRITION_CAP.get() : -1;
    }

    /**
     * Жидкости меняют вкус и эффекты любого блюда: добавка применяется при употреблении (LiquidFlavorEvents). Каждая
     * жидкость даёт не больше одного эффекта в пределах скрытого бюджета добавок (AdditiveBudget), сверх него только насыщение.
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
            // блюдо Kaleidoscope: бонусные эффекты редких ингредиентов (у наших блюд они уже внутри FOOD), не больше maxIngredientEffects
            List<MobEffectInstance> ingredientEffects = new ArrayList<>();
            Technique dishTier = dish.get(ModComponents.TECHNIQUE.get());
            for (ItemStack ingredient : filled) { // обычные эффекты ingredient_modifiers идут любому блюду, эффекты мода только «Отличному» и «Шедевру»
                ingredientEffects.addAll(FoodEffects.allowedFor(dishTier, IngredientModifiers.server(ingredient.getItem()).effects()));
            }
            effects.addAll(FoodEffects.limit(ingredientEffects, CuisineConfig.MAX_INGREDIENT_EFFECTS.get()));
        }
        AdditiveBudget.LiquidTotals liquidTotals = AdditiveBudget.ofLiquids(this.kcuisine$liquids(), dish.get(ModComponents.TECHNIQUE.get()));
        effects.addAll(liquidTotals.effects());
        int cap = this.kcuisine$custom ? -1 : this.kcuisine$nutritionCap(this.kcuisine$hasOil());
        if (!effects.isEmpty() || liquidTotals.nutrition() != 0 || liquidTotals.saturation() != 0.0F
                || liquidTotals.extraSaturation() > 0.0F || liquidTotals.points() > 0 || cap >= 0) {
            dish.set(ModComponents.LIQUID_FLAVOR.get(), new LiquidFlavor(FoodEffects.merge(effects), liquidTotals.nutrition(),
                    liquidTotals.saturation(), cap, liquidTotals.extraSaturation(), liquidTotals.points(),
                    kcuisine$mixedCeiling(dish, liquidTotals.hasMixed())));
        }
        DishCaps.enforce(dish); // твёрдая часть и добавки вместе не выше потолка ступени (11 / 16 / 25)
    }

    /** Перед выдачей блюда игроку предлагаем дать название (обе ветки выдачи вызывают ItemUtils.getItemToLivingEntity). */
    @ModifyArgs(method = {"takeOutWithoutCarrier", "takeOutWithCarrier"},
            at = @At(value = "INVOKE",
                    target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/util/ItemUtils;getItemToLivingEntity("
                            + "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private void kcuisine$nameDish(Args args) {
        if (!CuisineConfig.WOK_ENABLED.get() || !(args.get(0) instanceof ServerPlayer player)) {
            return;
        }
        ItemStack dish = args.get(1);
        if (dish.isEmpty() || dish.is(FoodBiteRegistry.getItem(FoodBiteRegistry.DARK_CUISINE))) {
            return; // тёмную кулинарию не называем
        }
        if (this.kcuisine$redHotDish) {
            this.kcuisine$redHotDish = false;
            ModAdvancements.award(player, ModAdvancements.THAI_TRICK); // блюдо приготовлено на раскалённом воке
        }
        if (dish.is(ModItems.DISH.get())) {
            ModAdvancements.award(player, ModAdvancements.OWN_MENU); // своё блюдо, не из готового рецепта
        }
        if (dish.is(ModItems.DISH.get()) || dish.getItem() instanceof SauceBottleItem || CuisineConfig.NAME_RECIPE_DISHES.get()) {
            Naming.beginNaming(player, dish, "");
        }
    }

    // ------------------------------------------------------------ строгий фильтр ингредиентов

    @Inject(method = "addIngredient", at = @At("HEAD"), cancellable = true)
    private void kcuisine$filterIngredient(Level level, LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!CuisineConfig.WOK_ENABLED.get() || this.status != IPot.PUT_INGREDIENT || stack.isEmpty()) {
            return;
        }
        if (!WokFilter.isAllowed(level, stack)) {
            if (user instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.pot.not_food"), true);
            }
            cir.setReturnValue(false);
        }
    }

    /**
     * Ингредиенты можно добавлять в любой момент готовки: медленные кладут первыми, нежные и мелко нарезанные позже, чтобы все
     * слоты дошли до «готово» одновременно. Новый слот начинает с сырого, остальные продолжают греться.
     * Недоступно под крышкой и у соусов (у них фиксированный состав).
     */
    @Inject(method = "addIngredient", at = @At("HEAD"), cancellable = true)
    private void kcuisine$addWhileCooking(Level level, LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!CuisineConfig.WOK_ENABLED.get() || this.status != IPot.COOKING || stack.isEmpty()
                || this.kcuisine$hasLid() || this.kcuisine$sauce || this.kcuisine$beurre) {
            return;
        }
        if (this.carrier.test(stack) || stack.is(Items.BOWL)) {
            cir.setReturnValue(false); // тара выдачи никогда не ингредиент: молча отказываем, без сообщения «не ингредиент»
            return;
        }
        if (!WokFilter.isAllowed(level, stack)) {
            if (user instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.pot.not_food"), true);
            }
            cir.setReturnValue(false);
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
            level.playSound(null, this.kcuisine$self().getBlockPos(), SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 1.0F, 0.5F);
            this.kcuisine$self().setChanged();
            this.kcuisine$self().refresh();
            cir.setReturnValue(true);
            return;
        }
        cir.setReturnValue(false);
    }

    // ------------------------------------------------------------ сброс и сохранение

    @Inject(method = "reset", at = @At("HEAD"))
    private void kcuisine$reset(CallbackInfo ci) {
        this.kcuisine$seasoning.clear();
        this.kcuisine$progress = 0.0F;
        this.kcuisine$slots.clear();
        this.kcuisine$simmerTicks = 0;
        this.kcuisine$stage = 0;
        this.kcuisine$sinceFlip = 0;
        this.kcuisine$flips = 0;
        this.kcuisine$scorch = 0;
        this.kcuisine$totalTicks = 0;
        this.kcuisine$custom = false;
        this.kcuisine$lastStage = 0;
        this.kcuisine$liquids().clear();
        this.kcuisine$beurre = false;
        this.kcuisine$sauce = false;
        this.kcuisine$sauceReady = false;
        this.kcuisine$sauceTicks = 0;
        this.kcuisine$sauceStirs = 0;
        this.kcuisine$sauceSince = 0;
        this.kcuisine$sauceCycle = 0;
        this.kcuisine$sauceRest = 0;
        this.kcuisine$sauceFlash = 0;
        this.kcuisine$sauceSpoil = 0;
    }

    /**
     * Оригинальный reset() синхронизирует клиентов только через смену состояния блока (HAS_OIL true -> false).
     * При готовке без масла состояние не меняется, клиент не получал обновление и продолжал рисовать блюдо в воке.
     */
    @Inject(method = "reset", at = @At("TAIL"))
    private void kcuisine$syncAfterReset(CallbackInfo ci) {
        PotBlockEntity self = this.kcuisine$self();
        if (self.getLevel() != null && !self.getLevel().isClientSide) {
            self.refresh();
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void kcuisine$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        this.kcuisine$seasoning.save(tag);
        tag.putInt("KcuHeat", this.kcuisine$heat);
        tag.putInt("KcuRedLeft", this.kcuisine$redLeft);
        tag.putBoolean("KcuRedDish", this.kcuisine$redHotDish);
        tag.putFloat("KcuProgress", this.kcuisine$progress);
        tag.putIntArray("KcuSlots", this.kcuisine$slots.toPercents());
        tag.putIntArray("KcuGrace", this.kcuisine$slots.graceState());
        tag.putInt("KcuBaseTicks", this.kcuisine$baseTicks);
        tag.putFloat("KcuCutRate", this.kcuisine$cutRate);
        tag.putInt("KcuSinceFlip", this.kcuisine$sinceFlip);
        tag.putInt("KcuFlips", this.kcuisine$flips);
        tag.putInt("KcuScorch", this.kcuisine$scorch);
        tag.putBoolean("KcuCustom", this.kcuisine$custom);
        tag.putBoolean("KcuBeurre", this.kcuisine$beurre);
        tag.putBoolean("KcuSauce", this.kcuisine$sauce);
        tag.putBoolean("KcuSauceReady", this.kcuisine$sauceReady);
        tag.putInt("KcuSauceTicks", this.kcuisine$sauceTicks);
        tag.putInt("KcuSauceStirs", this.kcuisine$sauceStirs);
        tag.putInt("KcuSauceSince", this.kcuisine$sauceSince);
        tag.putInt("KcuSauceCycle", this.kcuisine$sauceCycle);
        tag.putInt("KcuSauceRest", this.kcuisine$sauceRest);
        tag.putInt("KcuSauceFlash", this.kcuisine$sauceFlash);
        tag.putInt("KcuSauceSpoil", this.kcuisine$sauceSpoil);
        tag.putInt("KcuSimmer", this.kcuisine$simmerTicks);
        ListTag list = new ListTag();
        for (LiquidEntry entry : this.kcuisine$liquids()) {
            list.add(entry.save());
        }
        tag.put("KcuLiquids", list);
    }

    /**
     * Крышка не должна запускать анимацию переворота. Рендер Kaleidoscope подбрасывает продукты, когда seed вока меняется, а при
     * надевании крышки блок заменяется (новая BlockEntity со свежим seed из конструктора, потом приходят сохранённые данные со старым
     * seed): клиент видел смену seed и играл анимацию помешивания. Первая загрузка данных в новую BlockEntity теперь просто
     * запоминает seed как уже показанный; настоящие удары лопаткой меняют seed на сервере позже и анимируются как обычно.
     */
    @Unique private boolean kcuisine$seedShown;

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void kcuisine$syncSeedWithoutFlip(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (!this.kcuisine$seedShown) {
            this.kcuisine$seedShown = true;
            PotBlockEntity self = this.kcuisine$self();
            self.animationData.preSeed = self.seed;
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void kcuisine$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        // чтение никогда не роняет загрузку чанка: в сосуде могут лежать жидкости и продукты удалённых модов
        SafeNbt.run("состояние вока", () -> this.kcuisine$loadState(tag));
    }

    @Unique
    private void kcuisine$loadState(CompoundTag tag) {
        SafeNbt.run("приправы", () -> this.kcuisine$seasoning.load(tag));
        this.kcuisine$baseTicks = tag.contains("KcuBaseTicks") ? Math.max(1, tag.getInt("KcuBaseTicks")) : 480;
        this.kcuisine$cutRate = tag.contains("KcuCutRate") ? tag.getFloat("KcuCutRate") : 1.0F;
        this.kcuisine$sinceFlip = tag.getInt("KcuSinceFlip");
        this.kcuisine$flips = tag.getInt("KcuFlips");
        this.kcuisine$scorch = tag.getInt("KcuScorch");
        this.kcuisine$custom = tag.getBoolean("KcuCustom");
        this.kcuisine$beurre = tag.getBoolean("KcuBeurre");
        this.kcuisine$sauce = tag.getBoolean("KcuSauce");
        this.kcuisine$sauceReady = tag.getBoolean("KcuSauceReady");
        this.kcuisine$sauceTicks = tag.getInt("KcuSauceTicks");
        this.kcuisine$sauceStirs = tag.getInt("KcuSauceStirs");
        this.kcuisine$sauceSince = tag.getInt("KcuSauceSince");
        this.kcuisine$sauceCycle = tag.getInt("KcuSauceCycle");
        this.kcuisine$sauceRest = tag.getInt("KcuSauceRest");
        this.kcuisine$sauceFlash = tag.getInt("KcuSauceFlash");
        this.kcuisine$sauceSpoil = tag.getInt("KcuSauceSpoil");
        this.kcuisine$legacyLid = tag.getBoolean("KcuLid"); // только старые сохранения: крышка тогда хранилась в BlockEntity
        this.kcuisine$simmerTicks = tag.getInt("KcuSimmer");
        // старые сохранения с «холодным» воком (0) читаются как обычный горячий
        this.kcuisine$heat = tag.getInt("KcuHeat") >= HEAT_RED ? HEAT_RED : HEAT_HOT;
        this.kcuisine$redLeft = tag.getInt("KcuRedLeft");
        this.kcuisine$redHotDish = tag.getBoolean("KcuRedDish");
        this.kcuisine$slots.load(tag.getIntArray("KcuSlots")); // готовность слотов нужна и клиенту (индикаторы у прицела)
        this.kcuisine$slots.loadGraceState(tag.getIntArray("KcuGrace"));
        if (tag.contains("KcuProgress")) {
            // с диска: проценты есть
            this.kcuisine$progress = tag.getFloat("KcuProgress");
            this.kcuisine$stage = this.status == IPot.COOKING ? CookingModel.stage(this.kcuisine$progress) : 0;
        } else {
            // по сети: только ступень
            this.kcuisine$progress = 0.0F;
            this.kcuisine$stage = tag.getInt("KcuStage");
        }
        this.kcuisine$lastStage = this.kcuisine$stage;
        // Kaleidoscope обновляет carrier только если он непустой: после reset() на клиенте оставался старый
        if (!tag.contains("Carrier", Tag.TAG_COMPOUND)) {
            this.carrier = Ingredient.EMPTY;
        }
        List<LiquidEntry> list = this.kcuisine$liquids();
        list.clear();
        for (Tag element : tag.getList("KcuLiquids", Tag.TAG_COMPOUND)) {
            LiquidEntry entry = element instanceof CompoundTag compound ? LiquidEntry.load(compound) : null;
            if (entry != null) {
                list.add(entry);
            }
        }
    }

    // ------------------------------------------------------------ контейнеры предметов в воке

    /**
     * В воке лежат только твёрдые продукты (напитки и жидкости наливаются отдельно), поэтому контейнер предмета
     * (банка, миска) не выдаётся при закладке и не требуется при извлечении: иначе банку консервов нельзя было достать
     * пустой рукой («Use a glass jar») и вок приходилось ломать. Закладка и извлечение теперь симметричны.
     */
    @Redirect(method = {"addIngredient", "containerIsMatch"},
            at = @At(value = "INVOKE",
                    target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/util/ItemUtils;getContainerItem("
                            + "Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/Item;"))
    private Item kcuisine$noContainerSwap(ItemStack stack) {
        return CuisineConfig.WOK_ENABLED.get() ? Items.AIR : ItemUtils.getContainerItem(stack);
    }

    // ------------------------------------------------------------ helpers

    // ------------------------------------------------------------ бёр-монте

    /** Особые режимы вока по составу: бёр-монте (яйца) и овощной соус (мука); иначе обычная готовка. */
    @Unique
    private void kcuisine$detectSpecialMode() {
        this.kcuisine$beurre = this.kcuisine$isBeurreSet();
        this.kcuisine$sauce = !this.kcuisine$beurre && this.kcuisine$isSauceSet();
    }

    /** Налита вода (бутылка, ведро или напиток-вода): тогда масло льётся как жидкость. */
    @Unique
    private boolean kcuisine$hasWaterEntry() {
        return this.kcuisine$liquids().stream().anyMatch(e -> e.kind() == LiquidKind.WATER);
    }

    /** Ровно 3 яйца в слотах и в жидкостях ровно 1 слой воды и 2 слоя масла (ничего другого). */
    @Unique
    private boolean kcuisine$isBeurreSet() {
        int eggs = 0;
        for (ItemStack stack : this.inputs) {
            if (stack.isEmpty()) {
                continue;
            }
            if (!stack.is(ModTags.EGGS)) {
                return false;
            }
            eggs++;
        }
        if (eggs != BEURRE_EGGS) {
            return false;
        }
        int water = 0;
        int oil = 0;
        for (LiquidEntry entry : this.kcuisine$liquids()) {
            if (entry.kind() == LiquidKind.WATER) {
                water++;
            } else if (entry.kind() == LiquidKind.ITEM && BuiltInRegistries.ITEM.get(entry.key()).getDefaultInstance().is(TagMod.OIL)) {
                oil++;
            } else {
                return false;
            }
        }
        return water == BEURRE_WATER_LAYERS && oil == BEURRE_OIL_LAYERS;
    }

    // ------------------------------------------------------------ крышка и томление

    /** Томление: счётчик глубины вкуса и выкипание воды (игрок должен следить и доливать воду). */
    @Unique
    private void kcuisine$simmer(Level level) {
        this.kcuisine$simmerTicks = Math.min(this.kcuisine$simmerTicks + 1, SIMMER_TARGET_TICKS);
        if (this.kcuisine$totalTicks % SIMMER_EVAPORATION_TICKS != 0) {
            return;
        }
        List<LiquidEntry> liquids = this.kcuisine$liquids();
        for (int i = liquids.size() - 1; i >= 0; i--) {
            if (liquids.get(i).kind() == LiquidKind.WATER) {
                liquids.remove(i);
                level.playSound(null, this.kcuisine$self().getBlockPos(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 1.4F);
                this.kcuisine$self().refresh(); // клиент перерисует уровень воды
                return;
            }
        }
    }

    /** Томление углубляет вкус: чем дольше под крышкой, тем выше насыщение и питательность готового блюда. */
    @Unique
    private void kcuisine$applySimmerBonus(ItemStack dish) {
        FoodProperties food = dish.get(DataComponents.FOOD);
        float depth = Math.min(1.0F, (float) this.kcuisine$simmerTicks / SIMMER_TARGET_TICKS);
        if (food == null || depth <= 0.0F) {
            return;
        }
        dish.set(DataComponents.FOOD, new FoodProperties(
                Math.round(food.nutrition() * (1.0F + SIMMER_NUTRITION_BONUS * depth)),
                food.saturation() * (1.0F + SIMMER_SATURATION_BONUS * depth),
                food.canAlwaysEat(), food.eatSeconds(), food.usingConvertsTo(), food.effects()));
    }

    /** Только мука в слотах, ровно 1 слой воды и один-два овощных сока в жидкостях (ничего другого). */
    @Unique
    private boolean kcuisine$isSauceSet() {
        boolean flour = false;
        for (ItemStack stack : this.inputs) {
            if (stack.isEmpty()) {
                continue;
            }
            if (!stack.is(ModTags.FLOUR)) {
                return false;
            }
            flour = true;
        }
        if (!flour) {
            return false;
        }
        int water = 0;
        int juice = 0;
        for (LiquidEntry entry : this.kcuisine$liquids()) {
            if (entry.kind() == LiquidKind.WATER) {
                water++;
            } else if (entry.kind() == LiquidKind.JUICE && JuiceHelper.isVegetable(entry.key())) {
                juice++;
            } else {
                return false;
            }
        }
        return water == 1 && juice >= 1 && juice <= 2;
    }

    /** Овощи, из сока которых сварен соус (без повторов, в порядке налива). */
    @Unique
    private List<ResourceLocation> kcuisine$sauceSources() {
        List<ResourceLocation> sources = new ArrayList<>();
        for (LiquidEntry entry : this.kcuisine$liquids()) {
            if (entry.kind() == LiquidKind.JUICE && !sources.contains(entry.key())) {
                sources.add(entry.key());
            }
        }
        return sources;
    }

    /**
     * Тик соуса (бёр-монте или овощного). 20 помешиваний идут четырьмя окнами по 5: в окне нужно успеть пять помешиваний за
     * SAUCE_WINDOW_LENGTH; после 5-го, 10-го и 15-го помешивания наступает пауза эмульгирования (5 секунд, помешивать нельзя),
     * потом окно открывается снова. Окно истекло с недомешиванием, и соус портится мягко (за каждое недостающее помешивание),
     * после чего окно начинается заново. Порча дошла до SAUCE_SPOIL_TICKS, и соус сгорает дотла (круг на HUD темнеет).
     * Загустевший соус («Готово», 20 помешиваний) нужно зачерпнуть за SAUCE_WINDOW_TICKS (4 секунды), иначе он тоже сгорает.
     */
    @Unique
    private void kcuisine$tickSauce(Level level) {
        this.kcuisine$sauceAmbience(level);
        if (this.kcuisine$sauceReady) {
            this.kcuisine$sauceTicks++;
            int left = SAUCE_WINDOW_TICKS - this.kcuisine$sauceTicks;
            this.kcuisine$showStage(level, left <= SAUCE_WINDOW_TICKS / 2 ? CookingModel.STAGE_OVER : CookingModel.STAGE_PERFECT);
            if (left <= 0) {
                this.kcuisine$burnSauce(level); // не успели зачерпнуть
                return;
            }
        } else {
            if (this.kcuisine$sauceFlash > 0) {
                this.kcuisine$sauceFlash--; // красная вспышка ошибки угасает за секунду
            }
            if (this.kcuisine$sauceRest > 0) {
                this.kcuisine$sauceRest--; // пауза эмульгирования: таймер окна стоит
            } else {
                this.kcuisine$sauceSince++;
                if (this.kcuisine$sauceSince >= SAUCE_WINDOW_LENGTH) {
                    int missing = SAUCE_CYCLE_STIRS - this.kcuisine$sauceCycle;
                    this.kcuisine$sauceSpoil = Math.min(SAUCE_SPOIL_TICKS, this.kcuisine$sauceSpoil + missing * SAUCE_MISSED_PENALTY);
                    this.kcuisine$sauceFlash = SAUCE_FLASH_TICKS;
                    this.kcuisine$sauceSince = 0; // окно начинается заново, сделанные помешивания остаются
                }
            }
            if (this.kcuisine$sauceSpoil >= SAUCE_SPOIL_TICKS) {
                this.kcuisine$burnSauce(level);
                return;
            }
            boolean spoiling = this.kcuisine$sauceSpoil > SAUCE_SPOIL_TICKS / 2;
            this.kcuisine$showStage(level, spoiling ? CookingModel.STAGE_OVER
                    : this.kcuisine$sauceStirs >= SAUCE_STIRS / 2 ? CookingModel.STAGE_UNDER : CookingModel.STAGE_RAW);
        }
        this.kcuisine$showSauceProgress(level);
    }

    /** Соус сгорел дотла: вок очищается, выпадает древесный уголь (как у забытого на огне блюда). */
    @Unique
    private void kcuisine$burnSauce(Level level) {
        PotBlockEntity self = this.kcuisine$self();
        BlockPos pos = self.getBlockPos();
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.6F);
        this.kcuisine$smoke(level);
        this.carrier = Ingredient.EMPTY;
        self.reset(); // сбрасывает и состояние соуса (см. kcuisine$reset)
        Block.popResource(level, pos, new ItemStack(Items.CHARCOAL));
        self.refresh();
    }

    /**
     * Прогресс соуса на HUD: кольцо растёт только от верных помешиваний (до «Готово» = 100%), а цвет кольца темнеет от
     * накопленной порчи. Данные уходят клиенту в NBT блока (KcuSauceStirs, KcuSauceSpoil), см. {@link #kcuisine$getSauceHud()}.
     */
    @Unique
    private void kcuisine$showSauceProgress(Level level) {
        float value = this.kcuisine$sauceReady ? 100.0F : 99.0F * Math.min(1.0F, (float) this.kcuisine$sauceStirs / SAUCE_STIRS);
        this.kcuisine$slots.fill(value);
        this.kcuisine$progress = value;
        if (level.getGameTime() % 10 == 0) {
            this.kcuisine$self().refresh();
        }
    }

    /** Данные для HUD соуса: иконка готового соуса, доля верных помешиваний, порча и ожидание сбора; null, если соуса нет. */
    @Override
    @org.jetbrains.annotations.Nullable
    public SauceHud kcuisine$getSauceHud() {
        if (this.status != IPot.COOKING || !(this.kcuisine$sauce || this.kcuisine$beurre)) {
            return null;
        }
        ItemStack icon;
        if (this.kcuisine$beurre) {
            icon = SauceFactory.beurreMonte();
        } else {
            int r = 0, g = 0, b = 0, colored = 0;
            for (LiquidEntry entry : this.kcuisine$liquids()) {
                if (entry.kind() == LiquidKind.JUICE && entry.color() != 0) {
                    r += entry.color() >> 16 & 0xFF;
                    g += entry.color() >> 8 & 0xFF;
                    b += entry.color() & 0xFF;
                    colored++;
                }
            }
            int color = colored == 0 ? SAUCE_ICON_COLOR : (r / colored) << 16 | (g / colored) << 8 | b / colored;
            icon = new ItemStack(ModItems.VEGETABLE_SAUCE.get());
            icon.set(ModComponents.SAUCE_DATA.get(), new SauceData(SauceData.USES_PER_BOTTLE, color, 0, 0.0F, List.of()));
        }
        float spoil = this.kcuisine$sauceReady ? (float) this.kcuisine$sauceTicks / SAUCE_WINDOW_TICKS
                : (float) this.kcuisine$sauceSpoil / SAUCE_SPOIL_TICKS;
        return new SauceHud(icon, Math.min(1.0F, (float) this.kcuisine$sauceStirs / SAUCE_STIRS), Math.min(1.0F, spoil),
                this.kcuisine$sauceReady, this.kcuisine$sauceRest > 0 && !this.kcuisine$sauceReady,
                Math.min(1.0F, (float) this.kcuisine$sauceFlash / SAUCE_FLASH_TICKS));
    }

    /** Спокойное кипение: пар идёт вверх от поверхности жидкости, пузырьки лопаются внутри вока, бульканье раз в 5 секунд. */
    @Unique
    private void kcuisine$sauceAmbience(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        long time = level.getGameTime();
        BlockPos pos = this.kcuisine$self().getBlockPos();
        if (time % 4 == 0) {
            this.kcuisine$steam(serverLevel, pos, 1);
        }
        if (time % 10 == 0) {
            serverLevel.sendParticles(ParticleTypes.BUBBLE_POP, pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.4,
                    pos.getY() + SAUCE_SURFACE_Y, pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.4, 2, 0.1, 0.0, 0.1, 0.0);
        }
        if (time % SAUCE_SOUND_TICKS == 0) {
            level.playSound(null, pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.4F, 1.0F);
        }
    }

    /** Пар строго вверх от поверхности жидкости (count = 0: частица получает скорость, а не случайный разброс). */
    @Unique
    private void kcuisine$steam(ServerLevel level, BlockPos pos, int puffs) {
        for (int i = 0; i < puffs; i++) {
            level.sendParticles(ParticleTypes.CLOUD,
                    pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.5, pos.getY() + SAUCE_SURFACE_Y,
                    pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.5, 0, 0.0, 1.0, 0.0, 0.05);
        }
    }

    /** Ступень готовности для клиента (индикатор у прицела: «Сырое» -> «Готово» -> «Пережарено»); синхронизируется при смене. */
    @Unique
    private void kcuisine$showStage(Level level, int stage) {
        if (stage == this.kcuisine$lastStage) {
            return;
        }
        this.kcuisine$lastStage = stage;
        this.kcuisine$stage = stage;
        BlockPos pos = this.kcuisine$self().getBlockPos();
        if (stage == CookingModel.STAGE_OVER) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.0F, 0.6F);
        }
        this.kcuisine$self().refresh();
    }

    /**
     * Удар лопаткой по соусу (первый удар только запускает готовку). В открытом окне каждое помешивание продвигает прогресс на
     * 5% (1/20). Пятое помешивание окна запускает паузу эмульгирования; удар во время паузы или шестой удар в окне считается
     * перемешиванием: прогресс не растёт, порча растёт заметно (SAUCE_OVERSTIR_PENALTY). Двадцатое помешивание делает соус готовым.
     */
    @Unique
    private void kcuisine$onSauceStir(Level level, LivingEntity user) {
        if (this.kcuisine$flips <= 1 || this.kcuisine$sauceReady || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockPos pos = this.kcuisine$self().getBlockPos();
        ServerPlayer player = user instanceof ServerPlayer serverPlayer ? serverPlayer : null;
        if (this.kcuisine$sauceRest > 0 || this.kcuisine$sauceCycle >= SAUCE_CYCLE_STIRS) {
            this.kcuisine$sauceSpoil = Math.min(SAUCE_SPOIL_TICKS, this.kcuisine$sauceSpoil + SAUCE_OVERSTIR_PENALTY);
            this.kcuisine$sauceFlash = SAUCE_FLASH_TICKS;
            level.playSound(null, pos, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.4F, 0.6F); // без подсказок: ошибку игрок замечает по кольцу
            return;
        }
        this.kcuisine$sauceStirs++;
        this.kcuisine$sauceCycle++;
        this.kcuisine$steam(serverLevel, pos, 4);
        level.playSound(null, pos, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.5F, 1.0F);
        boolean ready = this.kcuisine$sauceStirs >= SAUCE_STIRS;
        boolean rest = !ready && this.kcuisine$sauceCycle >= SAUCE_CYCLE_STIRS;
        if (ready) {
            this.kcuisine$sauceReady = true;
            this.kcuisine$sauceTicks = 0;
            this.kcuisine$showStage(level, CookingModel.STAGE_PERFECT);
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.0F, 1.6F);
        } else if (rest) {
            this.kcuisine$sauceRest = SAUCE_REST_TICKS; // эмульгирование: 5 секунд покоя, потом новое окно из 5 помешиваний
            this.kcuisine$sauceCycle = 0;
            this.kcuisine$sauceSince = 0;
        }
        this.kcuisine$showSauceProgress(level);
        if (player != null) {
            player.displayClientMessage(ready
                    ? Component.translatable("message.kaleidoscope_cuisine.pot.sauce_ready")
                    : Component.translatable(this.kcuisine$beurre
                            ? "message.kaleidoscope_cuisine.pot.emulsifying"
                            : "message.kaleidoscope_cuisine.pot.sauce_thickening", this.kcuisine$sauceStirs, SAUCE_STIRS), true);
        }
    }

    /**
     * Зачерпнуть соус можно только стеклянной бутылкой и только когда он готов. Бутылка (одна, 4 порции) переводит вок в
     * FINISHED, а выдачу дальше делает оригинал. Бёр-монте доступно только тем, кто дорос до шефских соусов.
     */
    @Unique
    private void kcuisine$takeOutSauce(Level level, LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        boolean bottle = stack.is(Items.GLASS_BOTTLE);
        if (level.isClientSide) {
            if (bottle) {
                cir.setReturnValue(true); // исход решает сервер; здесь только взмах руки
            }
            return;
        }
        if (!bottle) {
            return;
        }
        ServerPlayer player = user instanceof ServerPlayer serverPlayer ? serverPlayer : null;
        if (!this.kcuisine$sauceReady) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.pot.sauce_thin"), true);
            }
            cir.setReturnValue(false);
            return;
        }
        if (this.kcuisine$beurre && player != null && !ChefSkill.canMakeChefSauces(player)) {
            player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.sauce.locked"), true);
            cir.setReturnValue(false); // шефский соус не достаётся тем, кто ещё не дорос
            return;
        }
        PotBlockEntity self = this.kcuisine$self();
        this.result = this.kcuisine$beurre ? SauceFactory.beurreMonte() : JuiceHelper.makeVegetableSauce(this.kcuisine$sauceSources());
        this.carrier = Ingredient.of(Items.GLASS_BOTTLE);
        this.inputs.clear();
        this.kcuisine$liquids().clear();
        this.kcuisine$sauce = false;
        this.kcuisine$beurre = false;
        this.kcuisine$sauceReady = false;
        this.kcuisine$custom = false;
        this.status = IPot.FINISHED;
        this.currentTick = CookingModel.TAKEOUT_TICKS;
        BlockState state = level.getBlockState(self.getBlockPos());
        level.setBlockAndUpdate(self.getBlockPos(), state.setValue(PotBlock.SHOW_OIL, false));
        self.setChanged();
        self.refresh();
    }

    /** Прибавка к времени за жидкость с учётом поправки (не меньше нуля). */
    @Unique
    private static int kcuisine$liquidBonusSeconds() {
        return Math.max(0, CuisineConfig.LIQUID_BONUS_SECONDS.get() + CuisineConfig.LIQUID_TIME_ADJUST_SECONDS.get());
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

    // ------------------------------------------------------------ нагрев: холодный -> горячий -> раскалённый

    /**
     * Раскалённый вок на огне держится 90 секунд, затем остаётся обычным горячим. Пока он раскалён, дымит и искрит. Звук
     * зависит от занятости: пока в нём готовится еда, каждые 2 секунды слышно громкое шипение гасимого огня и пара, а в
     * простое только тихие всплески магмы и лавы. Никаких подсказок и значков о нагреве нет.
     */
    @Unique
    private void kcuisine$tickHeat(Level level) {
        if (level.isClientSide || !(level instanceof ServerLevel serverLevel) || this.kcuisine$heat != HEAT_RED
                || !this.kcuisine$self().hasHeatSource(level)) {
            return;
        }
        if (--this.kcuisine$redLeft <= 0) {
            this.kcuisine$heat = HEAT_HOT;
            this.kcuisine$self().setChanged();
            return;
        }
        BlockPos pos = this.kcuisine$self().getBlockPos();
        long time = level.getGameTime();
        if (time % 3 == 0) {
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.02);
        }
        if (time % 5 == 0) {
            serverLevel.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5, 2, 0.25, 0.05, 0.25, 0.02);
            serverLevel.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 1, 0.2, 0.05, 0.2, 0.0);
        }
        if (this.status == IPot.COOKING) {
            if (time % KCUISINE_SIZZLE_INTERVAL == 0) {
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.6F, 0.9F + level.random.nextFloat() * 0.2F);
                level.playSound(null, pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.5F, 1.0F);
            }
        } else if (time % 53 == 0) {
            level.playSound(null, pos, level.random.nextBoolean() ? SoundEvents.LAVA_POP : SoundEvents.LAVA_AMBIENT,
                    SoundSource.BLOCKS, 0.15F, 0.9F + level.random.nextFloat() * 0.3F);
        }
    }

    /** Магматический крем или огненный порошок в руке раскаляют горячий вок (тратится 1 предмет). */
    @Override
    public boolean kcuisine$tryFuel(Level level, Player player, ItemStack stack) {
        if (!CuisineConfig.WOK_ENABLED.get() || !(stack.is(Items.MAGMA_CREAM) || stack.is(Items.BLAZE_POWDER))
                || this.kcuisine$heat != HEAT_HOT) {
            return false;
        }
        if (!level.isClientSide) {
            this.kcuisine$heat = HEAT_RED;
            this.kcuisine$redLeft = RED_HOT_TICKS;
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            level.playSound(null, this.kcuisine$self().getBlockPos(), SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 0.7F, 1.2F);
            this.kcuisine$self().setChanged();
        }
        return true;
    }

    /**
     * Блюдо с раскалённого вока получает ровно +3 голода (6 очков еды) поверх любых потолков, если оно не испорчено: ни
     * подгорания, ни сырых ингредиентов (штрафа нет) и оно не сырое в целом.
     */
    @Unique
    private void kcuisine$applyRedHotBonus(ItemStack dish, SlotCooking.Penalty penalty, boolean charred) {
        this.kcuisine$redHotDish = this.kcuisine$heat == HEAT_RED; // достижение «Тайский трюк»: блюдо готовилось на раскалённом воке
        boolean clean = penalty.hungerLoss() <= 0.0F && penalty.hungerCap() < 0.0F && !penalty.toxic() && !penalty.ruined()
                && !penalty.flavorNote();
        if (this.kcuisine$heat != HEAT_RED || charred || !clean
                || CookStatus.fromProgress(this.kcuisine$progress) == CookStatus.RAW) {
            return;
        }
        FoodProperties food = dish.get(DataComponents.FOOD);
        if (food == null) {
            return;
        }
        dish.set(DataComponents.FOOD, new FoodProperties(food.nutrition() + RED_HOT_BONUS_POINTS, food.saturation(),
                food.canAlwaysEat(), food.eatSeconds(), food.usingConvertsTo(), food.effects()));
        LiquidFlavor flavor = dish.get(ModComponents.LIQUID_FLAVOR.get());
        if (flavor != null && flavor.nutritionCap() >= 0) {
            dish.set(ModComponents.LIQUID_FLAVOR.get(), flavor.withNutritionCap(flavor.nutritionCap() + RED_HOT_BONUS_POINTS));
        }
    }

    /** Крышка лежит, если блок — «Покрытый вок» (CoveredWokBlock): модель с крышкой, как у покрытого котла. */
    @Override
    public boolean kcuisine$hasLid() {
        return this.kcuisine$self().getBlockState().getBlock() instanceof CoveredWokBlock;
    }

    /**
     * Ингредиенты, приготовленные наполовину и больше (от сырого до «готово»), достать нельзя ничем: только довести блюдо
     * и подать его.
     */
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
        if (this.status != IPot.COOKING && !this.kcuisine$sauce && !this.kcuisine$beurre || this.kcuisine$inputsEmpty()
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
        this.status = IPot.PUT_INGREDIENT;
        boolean removed = this.kcuisine$self().removeIngredient(level, user);
        if (removed && index >= 0 && this.inputs.get(index).isEmpty()) {
            this.kcuisine$slots.set(index, 0.0F); // у пустого слота нет прогресса и защиты томления
        }
        this.status = removed && this.kcuisine$inputsEmpty() ? IPot.PUT_INGREDIENT : IPot.COOKING;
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
    public boolean kcuisine$tryPlate(Level level, Player player, ItemStack stack) {
        if (!CuisineConfig.WOK_ENABLED.get() || stack.isEmpty() || !(stack.is(Items.BOWL) || this.carrier.test(stack))) {
            return false;
        }
        boolean hasDish = this.status == IPot.COOKING || this.status == IPot.FINISHED || this.status == IPot.BURNT;
        if (!hasDish || this.kcuisine$hasLid()) {
            return false;
        }
        this.kcuisine$self().takeOutProduct(level, player, stack);
        return true;
    }

    /** Крышка томления как предмет (пустой стек, если вок без крышки). Блок остаётся прежним: при поломке игроком крышку отдаёт WokLidEvents. */
    @Override
    public ItemStack kcuisine$takeLid() {
        return this.kcuisine$hasLid()
                ? new ItemStack(com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.STOCKPOT_LID.get())
                : ItemStack.EMPTY;
    }

    /**
     * Меняет блок вока на покрытый (с крышкой) или обратно на обычный, перенося содержимое: BlockEntity при смене блока
     * пересоздаётся, поэтому её данные снимаются и загружаются в новую. После вызова эта BlockEntity недействительна.
     */
    @Unique
    private void kcuisine$swapBlock(Level level, boolean covered) {
        PotBlockEntity self = this.kcuisine$self();
        BlockState old = self.getBlockState();
        Block target = covered ? com.example.kaleidoscopecuisine.init.ModBlocks.COVERED_WOK.get()
                : com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks.POT.get();
        CompoundTag saved = self.saveWithoutMetadata(level.registryAccess());
        level.setBlock(self.getBlockPos(), target.withPropertiesOf(old), Block.UPDATE_ALL);
        if (level.getBlockEntity(self.getBlockPos()) instanceof PotBlockEntity fresh) {
            fresh.loadWithComponents(saved, level.registryAccess());
            fresh.refresh();
        }
    }

    /** Старая крышка из сохранения (флаг в BlockEntity) превращается в покрытый вок. */
    @Unique
    private boolean kcuisine$convertLegacyLid(Level level) {
        if (!this.kcuisine$legacyLid) {
            return false;
        }
        this.kcuisine$legacyLid = false;
        if (this.kcuisine$hasLid() || level.isClientSide) {
            return false;
        }
        this.kcuisine$swapBlock(level, true);
        return true;
    }

    @Override
    public boolean kcuisine$useLid(Level level, Player player, ItemStack stack) {
        if (!CuisineConfig.WOK_ENABLED.get()) {
            return false;
        }
        PotBlockEntity self = this.kcuisine$self();
        if (this.kcuisine$hasLid()) {
            // снять крышку обычным ПКМ пустой рукой; любое другое действие прикрыто крышкой
            if (stack.isEmpty()) {
                if (!level.isClientSide) {
                    player.setItemInHand(InteractionHand.MAIN_HAND,
                            new ItemStack(com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.STOCKPOT_LID.get()));
                    level.playSound(null, self.getBlockPos(), SoundEvents.LANTERN_BREAK, SoundSource.BLOCKS, 0.5F, 0.5F);
                    this.kcuisine$swapBlock(level, false);
                }
                return true;
            }
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.pot.lid_on"), true);
            }
            return true;
        }
        // положить крышку: вок с водой, не пустой и не сгоревший
        if (!stack.is(com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.STOCKPOT_LID.get())
                || this.status == IPot.BURNT || this.status == IPot.FINISHED || !this.kcuisine$hasWaterLiquid()) {
            return false;
        }
        if (!level.isClientSide) {
            stack.shrink(1);
            level.playSound(null, self.getBlockPos(), SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 0.5F, 0.5F);
            this.kcuisine$swapBlock(level, true);
        }
        return true;
    }

    /**
     * Защита от залипания состояния вока (вызывается каждый тик до оригинальной логики, на сервере).
     * Нерабочие сочетания флагов сбрасываются с записью в лог; сгоревшее блюдо на потухшей плите оригинал не считал вовсе —
     * здесь оно доживает свой таймер и превращается в уголь. true = состояние было сброшено.
     */
    @Unique
    private boolean kcuisine$watchdog(Level level) {
        if (level.isClientSide) {
            return false;
        }
        int s = this.status;
        String problem = null;
        if (s < IPot.PUT_INGREDIENT || s > IPot.BURNT) {
            problem = "invalid status " + s;
        } else if (s == IPot.COOKING && this.kcuisine$inputsEmpty()) {
            problem = "cooking without ingredients";
        } else if ((s == IPot.FINISHED || s == IPot.BURNT) && this.result.isEmpty() && this.kcuisine$inputsEmpty()) {
            problem = "finished/burnt with nothing inside";
        } else if (s == IPot.PUT_INGREDIENT && this.kcuisine$custom) {
            this.kcuisine$custom = false; // устаревший флаг «своего блюда»
        }
        if (problem != null) {
            this.kcuisine$repair(level, problem);
            return true;
        }
        PotBlockEntity self = this.kcuisine$self();
        if (s == IPot.BURNT && !self.hasHeatSource(level)) {
            if (this.currentTick > 0) {
                this.currentTick--;
            } else {
                this.kcuisine$repair(level, "burnt dish expired without heat");
                return true;
            }
        }
        return false;
    }

    /** Полный сброс вока (все флаги, ингредиенты, жидкости) + синхронизация клиентов; сгоревшее превращается в уголь. */
    @Unique
    private void kcuisine$repair(Level level, String reason) {
        PotBlockEntity self = this.kcuisine$self();
        boolean wasBurnt = this.status == IPot.BURNT;
        this.carrier = Ingredient.EMPTY;
        self.reset();
        if (wasBurnt) {
            Block.popResource(level, self.getBlockPos(), new ItemStack(Items.CHARCOAL));
        }
        self.refresh();
    }

    @Unique
    private List<LiquidEntry> kcuisine$liquids() {
        if (this.kcuisine$liquids == null) {
            this.kcuisine$liquids = new ArrayList<>();
        }
        return this.kcuisine$liquids;
    }

    @Unique
    private PotBlockEntity kcuisine$self() {
        return (PotBlockEntity) (Object) this;
    }

    /** Масло в блоке (оригинальное состояние HAS_OIL со своим таймером ожидания). */
    @Unique
    private boolean kcuisine$blockOil() {
        BlockState state = this.kcuisine$self().getBlockState();
        return state.hasProperty(PotBlock.HAS_OIL) && state.getValue(PotBlock.HAS_OIL);
    }

    /** Есть чем жарить: масло или хотя бы слой жира (жир — полноценная замена маслу). */
    @Unique
    private boolean kcuisine$hasOil() {
        return this.kcuisine$blockOil() || this.kcuisine$fatLayers() > 0;
    }

    @Unique
    private int kcuisine$fatLayers() {
        return (int) this.kcuisine$liquids().stream().filter(LiquidEntry::isFat).count();
    }

    /** 4-5 слоёв жира: готовка превращается во фритюр. */
    @Unique
    private boolean kcuisine$deepFrying() {
        return this.kcuisine$fatLayers() >= CookingModel.DEEP_FRY_LAYERS;
    }

    /** Налита ли вода или другая жидкость (не жир): только она влияет на время готовки. */
    @Unique
    private boolean kcuisine$hasWaterLiquid() {
        return this.kcuisine$liquids().stream().anyMatch(e -> !e.isFat());
    }
}
