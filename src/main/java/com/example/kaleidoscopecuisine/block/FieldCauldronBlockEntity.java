package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.advancement.ModAdvancements;
import com.example.kaleidoscopecuisine.cook.CookMethod;
import com.example.kaleidoscopecuisine.cook.CookScoring;
import com.example.kaleidoscopecuisine.cook.FoodEffects;
import com.example.kaleidoscopecuisine.cook.Seasoning;
import com.example.kaleidoscopecuisine.cook.CookingModel;
import com.example.kaleidoscopecuisine.cook.CustomDish;
import com.example.kaleidoscopecuisine.cook.DishTraits;
import com.example.kaleidoscopecuisine.cook.SlotCooking;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.example.kaleidoscopecuisine.init.ModBlocks;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.item.CutFoodItem;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import com.example.kaleidoscopecuisine.util.SafeNbt;
import com.example.kaleidoscopecuisine.util.SeasoningVessel;
import com.example.kaleidoscopecuisine.util.WokFilter;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Походный котёл: ванильный minecraft:cauldron (пустой и с водой) готовит сразу на 6 порций.
 * Режимы определяются по содержимому:
 * <ul>
 *   <li>жарка (без крышки): масло + 1 слой воды, ингредиенты помешивают лопаткой;</li>
 *   <li>варка (без крышки): 3 слоя воды, вода выкипает; на сильно разбавленный суп тяжёлый штраф насыщения;</li>
 *   <li>томление: крышка + 2 слоя воды, около 4 минут, воду нужно доливать.</li>
 * </ul>
 * Правила: не больше 4.5 голода (9 очков еды) на порцию без шефских и ресторанных бонусов; меньше 5 ингредиентов даёт
 * баланду (не больше 4 голодов); пережарка через 9 секунд после «Готово» и по -0.5 голода за ингредиент.
 * Готовность каждого ингредиента считается отдельно (SlotCooking), как в воке и горшке.
 * Начатая варка (или томление) не прерывается, когда вода выкипает до 2, 1 и даже 0 слоёв: на пустом котле еда быстро
 * пригорает. Крышка превращает котёл в «Покрытый котёл» (CoveredCauldronBlock); данные блока при смене переносятся.
 * Пока блюдо раздают, вода в котле убывает вместе с порциями.
 */
public class FieldCauldronBlockEntity extends BlockEntity implements SeasoningVessel {
    public enum Mode { NONE, STIR_FRY, BOIL, SIMMER }

    public static final int PORTIONS = 6;
    private static final int IDLE = 0;
    private static final int COOKING = 1;
    private static final int FINISHED = 2;

    /** Потолок питательности порции: 4.5 голода. Баланда: 4 голода. */
    private static final int DISH_CAP_POINTS = 9;
    private static final int GRUEL_CAP_POINTS = 8;
    /** Меньше стольких ингредиентов даёт баланду. */
    private static final int GRUEL_BELOW_INGREDIENTS = 5;
    /** Во сколько раз быстрее греется еда в пустом котле (без воды варка превращается в жарку досуха). */
    private static final float DRY_HEAT_FACTOR = 3.0F;
    /** Тяжёлый штраф насыщения варки (во сколько раз меньше). */
    private static final float BOIL_SATURATION_FACTOR = 0.4F;
    /** Томление: 4 минуты и ещё 20 секунд. */
    private static final int SIMMER_TICKS = 4 * 60 * 20 + 20 * 20;
    /** Без крышки варка идёт вдвое дольше. */
    private static final float UNCOVERED_FACTOR = 2.0F;
    /** Как часто выкипает слой воды. */
    private static final int BOIL_LAYER_TICKS = 25 * 20;
    private static final int SIMMER_LAYER_TICKS = 1700;
    private static final int LAST_LAYER_TICKS = 20 * 20;
    /** Пережарка в поле наступает через 9 секунд после «Готово». */
    private static final int OVERCOOK_AFTER_TICKS = 9 * 20;
    private static final float OVERCOOK_HUNGER_LOSS = 0.5F;
    /** Если не мешать жарку дольше этого времени, она греется быстрее и пригорает. */
    private static final int STIR_WINDOW_TICKS = 6 * 20;

