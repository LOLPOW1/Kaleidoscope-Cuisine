package com.example.kaleidoscopecuisine.mixin;

import com.example.kaleidoscopecuisine.advancement.ModAdvancements;
import com.example.kaleidoscopecuisine.cook.ChefSkill;
import net.minecraft.world.entity.player.Player;
import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.item.CutFoodItem;
import com.example.kaleidoscopecuisine.item.WaffleJam;
import com.example.kaleidoscopecuisine.modifier.ChopModifiers;
import com.example.kaleidoscopecuisine.util.CutBoardData;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import com.github.ysbbbbbb.kaleidoscopecookery.api.event.ChoppingBoardCutEvent;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.ChoppingBoardBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.ChoppingBoardRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRecipes;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.google.common.collect.Lists;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;

/**
 * Доска Kaleidoscope Cookery: нарезка любого продукта + виды нарезки.
 *
 * Правила для продукта, который принимает вок (WokFilter), если он не нарезан и не готовое блюдо:
 *  1) есть рецепт самого Kaleidoscope Cookery — работает он (даже если рецепт аддона «первый»), в том числе у рыбы
 *     (сашими); после базовых надрезов дальше режет наша система;
 *  2) продукт «базовый» (minecraft / kaleidoscope_cookery), а рецепты есть только у аддонов (Grilling и т.п.) —
 *     нарезка идёт нашей системой; сами рецепты аддонов НЕ удаляются, мы лишь выбираем свою нарезку на этой доске;
 *  3) продукт аддона, у которого есть рецепт аддона — рецепт аддона работает как обычно;
 *  4) рецептов нет вообще (например, Dinosaur Nugget) — наша нарезка: на доске рисуется обычный плоский значок предмета.
 * Каждый удар ножом даёт следующую форму: chunks -> strips -> slices -> julienne -> diced -> minced; после minced удары ничего не делают.
 * Результат нашей нарезки — предмет cut_food (форма и цвет продукта); результаты рецептов остаются стандартными предметами с cut_type.
 */
@Mixin(value = ChoppingBoardBlockEntity.class, priority = 500)
public abstract class ChoppingBoardBlockEntityMixin implements CutBoardData {
    @Unique private static final String KALEIDOSCOPE_NAMESPACE = "kaleidoscope_cookery";
    @Unique private static final Set<String> BASE_NAMESPACES = Set.of("minecraft", KALEIDOSCOPE_NAMESPACE);

    @Shadow private ResourceLocation modelId;
    @Shadow private int maxCutCount;
    @Shadow private int currentCutCount;
    @Shadow private ItemStack currentCutStack;
    @Shadow private List<ItemStack> results;

    /** Сколько ударов сделано сверх базовой нарезки (0 = брусочки, 1 = соломка, 2 = слайсы, 3 = кубики). */
    @Unique private int kcuisine$extraCuts;
    /** Сколько ударов занимает родная стадия рецепта Kaleidoscope (cut_count): до 6-го общего разреза результат остаётся родным. */
    @Unique private int kcuisine$nativeCuts;
    /** На каком по счёту ударе ножа родной результат (сашими, баранья отбивная...) превращается в наш cut_food: после 4 ударов родной стадии пустая рука забирает родной предмет, а 5-й удар ножом даёт cut_food. */
    @Unique private static final int CUT_FOOD_FROM_CUT = 5;
    /** true = на доске наша нарезка (нет рецепта доски или он отключён в пользу нашей). */
    @Unique private boolean kcuisine$ours;
    /**
     * Принудительная форма нарезки из chop_modifier.json (кость: minced) для предмета на доске или null. Пока она задана, предмет
     * режется только нашей системой и всегда выдаёт cut_food этой формы, независимо от числа ударов.
     */
    @Unique @Nullable private CutForm kcuisine$forced;
    /** true = на доске вафля (можно намазать вареньем); рисуется плоским значком, как наша нарезка. */
    @Unique private boolean kcuisine$waffle;

    @Override
    public boolean kcuisine$isOurs() {
        return this.kcuisine$ours || this.kcuisine$waffle;
    }

    @Override
    public CutForm kcuisine$currentForm() {
        return this.kcuisine$currentType();
    }

    // ---------- что делать, когда на доску кладут предмет ----------

    /**
     * Вафля ложится на доску целиком (без нарезки), а банка варенья в руке при вафле на доске намазывает варенье на неё.
     * Вафля с вареньем забирается обычным ПКМ, как готовый результат любого рецепта доски.
     */
    @Inject(method = "onPutItem", at = @At("HEAD"), cancellable = true)
    private void kcuisine$waffleAndJam(Level level, @Nullable LivingEntity user, ItemStack putOnItem,
                                       CallbackInfoReturnable<Boolean> cir) {
        if (this.kcuisine$waffle) {
            if (WaffleJam.canSpread(this.currentCutStack, putOnItem)) {
                if (!level.isClientSide && user != null) {
                    WaffleJam.spread(level, user, this.currentCutStack, putOnItem);
                    this.results = Lists.newArrayList(this.currentCutStack.copy());
                    this.kcuisine$changed(level);
                    level.playSound(null, this.kcuisine$self().getBlockPos(), SoundEvents.HONEY_BLOCK_PLACE,
                            SoundSource.BLOCKS, 1.0F, 1.2F);
                }
                cir.setReturnValue(true);
            }
            return;
        }
        if (putOnItem.is(ModItems.WAFFLE.get()) && this.results.isEmpty() && this.currentCutStack.isEmpty()) {
            this.modelId = null;
            this.maxCutCount = 0; // нечего резать: следующий ПКМ забирает вафлю
            this.currentCutCount = 0;
            this.currentCutStack = putOnItem.split(1);
            this.results = Lists.newArrayList(this.currentCutStack.copy());
            this.kcuisine$waffle = true;
            this.kcuisine$changed(level);
            this.kcuisine$placeSound(level);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "onPutItem", at = @At("HEAD"), cancellable = true)
    private void kcuisine$takePriority(Level level, @Nullable LivingEntity user, ItemStack putOnItem,
                                       CallbackInfoReturnable<Boolean> cir) {
        if (putOnItem.is(ModTags.INGREDIENT_BLACKLIST)) {
            cir.setReturnValue(false); // чёрный список датапака: на доску не кладётся ничего оттуда (в том числе кожа)
            return;
        }
        if (!CuisineConfig.CHOPPING_ENABLED.get() || !this.results.isEmpty() || putOnItem.isEmpty()
                || putOnItem.is(ModItems.WAFFLE.get())) {
            return;
        }
        if (putOnItem.has(ModComponents.CUT_FORM.get())) {
            cir.setReturnValue(false); // уже нарезано: повторно не режется, чужие рецепты его не заберут
            return;
        }
        if (putOnItem.is(ItemTags.LEAVES)) {
            // листва режется одним ударом в рубленую зелень (chopped_herbs); цвет листа запоминается в результате (kcuisine$tagResult)
            this.modelId = null;
            this.maxCutCount = 1;
            this.currentCutCount = 0;
            int herbTake = user instanceof Player chef ? Math.min(putOnItem.getCount(), ChefSkill.cutCount(chef)) : 1;
            this.currentCutStack = putOnItem.split(herbTake);
            this.results = Lists.newArrayList(new ItemStack(ModItems.CHOPPED_HERBS.get()));
            this.kcuisine$extraCuts = 0;
            this.kcuisine$ours = false;
            this.kcuisine$changed(level);
            this.kcuisine$placeSound(level);
            cir.setReturnValue(true);
            return;
        }
        // предмет из chop_modifier.json режется всегда, даже если это не еда, и только заданной формой
        CutForm forcedShape = ChopModifiers.forcedShape(putOnItem);
        if (forcedShape == null && !kcuisine$isCuttable(level, putOnItem)) {
            return; // не продукт — обычная логика
        }

        SingleRecipeInput input = new SingleRecipeInput(putOnItem);
        RecipeHolder<ChoppingBoardRecipe> kaleidoscope = null;
        RecipeHolder<ChoppingBoardRecipe> first = null;
        boolean hasAddonRecipe = false;
        for (RecipeHolder<ChoppingBoardRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.CHOPPING_BOARD_RECIPE)) {
            if (!holder.value().matches(input, level)) {
                continue;
            }
            if (first == null) {
                first = holder;
            }
            if (KALEIDOSCOPE_NAMESPACE.equals(holder.id().getNamespace())) {
                if (kaleidoscope == null) kaleidoscope = holder;
            } else {
                hasAddonRecipe = true;
            }
        }

        if (forcedShape != null) {
            // принудительная форма: родные рецепты доски (3D-стадии) обходим, режет только наша система
            kaleidoscope = null;
            hasAddonRecipe = false;
        }
        // сначала родная нарезка Kaleidoscope, в том числе у рыбы (около 6 надрезов до сашими). Наша нарезка начинается
        // только дальше: сашими и всё, что режут после базовых надрезов, превращается в наши кусочки (kcuisine$nextStage)
        if (kaleidoscope != null) {
            if (first == kaleidoscope) {
                return; // рецепт Kaleidoscope и так выигрывает
            }
            this.kcuisine$applyRecipe(level, putOnItem, kaleidoscope.value()); // Kaleidoscope важнее аддонов
            cir.setReturnValue(true);
            return;
        }
        boolean baseItem = BASE_NAMESPACES.contains(BuiltInRegistries.ITEM.getKey(putOnItem.getItem()).getNamespace());
        if (hasAddonRecipe && !baseItem) {
            return; // предмет аддона с рецептом аддона — совместимость, не трогаем
        }

        // наша нарезка (базовый продукт с рецептом только у аддона, либо продукт вообще без рецепта)
        this.modelId = null;
        this.maxCutCount = 1; // первый удар ножом сразу даёт первую форму (chunks), дальше каждый удар — следующая
        this.currentCutCount = 0;
        // навык шефа (если включён): на доску кладётся до 2-3 одинаковых предметов, и каждый удар режет их все сразу
        int take = user instanceof Player chef ? Math.min(putOnItem.getCount(), ChefSkill.cutCount(chef)) : 1;
        this.currentCutStack = putOnItem.split(take);
        this.results = Lists.newArrayList(new ItemStack(ModItems.CUT_FOOD.get())); // заглушка: настоящая нарезка собирается при выдаче
        this.kcuisine$extraCuts = 0;
        this.kcuisine$forced = forcedShape;
        this.kcuisine$ours = true;
        this.kcuisine$changed(level);
        this.kcuisine$placeSound(level);
        cir.setReturnValue(true);
    }