    private final NonNullList<ItemStack> inputs = NonNullList.withSize(SlotCooking.MAX_SLOTS, ItemStack.EMPTY);
    private final SlotCooking slots = new SlotCooking();
    private int status = IDLE;
    private Mode cookMode = Mode.NONE;
    private boolean oil;
    /** Содержимое только что загружено с диска или из чанка: перед первым тиком его надо проверить (см. reconcileAfterLoad). */
    private boolean needsReconcile = true;
    /** Крышка из старого сохранения (до «Покрытого котла»): при первом тике превращается в блок с крышкой. */
    private boolean legacyLid;
    private int ticks;
    private int evaporation;
    private int sinceStir;
    private int stirs;
    private int portions;
    private ItemStack result = ItemStack.EMPTY;

    public FieldCauldronBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FIELD_CAULDRON.get(), pos, state);
    }

    // ------------------------------------------------------------ доступ для рендера и HUD

    public List<ItemStack> getInputs() {
        return this.inputs;
    }

    public boolean hasLid() {
        return this.getBlockState().is(ModBlocks.COVERED_CAULDRON.get());
    }

    public ItemStack getResult() {
        return this.result;
    }

    public boolean isFinished() {
        return this.status == FINISHED;
    }

    public boolean isCooking() {
        return this.status == COOKING;
    }

    public int slotPercent(int slot) {
        return this.status == COOKING ? Math.round(this.slots.get(slot)) : 0;
    }

    /** Слоёв воды в котле (0..3) по состоянию блока: ванильного или покрытого. */
    private int water() {
        BlockState state = this.getBlockState();
        if (state.is(ModBlocks.COVERED_CAULDRON.get())) {
            return state.getValue(CoveredCauldronBlock.LEVEL);
        }
        return state.is(Blocks.WATER_CAULDRON) ? state.getValue(LayeredCauldronBlock.LEVEL) : 0;
    }

    /** Состояние блока для крышки и слоёв воды: пустой или с водой ванильный котёл либо покрытый котёл. */
    private static BlockState stateFor(boolean lid, int water) {
        int layers = Mth.clamp(water, 0, 3);
        if (lid) {
            return ModBlocks.COVERED_CAULDRON.get().defaultBlockState().setValue(CoveredCauldronBlock.LEVEL, layers);
        }
        return layers == 0 ? Blocks.CAULDRON.defaultBlockState()
                : Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, layers);
    }

    /**
     * Меняет блок котла (слои воды, крышка) и сохраняет содержимое: переход между пустым, водяным и покрытым котлом
     * пересоздаёт BlockEntity, поэтому данные переносятся в новый. Возвращает живую BlockEntity: после смены блока эта
     * (this) уже недействительна, и дальше с ней работать нельзя.
     */
    private FieldCauldronBlockEntity retarget(Level level, BlockState newState) {
        if (this.getBlockState() == newState) {
            return this;
        }
        boolean sameBlock = this.getBlockState().is(newState.getBlock());
        CompoundTag saved = sameBlock ? null : this.saveWithoutMetadata(level.registryAccess());
        level.setBlock(this.worldPosition, newState, Block.UPDATE_ALL);
        if (!sameBlock && level.getBlockEntity(this.worldPosition) instanceof FieldCauldronBlockEntity fresh) {
            fresh.loadWithComponents(saved, level.registryAccess());
            fresh.sync();
            return fresh;
        }
        this.sync();
        return this;
    }

    private FieldCauldronBlockEntity setWater(Level level, int layers) {
        return this.retarget(level, stateFor(this.hasLid(), layers));
    }

    /** Снимок содержимого для переноса в новую BlockEntity, если блок заменит ваниль (см. CauldronCarryOver). */
    public CompoundTag snapshot(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    /** Восстанавливает содержимое из снимка в только что созданной BlockEntity. */
    public void restore(CompoundTag snapshot, HolderLookup.Provider registries) {
        this.loadWithComponents(snapshot, registries);
        this.sync();
    }

    private boolean hasHeat(Level level) {
        BlockState below = level.getBlockState(this.worldPosition.below());
        if (below.hasProperty(BlockStateProperties.LIT)) {
            return below.getValue(BlockStateProperties.LIT);
        }
        return below.is(TagMod.HEAT_SOURCE_BLOCKS_WITHOUT_LIT);
    }

    /** Режим по содержимому: жарка, варка, томление или ничего подходящего. */
    private Mode mode() {
        int water = this.water();
        if (this.hasLid()) {
            return water == 2 ? Mode.SIMMER : Mode.NONE;
        }
        if (this.oil && water == 1) {
            return Mode.STIR_FRY;
        }
        return !this.oil && water == 3 ? Mode.BOIL : Mode.NONE;
    }

    /**
     * Режим идущей готовки. Состав для старта проверяет mode(), а начатая варка или томление продолжаются при любом уровне
     * воды (2, 1 и 0 слоёв): иначе первое же выкипание слоя останавливало бы готовку, не давая ни доварить, ни подгореть.
     */
    private Mode activeMode() {
        if (this.status == COOKING) {
            if (this.cookMode == Mode.BOIL && !this.hasLid() && !this.oil) {
                return Mode.BOIL;
            }
            if (this.cookMode == Mode.SIMMER && this.hasLid()) {
                return Mode.SIMMER;
            }
        }
        return this.mode();
    }

    private boolean empty() {
        for (ItemStack stack : this.inputs) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------ взаимодействие

    /**
     * Клик по котлу с предметом в руке. null = это не наш случай (вода, ведро, краска и прочее обрабатывает ваниль).
     * Лопатка мешает, миска забирает порцию, масло и крышка кладутся в котёл, любой подходящий продукт идёт в ингредиенты.
     */
    @Nullable
    public ItemInteractionResult interact(Level level, Player player, ItemStack stack, boolean vanillaHandles) {
        if (!CuisineConfig.FIELD_CAULDRON_ENABLED.get()) {
            return null;
        }
        boolean server = !level.isClientSide;
        if (this.hasLid()) {
            if (stack.isEmpty()) { // крышка снимается обычным ПКМ пустой рукой
                if (server) {
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.STOCKPOT_LID.get()));
                    this.retarget(level, stateFor(false, this.water()));
                }
                return ItemInteractionResult.sidedSuccess(!server);
            }
            if (this.isWaterSource(stack) && this.water() < 3) {
                return this.refill(level, player, stack); // под крышкой воду можно доливать, чтобы не выкипело
            }
            this.tell(player, "message.kaleidoscope_cuisine.pot.lid_on");
            return ItemInteractionResult.sidedSuccess(!server);
        }
        if (stack.is(ModItems.STOCKPOT_LID.get())) {
            if (this.water() < 1 || this.status == FINISHED) {
                return null;
            }
            if (server) {
                stack.shrink(1);
                level.playSound(null, this.worldPosition, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 0.5F, 0.5F);
                this.retarget(level, stateFor(true, this.water()));
            }
            return ItemInteractionResult.sidedSuccess(!server);
        }
        if (stack.isEmpty()) {
            if (this.status == COOKING || this.status == IDLE) {
                return this.takeLastIngredient(level, player);
            }
            return null;
        }
        if (stack.is(Items.BOWL)) {
            return this.takePortion(level, player, stack);
        }
        if (stack.is(TagMod.KITCHEN_SHOVEL)) {
            return this.stir(level, player);
        }
        if (vanillaHandles) {
            return null;
        }
        if (stack.is(TagMod.OIL)) {
            return this.addOil(level, player, stack);
        }
        if (this.status != FINISHED && WokFilter.isAllowed(level, stack)) {
            return this.addIngredient(level, player, stack);
        }
        return null;
    }

    private boolean isWaterSource(ItemStack stack) {
        if (stack.is(Items.WATER_BUCKET) || stack.is(ModTags.WATER_BUCKETS)) {
            return true;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && contents != null && contents.is(Potions.WATER);
    }

    /** Доливает воду под крышкой: ведро наполняет до краёв, бутылка добавляет слой. */
    private ItemInteractionResult refill(Level level, Player player, ItemStack stack) {
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        boolean bucket = !stack.is(Items.POTION);
        int target = bucket ? 3 : Math.min(3, this.water() + 1);
        if (!player.getAbilities().instabuild) {
            Item container = bucket ? Items.BUCKET : Items.GLASS_BOTTLE;
            stack.shrink(1);
            ItemUtils.getItemToLivingEntity(player, container.getDefaultInstance());
        }
        level.playSound(null, this.worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.0F);
        this.setWater(level, target);
        return ItemInteractionResult.CONSUME;
    }

    private ItemInteractionResult addOil(Level level, Player player, ItemStack stack) {
        if (!level.isClientSide && !this.oil && this.status != FINISHED) {
            Item container = ItemUtils.getContainerItem(stack);
            stack.shrink(1);
            if (container != Items.AIR) {
                ItemUtils.getItemToLivingEntity(player, container.getDefaultInstance());
            }
            this.oil = true;
            level.playSound(null, this.worldPosition, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            this.sync();
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Ингредиент можно добавлять в любой момент готовки: новый слот стартует с сырого. */
    private ItemInteractionResult addIngredient(Level level, Player player, ItemStack stack) {
        if (!level.isClientSide) {
            for (int i = 0; i < this.inputs.size(); i++) {
                if (this.inputs.get(i).isEmpty()) {
                    this.inputs.set(i, stack.split(1));
                    this.slots.set(i, 0.0F);
                    level.playSound(null, this.worldPosition, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 1.0F, 0.5F);
                    this.sync();
                    break;
                }
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private ItemInteractionResult takeLastIngredient(Level level, Player player) {
        if (this.slots.halfCooked(this.inputs)) {
            // ингредиент, приготовленный наполовину и больше, достать нельзя: только довести блюдо и раздать
            this.tell(player, "message.kaleidoscope_cuisine.cooking.locked");
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide) {
            for (int i = this.inputs.size() - 1; i >= 0; i--) {
                if (!this.inputs.get(i).isEmpty()) {
                    ItemHandlerHelper.giveItemToPlayer(player, this.inputs.get(i).copy()); // в существующие стопки, а не в пустой слот
                    this.inputs.set(i, ItemStack.EMPTY);
                    this.slots.set(i, 0.0F);
                    if (this.empty()) {
                        this.status = IDLE;
                    }
                    this.sync();
                    break;
                }
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Помешивание: запускает жарку (масло + 1 слой воды) и засчитывается не чаще, чем раз в MIN_FLIP_INTERVAL тиков. */
    private ItemInteractionResult stir(Level level, Player player) {
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (!this.hasHeat(level)) {
            this.tell(player, "message.kaleidoscope_cuisine.cauldron.no_heat");
            return ItemInteractionResult.CONSUME;
        }
        if (this.status == IDLE && !this.empty()) {
            Mode mode = this.mode();
            if (mode == Mode.NONE) {
                this.tell(player, "message.kaleidoscope_cuisine.cauldron.bad_mix");
                return ItemInteractionResult.CONSUME;
            }
            this.start(mode);
        }
        if (this.status == COOKING && this.sinceStir >= CookingModel.MIN_FLIP_INTERVAL) {
            this.sinceStir = 0;
            this.stirs++;
            level.playSound(null, this.worldPosition, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.6F, 1.0F);
        }
        this.sync();
        return ItemInteractionResult.CONSUME;
    }

    /**
     * Приводит загруженное состояние в согласованный вид, чтобы таймеры, выкипание и пережарка стартовали чисто. Сохранения
     * без поля режима (или с повреждённым) оставляли готовку в статусе COOKING с режимом NONE: тик по условию
     * «режим совпадает» молча пропускался, и еда замирала на «готово», вода не выкипала. Здесь режим берётся по содержимому,
     * а явно битые статусы (готовка без еды, готовое блюдо без порций) сбрасываются.
     */
    private void reconcileAfterLoad() {
        this.ticks = Math.max(0, this.ticks);
        this.evaporation = Math.max(0, this.evaporation);
        this.stirs = Math.max(0, this.stirs);
        if (this.status != IDLE && this.status != COOKING && this.status != FINISHED) {
            this.status = IDLE;
        }
        if (this.status == COOKING) {
            if (this.empty()) {
                this.clear();
            } else if (this.cookMode == Mode.NONE) {
                this.cookMode = this.mode(); // режим не сохранился: берём по воде, маслу и крышке
                if (this.cookMode == Mode.NONE) {
                    this.status = IDLE; // состав не подходит ни под один режим: готовка начнётся заново, когда подойдёт
                    this.slots.clear();
                }
            }
        } else if (this.status == FINISHED && (this.portions <= 0 || this.result.isEmpty())) {
            this.clear();
        }
        this.sync();
    }

    private void start(Mode mode) {
        this.status = COOKING;
        this.cookMode = mode;
        this.ticks = 0;
        this.stirs = 0;
        this.sinceStir = 0;
        this.evaporation = 0;
        this.slots.clear();
    }

    /** Миской забирается по одной порции из шести; первая порция фиксирует блюдо. */
    private ItemInteractionResult takePortion(Level level, Player player, ItemStack bowl) {
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        if (this.status == COOKING) {
            if (this.slots.average(this.inputs) < CookingModel.MIN_SERVABLE) {
                this.tell(player, "message.kaleidoscope_cuisine.cauldron.too_early");
                return ItemInteractionResult.CONSUME;
            }
            this.finish();
        }
        if (this.status == FINISHED && this.portions > 0) {
            bowl.shrink(1);
            ItemUtils.getItemToLivingEntity(player, this.result.copyWithCount(1));
            if (player instanceof ServerPlayer serverPlayer) {
                ModAdvancements.award(serverPlayer, ModAdvancements.OWN_MENU); // котёл всегда готовит своё блюдо
            }
            this.portions--;
            // вода в котле убывает вместе с порциями: 6-5 порций = 3 слоя, 4-3 = 2, 2-1 = 1, пусто = пустой котёл
            int layers = Math.min(this.water(), (this.portions + 1) / 2);
            if (this.portions <= 0) {
                this.clear();
            }
            this.setWater(level, layers).sync();
        }
        return ItemInteractionResult.CONSUME;
    }

    // ------------------------------------------------------------ тик

    public void serverTick(Level level) {
        if (!CuisineConfig.FIELD_CAULDRON_ENABLED.get() || level.isClientSide) {
            return;
        }
        if (this.needsReconcile) {
            this.needsReconcile = false;
            this.reconcileAfterLoad();
        }
        if (this.legacyLid) {
            this.legacyLid = false;
            if (this.water() > 0 && !this.hasLid()) {
                this.retarget(level, stateFor(true, this.water())); // крышка из старого сохранения становится покрытым котлом
                return;
            }
        }
        if (this.status == IDLE && !this.empty() && this.hasHeat(level)) {
            Mode mode = this.mode();
            if (mode == Mode.BOIL || mode == Mode.SIMMER || (mode == Mode.STIR_FRY && CuisineConfig.INSTANT_COOK_START.get())) {
                this.start(mode); // варка и томление начинаются сами, жарку запускает лопатка (или instantCookStart)
            }
        }
        if (this.status != COOKING || !this.hasHeat(level)) {
            return;
        }
        Mode mode = this.activeMode();
        if (mode == Mode.NONE || mode != this.cookMode) {
            return; // состав изменили на ходу: готовка стоит, пока он снова не подходит
        }
        this.ticks++;
        this.sinceStir++;
        float base = this.baseTicks(mode);
        float rate = 100.0F / base;
        if (mode == Mode.STIR_FRY && this.sinceStir > STIR_WINDOW_TICKS) {
            rate *= 1.5F; // жарка без помешивания пригорает
        }
        boolean dry = mode != Mode.STIR_FRY && this.water() == 0;
        if (dry) {
            rate *= DRY_HEAT_FACTOR; // воды не осталось: еда в пустом котле быстро пригорает
        }
        this.slots.advance(this.inputs, rate);
        if (this.evaporate(level, mode)) {
            return; // блок котла заменён: эта BlockEntity больше не действует
        }
        if (this.slots.penaltyFor(this.inputs, mode == Mode.STIR_FRY).ruined()) {
            this.burnOut(level);
            return;
        }
        this.ambience((ServerLevel) level, mode, dry);
    }

    /** За сколько тиков самый медленный ингредиент доходит до «готово». */
    private float baseTicks(Mode mode) {
        return switch (mode) {
            case STIR_FRY -> (CuisineConfig.COOK_SECONDS.get() + CookingModel.extraSeconds(true)) * 20.0F;
            case BOIL -> (CuisineConfig.STOCKPOT_COOK_SECONDS.get() + CookingModel.extraSeconds(true)) * 20.0F * UNCOVERED_FACTOR;
            default -> SIMMER_TICKS + CookingModel.extraSeconds(true) * 20.0F;
        };
    }

    /**
     * Варка и томление выкипают по слою до пустого котла; с 0 слоёв воды готовка не прекращается, еда подгорает (см.
     * DRY_HEAT_FACTOR). true = блок котла заменён (слой выкипел до пустого котла), эту BlockEntity дальше использовать нельзя.
     */
    private boolean evaporate(Level level, Mode mode) {
        if (mode == Mode.STIR_FRY) {
            return false;
        }
        int water = this.water();
        if (water <= 0) {
            return false;
        }
        int layer = water == 1 ? LAST_LAYER_TICKS : (mode == Mode.BOIL ? BOIL_LAYER_TICKS : SIMMER_LAYER_TICKS);
        if (++this.evaporation < layer) {
            return false;
        }
        this.evaporation = 0;
        level.playSound(null, this.worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 1.4F);
        return this.setWater(level, water - 1) != this;
    }

    private void ambience(ServerLevel level, Mode mode, boolean dry) {
        long time = level.getGameTime();
        if (dry && time % 10 == 0) {
            level.sendParticles(ParticleTypes.SMOKE, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0,
                    this.worldPosition.getZ() + 0.5, 3, 0.2, 0.05, 0.2, 0.01);
        }
        if (dry && time % 20 == 0) {
            level.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 1.6F);
        }
        if (time % 10 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0,
                    this.worldPosition.getZ() + 0.5, 0, 0.0, 1.0, 0.0, 0.04);
            this.sync();
        }
        if (time % 100 == 0) {
            level.playSound(null, this.worldPosition, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.4F, 1.0F);
        }
    }

    /** Подгорело: вместо еды остаётся уголь, вода выкипает до дна (крышка остаётся на месте). */
    private void burnOut(Level level) {
        Containers.dropItemStack(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.0,
                this.worldPosition.getZ() + 0.5, new ItemStack(Items.CHARCOAL));
        level.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.8F);
        boolean hadWater = this.water() > 0;
        this.clear();
        if (hadWater) {
            level.playSound(null, this.worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.0F);
            this.setWater(level, 0);
        }
    }

    // ------------------------------------------------------------ блюдо

    /** Фиксирует блюдо первой же выданной порцией: считает штрафы, потолок питательности, баланду и насыщение варки. */
    private void finish() {
        boolean fry = this.cookMode == Mode.STIR_FRY;
        List<ItemStack> filled = new ArrayList<>();
        for (ItemStack stack : this.inputs) {
            if (!stack.isEmpty()) {
                filled.add(CutFoodItem.resolve(stack));
            }
        }
        float progress = this.slots.average(this.inputs);
        // строгая оценка: порча тянет вниз, простая готовка без усилий в котле остаётся «Обычной»
        float technique = Mth.clamp(CookScoring.technique(filled, progress, 0, fry), 0.0F, 100.0F);
        technique = CookScoring.rebalance(technique, this.slots.burned(this.inputs), this.slots.overcooked(this.inputs),
                CookScoring.hasEffort(filled, List.of(), this.hasSeasoning(), false));
        float graceProgress = OVERCOOK_AFTER_TICKS * 100.0F / this.baseTicks(this.cookMode);
        SlotCooking.Penalty penalty = this.slots.servingPenalty(this.inputs, fry)
                .plusLoss(OVERCOOK_HUNGER_LOSS * this.slots.above(this.inputs, 100.0F + graceProgress));
        boolean gruel = filled.size() < GRUEL_BELOW_INGREDIENTS;
        ItemStack dish = CustomDish.build(filled, progress, fry, technique, Technique.fromScore(Math.round(technique)),
                penalty.ruined(), gruel ? GRUEL_CAP_POINTS : DISH_CAP_POINTS,
                fry ? CookMethod.FRIED : CookMethod.BOILED, 0, penalty);
        FoodProperties food = dish.get(DataComponents.FOOD);
        if (food != null && this.cookMode == Mode.BOIL) {
            dish.set(DataComponents.FOOD, new FoodProperties(food.nutrition(), food.saturation() * BOIL_SATURATION_FACTOR,
                    food.canAlwaysEat(), food.eatSeconds(), food.usingConvertsTo(), food.effects()));
        }
        if (gruel) {
            DishInfo gruelInfo = dish.get(ModComponents.DISH_INFO.get());
            if (gruelInfo != null) {
                dish.set(ModComponents.DISH_INFO.get(), gruelInfo.withTraits(gruelInfo.traits() | DishTraits.GRUEL));
            }
            dish.set(DataComponents.CUSTOM_NAME, Component.translatable("item.kaleidoscope_cuisine.gruel")
                    .withStyle(style -> style.withItalic(false)));
        }
        if (this.level != null) {
            this.seasoning.applyTo(dish, this.level.getGameTime()); // соусы, специи и зелень, добавленные во время готовки
        }
        FoodEffects.rewardMasterBudget(dish); // «Шедевр» с полным бюджетом добавок: «Сытый щит»
        this.result = dish;
        this.portions = PORTIONS;
        this.status = FINISHED;
        this.inputs.clear();
    }

    // ------------------------------------------------------------ приправы во время готовки (SeasoningVessel)

    /** Приправы, добавленные в котёл за эту готовку: переносятся в блюдо при первой выданной порции. */
    private final Seasoning seasoning = new Seasoning();

    @Override
    public Seasoning kcuisine$seasoning() {
        return this.seasoning;
    }

    @Override
    public boolean kcuisine$canSeasonNow() {
        return this.status == COOKING && !this.empty() && this.cookMode != Mode.NONE;
    }

    @Override
    public float kcuisine$cookProgress() {
        return this.slots.average(this.inputs);
    }

    @Override
    public boolean kcuisine$isSweetDish() {
        return IngredientRules.isSweet(this.inputs);
    }

    @Override
    public boolean kcuisine$hasSeasoning() {
        return this.seasoning.countsAsEffort();
    }

    /** Для оценки блюда при выдаче первой порции. */
    public boolean hasSeasoning() {
        return this.kcuisine$hasSeasoning();
    }

    @Override
    public void kcuisine$seasoningChanged() {
        this.sync();
    }

    private void clear() {
        this.seasoning.clear();
        for (int i = 0; i < this.inputs.size(); i++) {
            this.inputs.set(i, ItemStack.EMPTY);
        }
        this.slots.clear();
        this.status = IDLE;
        this.cookMode = Mode.NONE;
        this.oil = false;
        this.ticks = 0;
        this.portions = 0;
        this.result = ItemStack.EMPTY;
        this.sync();
    }

    // ------------------------------------------------------------ сообщения, синхронизация, сохранение

    private void tell(Player player, String key) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(Component.translatable(key), true);
        }
    }

    private void sync() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        this.seasoning.save(tag);
        super.saveAdditional(tag, registries);
        tag.putInt("Status", this.status);
        tag.putString("Mode", this.cookMode.name());
        tag.putBoolean("Oil", this.oil);
        tag.putInt("Ticks", this.ticks);
        tag.putInt("Evaporation", this.evaporation);
        tag.putInt("Stirs", this.stirs);
        tag.putInt("Portions", this.portions);
        tag.putIntArray("Slots", this.slots.toPercents());
        tag.put("Result", this.result.saveOptional(registries));
        net.minecraft.world.ContainerHelper.saveAllItems(tag, this.inputs, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        SafeNbt.run("приправы котла", () -> this.seasoning.load(tag));
        this.status = tag.getInt("Status");
        try {
            this.cookMode = Mode.valueOf(tag.getString("Mode"));
        } catch (IllegalArgumentException e) {
            this.cookMode = Mode.NONE;
        }
        this.oil = tag.getBoolean("Oil");
        this.legacyLid = tag.getBoolean("Lid"); // только старые сохранения: крышка тогда хранилась в BlockEntity
        this.ticks = tag.getInt("Ticks");
        this.evaporation = tag.getInt("Evaporation");
        this.stirs = tag.getInt("Stirs");
        this.portions = tag.getInt("Portions");
        this.slots.load(tag.getIntArray("Slots"));
        this.needsReconcile = true;
        this.result = ItemStack.EMPTY;
        for (int i = 0; i < this.inputs.size(); i++) {
            this.inputs.set(i, ItemStack.EMPTY);
        }
        // предметы из других модов читаются под защитой: удалённый мод оставляет пустой слот, а не ломает загрузку чанка
        SafeNbt.run("результат котла", () -> this.result = ItemStack.parseOptional(registries, tag.getCompound("Result")));
        SafeNbt.run("ингредиенты котла", () -> net.minecraft.world.ContainerHelper.loadAllItems(tag, this.inputs, registries));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