    /**
     * Рецепт доски приняла родная логика Kaleidoscope (рецепт выигрывает сам или это рецепт аддона): число её ударов берётся из
     * maxCutCount. Без этого kcuisine$nativeCuts оставалось нулём (или числом прошлого блюда), смещение стадий считалось неверно, а
     * нарезка 3D-продукта застревала на ранних формах.
     */
    @Inject(method = "onPutItem", at = @At("RETURN"))
    private void kcuisine$rememberNativeCuts(Level level, @Nullable LivingEntity user, ItemStack putOnItem,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !this.kcuisine$ours && !this.kcuisine$waffle && this.modelId != null) {
            this.kcuisine$nativeCuts = this.maxCutCount;
            this.kcuisine$extraCuts = 0;
        }
    }

    @Unique
    private void kcuisine$applyRecipe(Level level, ItemStack putOnItem, ChoppingBoardRecipe recipe) {
        this.modelId = recipe.getModelId();
        this.maxCutCount = recipe.getCutCount();
        this.kcuisine$nativeCuts = recipe.getCutCount();
        this.currentCutCount = 0;
        this.currentCutStack = putOnItem.split(1);
        this.results = recipe.getResults();
        this.kcuisine$extraCuts = 0;
        this.kcuisine$ours = false;
        this.kcuisine$changed(level);
        this.kcuisine$placeSound(level);
    }

    // ---------- каждый удар после базовой нарезки = следующая ступень ----------

    /** Первый удачный надрез игрока на доске открывает вкладку достижений. */
    @Inject(method = "onCutItem", at = @At("RETURN"))
    private void kcuisine$firstCut(Level level, @Nullable LivingEntity user, ItemStack cutterItem, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && user instanceof ServerPlayer player) {
            ModAdvancements.award(player, ModAdvancements.ROOT);
        }
    }

    @Inject(method = "onCutItem", at = @At("HEAD"), cancellable = true)
    private void kcuisine$nextStage(Level level, @Nullable LivingEntity user, ItemStack cutterItem,
                                    CallbackInfoReturnable<Boolean> cir) {
        if (!CuisineConfig.CHOPPING_ENABLED.get() || this.kcuisine$waffle || this.results.isEmpty()
                || this.currentCutCount < this.maxCutCount) {
            return; // доска пуста или базовая нарезка ещё не закончена — работает Kaleidoscope
        }
        if (!cutterItem.is(TagMod.KITCHEN_KNIFE) || !this.kcuisine$hasTaggableResult()) {
            return; // не нож или нечего помечать — Kaleidoscope выдаст результат
        }
        if (this.kcuisine$forced != null) {
            cir.setReturnValue(false); // форма задана chop_modifier.json: следующие удары ничего не меняют, результат забирается рукой
            return;
        }
        if (this.kcuisine$extraCuts - this.kcuisine$formOffset() >= CutForm.values().length - 1) {
            cir.setReturnValue(false); // minced — последняя форма: дальнейшие удары ничего не делают
            return;
        }
        // Kaleidoscope Cookery 1.8.0 сообщает о каждом надрезе событиями: наши дополнительные удары тоже проходят через них,
        // чтобы чужие моды могли отменить удар (Pre) или отреагировать на него (Post)
        ChoppingBoardCutEvent.Pre preEvent = new ChoppingBoardCutEvent.Pre(level, user, cutterItem, this.kcuisine$self());
        if (NeoForge.EVENT_BUS.post(preEvent).isCanceled()) {
            cir.setReturnValue(false);
            return;
        }
        this.kcuisine$extraCuts++;
        if (user instanceof ServerPlayer chefPlayer) {
            ChefSkill.addXp(chefPlayer, this.currentCutStack.getCount());
        }
        this.kcuisine$self().playParticlesSound();
        this.kcuisine$changed(level);
        if (!level.isClientSide && user instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.chopping.progress",
                    this.kcuisine$typeName()), true);
        }
        NeoForge.EVENT_BUS.post(new ChoppingBoardCutEvent.Post(level, user, cutterItem, this.kcuisine$self()));
        cir.setReturnValue(true);
    }

    // ---------- результат получает cut_type ----------

    @ModifyArg(method = "onCutItem",
            at = @At(value = "INVOKE",
                    target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/blockentity/kitchen/ChoppingBoardBlockEntity;"
                            + "popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
                            + "Lnet/minecraft/world/item/ItemStack;)V"),
            index = 2)
    private ItemStack kcuisine$tagResult(ItemStack result) {
        if (!CuisineConfig.CHOPPING_ENABLED.get() || this.kcuisine$waffle) {
            return result;
        }
        if (result.is(ModItems.CHOPPED_HERBS.get()) && this.currentCutStack.is(ItemTags.LEAVES)) {
            // рубленая зелень: цвет задаёт лист (ItemColor), столько порций, сколько листьев лежало на доске
            result.set(ModComponents.CUT_SOURCE.get(), BuiltInRegistries.ITEM.getKey(this.currentCutStack.getItem()));
            result.setCount(this.currentCutStack.getCount());
            return result;
        }
        if (this.kcuisine$ours) {
            // наша нарезка: предмет cut_food (серый шаблон формы + цвет продукта)
            ItemStack cut = CutFoodItem.create(this.currentCutStack, this.kcuisine$currentType());
            cut.setCount(this.currentCutStack.getCount()); // нарезано столько предметов, сколько лежало на доске
            return cut;
        }
        if (kcuisine$isTaggable(result)) {
            // общее число ударов = удары родной стадии + наши дополнительные; родной результат остаётся родным на ударах 1-4
            // (рука забирает его как есть), а начиная с 5-го удара ножом превращается в наш cut_food
            // (при родной стадии из 5 и больше ударов это первый же лишний удар)
            if (this.kcuisine$extraCuts > 0 && this.kcuisine$nativeCuts + this.kcuisine$extraCuts >= CUT_FOOD_FROM_CUT) {
                // нарезали дальше родной стадии Kaleidoscope (сашими, бараньи рёбрышки...): вместо исходного предмета и его спрайта
                // выдаём наш cut_food той же формы (серый шаблон формы, цвет берётся у результата рецепта)
                ItemStack cut = CutFoodItem.create(result, this.kcuisine$currentType());
                cut.setCount(result.getCount());
                return cut;
            }
            // родной результат рецепта выдаётся как есть: без нашей формы нарезки и строки в подсказке
        }
        return result;
    }

    // ---------- сброс и сохранение ----------

    @Inject(method = "resetBoardData", at = @At("HEAD"))
    private void kcuisine$reset(CallbackInfo ci) {
        this.kcuisine$extraCuts = 0;
        this.kcuisine$nativeCuts = 0;
        this.kcuisine$forced = null;
        this.kcuisine$ours = false;
        this.kcuisine$waffle = false;
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void kcuisine$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        tag.putInt("KcuisineExtraCuts", this.kcuisine$extraCuts);
        tag.putInt("KcuisineNativeCuts", this.kcuisine$nativeCuts);
        tag.putBoolean("KcuisineOurs", this.kcuisine$ours);
        tag.putBoolean("KcuisineWaffle", this.kcuisine$waffle);
        if (this.kcuisine$forced != null) {
            tag.putString("KcuisineForced", this.kcuisine$forced.getSerializedName());
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void kcuisine$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        this.kcuisine$extraCuts = tag.getInt("KcuisineExtraCuts");
        this.kcuisine$nativeCuts = tag.getInt("KcuisineNativeCuts");
        this.kcuisine$ours = tag.getBoolean("KcuisineOurs");
        this.kcuisine$waffle = tag.getBoolean("KcuisineWaffle");
        this.kcuisine$forced = null;
        if (tag.contains("KcuisineForced")) {
            CutForm.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag.get("KcuisineForced"))
                    .resultOrPartial(error -> { })
                    .ifPresent(form -> this.kcuisine$forced = form);
        }
    }

    // ---------- helpers ----------

    /** Те же правила, что у вока и соковыжималки (IngredientRules.isIngredient). */
    @Unique
    private static boolean kcuisine$isCuttable(Level level, ItemStack stack) {
        return IngredientRules.isIngredient(level, stack);
    }

    /** Результаты рецептов доски помечаем, только если они съедобные (кости, тесто и прочее не трогаем). */
    @Unique
    private static boolean kcuisine$isTaggable(ItemStack stack) {
        return !stack.isEmpty() && (stack.has(DataComponents.FOOD) || stack.is(ModTags.WOK_INGREDIENTS));
    }

    @Unique
    private boolean kcuisine$hasTaggableResult() {
        if (this.kcuisine$ours) {
            return true;
        }
        for (ItemStack result : this.results) {
            if (kcuisine$isTaggable(result)) {
                return true;
            }
        }
        return false;
    }

    @Unique
    private ChoppingBoardBlockEntity kcuisine$self() {
        return (ChoppingBoardBlockEntity) (Object) this;
    }

    /**
     * Сколько лишних ударов уходит на сам переход от родного результата к нашему cut_food: у своей нарезки 0, у родной стадии
     * Kaleidoscope (3D-модель) столько, сколько не хватает родным ударам до CUT_FOOD_FROM_CUT (минимум 1). Первой формой (chunks)
     * считается удар с номером offset, а minced достигается на offset + 5 лишнем ударе: лимит ударов зависит от смещения.
     */
    @Unique
    private int kcuisine$formOffset() {
        return this.kcuisine$ours ? 0 : Math.max(1, CUT_FOOD_FROM_CUT - this.kcuisine$nativeCuts);
    }

    @Unique
    private CutForm kcuisine$currentType() {
        if (this.kcuisine$forced != null) {
            return this.kcuisine$forced; // chop_modifier.json: форма задана предметом, а не числом ударов
        }
        // своя нарезка начинается с chunks; у родной стадии Kaleidoscope первым наш cut_food даёт удар-порог (тоже chunks)
        return CutForm.values()[Mth.clamp(this.kcuisine$extraCuts - this.kcuisine$formOffset(), 0, CutForm.values().length - 1)];
    }

    @Unique
    private Component kcuisine$typeName() {
        return Component.translatable("cut_type.kaleidoscope_cuisine." + this.kcuisine$currentType().getSerializedName());
    }

    @Unique
    private void kcuisine$placeSound(Level level) {
        if (!level.isClientSide) {
            level.playSound(null, this.kcuisine$self().getBlockPos(),
                    SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
        }
    }

    /** Сохранить и отправить клиентам актуальное состояние блок-энтити. */
    @Unique
    private void kcuisine$changed(Level level) {
        ChoppingBoardBlockEntity self = this.kcuisine$self();
        self.setChanged();
        if (!level.isClientSide) {
            BlockPos pos = self.getBlockPos();
            BlockState state = self.getBlockState();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }
}
