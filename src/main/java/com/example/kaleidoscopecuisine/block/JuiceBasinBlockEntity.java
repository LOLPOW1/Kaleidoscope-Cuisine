package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.advancement.ModAdvancements;
import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.example.kaleidoscopecuisine.cook.MixedLiquid;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.util.SafeNbt;
import com.example.kaleidoscopecuisine.data.SpiceType;
import com.example.kaleidoscopecuisine.juice.JuiceHelper;
import com.example.kaleidoscopecuisine.naming.Naming;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Содержимое Таза. Вместимость 3 слоя.
 * <ul>
 * <li>Сок: 1 ингредиент = 1 слой. Ингредиенты лежат целыми, пока их не раздавят: ногами (2 прыжка на каждый слой), булавой
 * или поршнем (сразу все); после этого каждый становится слоем сока своего вида.</li>
 * <li>Жир: вода (до 3 слоёв) и мясо (#c:meat), таз над огнём, костром, магмой или лавой. Вода выпаривается по слою за
 * 10 секунд; слой, выпаренный при мясе, оставляет слой жира (на мясо), без мяса оставляет 1 соль.</li>
 * </ul>
 * Слои забираются стеклянными бутылками по одному. Слои, содержимое и соль отражаются в состоянии блока (модель) и
 * синхронизируются клиенту (цвет, предметы).
 */
public class JuiceBasinBlockEntity extends BlockEntity {
    public static final int CAPACITY = 3;
    private static final int EVAPORATE_TICKS = 200;
    private static final int STOMPS_PER_LAYER = 2;

    private final List<ItemStack> ingredients = new ArrayList<>();
    private final List<ResourceLocation> juices = new ArrayList<>();
    /** Мясо, брошенное в воду: каждый выпаренный слой воды превращает один кусок в слой жира. */
    private final List<ItemStack> meats = new ArrayList<>();
    private final List<ResourceLocation> fats = new ArrayList<>();
    /** Три ингредиента, настаивающиеся в воде над огнём: когда слой воды выпаривается, они сливаются в слой смешанной жидкости. */
    private final List<ItemStack> infusion = new ArrayList<>();
    private final List<MixedLiquid> mixed = new ArrayList<>();
    /** Сколько раз на таз прыгнули с момента последнего раздавливания. */
    private int stomps;
    private int water;
    private int salt;
    private int heatTicks;

    public JuiceBasinBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.JUICE_BASIN.get(), pos, state);
    }

    public List<ItemStack> getIngredients() {
        return this.ingredients;
    }

    public List<ResourceLocation> getJuices() {
        return this.juices;
    }

    public List<ItemStack> getMeats() {
        return this.meats;
    }

    public List<ItemStack> getInfusion() {
        return this.infusion;
    }

    /** Источники цвета жидкости в тазу: слои сока и продукты слоёв смешанной жидкости (для окраски на клиенте). */
    public List<ResourceLocation> getTintSources() {
        List<ResourceLocation> sources = new ArrayList<>(this.juices);
        this.mixed.forEach(layer -> sources.addAll(layer.sources()));
        return sources;
    }

    public boolean hasWater() {
        return this.water > 0;
    }

    /** Занятые слои: вода, сок, жир и целые ингредиенты (в сумме не больше 3). */
    private int used() {
        return this.water + this.juices.size() + this.fats.size() + this.mixed.size() + this.ingredients.size();
    }

    // ------------------------------------------------------------ действия игрока (только сервер)

    /**
     * Кладёт один предмет. Ингредиент для сока принимается в сухой таз; мясо для жира принимается, пока в тазу есть вода.
     * false = не принят.
     */
    public boolean addIngredient(Player player, ItemStack stack) {
        ResourceLocation id = JuiceHelper.sourceId(stack);
        boolean meat = JuiceHelper.isFatSource(id);
        if (meat) {
            if (this.water <= 0 || this.meats.size() >= CAPACITY || !this.infusion.isEmpty()) {
                return false;
            }
            this.meats.add(stack.copyWithCount(1));
        } else if (this.water > 0) {
            // настой: любые три ингредиента в воде (над огнём сольются в смешанную жидкость); мясо для жира с ними не мешается
            if (!this.meats.isEmpty() || this.infusion.size() >= MixedLiquid.INGREDIENTS || JuiceHelper.accept(this.level, stack) == null) {
                return false;
            }
            this.infusion.add(stack.copyWithCount(1));
        } else {
            if (this.water > 0 || !this.fats.isEmpty() || this.used() >= CAPACITY || JuiceHelper.accept(this.level, stack) == null) {
                return false;
            }
            this.ingredients.add(stack.copyWithCount(1));
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        this.level.playSound(null, this.worldPosition, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.6F, 1.3F);
        this.sync();
        return true;
    }

    /** Пустая рука: сначала собирает соль, иначе (Shift) возвращает последний целый ингредиент. */
    public boolean emptyHand(Player player) {
        if (this.salt > 0) {
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModItems.SPICES.get(SpiceType.SALT).get(), this.salt));
            this.salt = 0;
            this.level.playSound(null, this.worldPosition, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F);
            this.sync();
            return true;
        }
        if (player.isShiftKeyDown() && (!this.ingredients.isEmpty() || !this.meats.isEmpty() || !this.infusion.isEmpty())) {
            List<ItemStack> from = !this.meats.isEmpty() ? this.meats : !this.infusion.isEmpty() ? this.infusion : this.ingredients;
            ItemHandlerHelper.giveItemToPlayer(player, from.remove(from.size() - 1));
            this.sync();
            return true;
        }
        return false;
    }

    /** Ведро воды заполняет пустой таз до 3 слоёв, бутылка воды добавляет слой. */
    public boolean addWater(Player player, ItemStack stack) {
        boolean bucket = stack.is(Items.WATER_BUCKET);
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        boolean bottle = stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER);
        // целые ингредиенты не мешают воде: они промокают и становятся ингредиентами настоя (до 3, без мяса и жира)
        int soaking = this.ingredients.size();
        if ((!bucket && !bottle) || !this.juices.isEmpty() || this.used() - soaking >= CAPACITY || (bucket && this.used() - soaking > 0)
                || (soaking > 0 && (!this.fats.isEmpty() || !this.meats.isEmpty() || soaking + this.infusion.size() > MixedLiquid.INGREDIENTS))) {
            return false;
        }
        if (soaking > 0) {
            this.infusion.addAll(this.ingredients);
            this.ingredients.clear();
            this.stomps = 0;
        }
        this.water = bucket ? CAPACITY : this.water + 1;
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(bucket ? Items.BUCKET : Items.GLASS_BOTTLE));
        }
        this.level.playSound(null, this.worldPosition, bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY,
                SoundSource.BLOCKS, 0.8F, 1.0F);
        this.sync();
        return true;
    }

    /** Стеклянная бутылка забирает верхний слой: бутылка сока, а из воды бутылка воды. */
    public boolean fillBottle(Player player, ItemStack bottle) {
        ItemStack filled;
        boolean named = true; // сок и жир предлагают дать название, вода нет
        if (this.water > 0) {
            named = false;
            this.water--;
            filled = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        } else if (!this.juices.isEmpty()) {
            ResourceLocation id = this.juices.remove(this.juices.size() - 1);
            filled = JuiceHelper.makeBottle(id, JuiceHelper.dataFor(id));
        } else if (!this.mixed.isEmpty()) {
            filled = this.mixed.remove(this.mixed.size() - 1).toBottle(); // смешанная жидкость
            named = false;
        } else if (!this.fats.isEmpty()) {
            ResourceLocation id = this.fats.remove(this.fats.size() - 1);
            filled = JuiceHelper.makeFatBottle(id, JuiceHelper.dataFor(id));
        } else {
            return false;
        }
        if (!player.getAbilities().instabuild) {
            bottle.shrink(1);
        }
        if (named && player instanceof ServerPlayer serverPlayer) {
            Naming.giveWithNaming(serverPlayer, filled, filled.getHoverName().getString());
        } else {
            ItemHandlerHelper.giveItemToPlayer(player, filled);
        }
        this.level.playSound(null, this.worldPosition, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
        this.sync();
        return true;
    }

    /**
     * Пустая деревянная миска (Items.BOWL) сливает весь сок из таза: слои сока и смешанной жидкости пропадают, предмет игрок не
     * получает, миска остаётся в руке. false = сока в тазу нет (клик уходит дальше).
     */
    public boolean drainJuice() {
        if (this.level == null || (this.juices.isEmpty() && this.mixed.isEmpty())) {
            return false;
        }
        this.juices.clear();
        this.mixed.clear();
        this.level.playSound(null, this.worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.3F);
        this.level.playSound(null, this.worldPosition, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.6F, 0.8F);
        if (this.level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SPLASH, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.4,
                    this.worldPosition.getZ() + 0.5, 10, 0.25, 0.1, 0.25, 0.1);
        }
        this.sync();
        return true;
    }

    /**
     * Прыжок на таз: каждые 2 прыжка сразу давят один ингредиент в слой сока (3 ингредиента: после 2 прыжков первый слой
     * уже сок, а два целых остаются; после 4 второй; после 6 все три).
     */
    public void stomp(Level level, @Nullable net.minecraft.world.entity.LivingEntity by) {
        if (level.isClientSide || this.ingredients.isEmpty()) {
            return;
        }
        this.stomps++;
        level.playSound(null, this.worldPosition, SoundEvents.SLIME_BLOCK_STEP, SoundSource.BLOCKS, 0.7F, 0.8F + 0.1F * this.stomps);
        if (this.stomps >= STOMPS_PER_LAYER) {
            this.stomps = 0;
            this.crushOne(level);
            if (by instanceof ServerPlayer player) {
                ModAdvancements.award(player, ModAdvancements.NO_SHOES); // раздавил сок ногами
            }
        } else {
            this.setChanged();
        }
    }

    /** Давит первый целый ингредиент в слой сока своего вида (по одному за каждые 2 прыжка). */
    private void crushOne(Level level) {
        ItemStack stack = this.ingredients.remove(0);
        this.juices.add(JuiceHelper.sourceId(stack));
        level.playSound(null, this.worldPosition, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 0.9F, 0.9F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SPLASH, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.4,
                    this.worldPosition.getZ() + 0.5, 8, 0.25, 0.1, 0.25, 0.1);
        }
        this.sync();
    }

    /** Раздавливает все целые ингредиенты сразу (булава, поршень): каждый становится слоем сока своего вида. */
    public void crush(Level level) {
        if (level.isClientSide || this.ingredients.isEmpty()) {
            return;
        }
        for (ItemStack stack : this.ingredients) {
            this.juices.add(JuiceHelper.sourceId(stack));
        }
        this.ingredients.clear();
        this.stomps = 0;
        level.playSound(null, this.worldPosition, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 0.9F, 0.9F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SPLASH, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.4,
                    this.worldPosition.getZ() + 0.5, 12, 0.25, 0.1, 0.25, 0.1);
        }
        this.sync();
    }

    // ------------------------------------------------------------ выпаривание воды

    /** Огонь, огонь душ, горящий костёр, магма или лава прямо под тазом. */
    private boolean isHeated(Level level) {
        BlockState below = level.getBlockState(this.worldPosition.below());
        // как у вока Kaleidoscope: горящие плиты и печи (свойство lit) и блоки-источники тепла без lit, плюс огонь, лава и магма
        if (below.hasProperty(BlockStateProperties.LIT) && below.getValue(BlockStateProperties.LIT)) {
            return true;
        }
        return below.is(BlockTags.FIRE) || below.is(Blocks.MAGMA_BLOCK) || below.is(TagMod.HEAT_SOURCE_BLOCKS_WITHOUT_LIT)
                || level.getFluidState(this.worldPosition.below()).is(FluidTags.LAVA);
    }

    public void serverTick(Level level) {
        if (this.water <= 0 || !(level instanceof ServerLevel serverLevel)) {
            this.heatTicks = 0;
            return;
        }
        if (!this.isHeated(level)) {
            this.heatTicks = 0;
            return;
        }
        this.heatTicks++;
        if (this.infusion.size() == MixedLiquid.INGREDIENTS && this.heatTicks % 10 == 0) {
            // настой томится: пузырьки над тазом показывают, что три ингредиента варятся в одну жидкость
            serverLevel.sendParticles(ParticleTypes.BUBBLE_POP, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.75,
                    this.worldPosition.getZ() + 0.5, 3, 0.2, 0.05, 0.2, 0.01);
        }
        if (this.heatTicks % 20 == 0) {
            serverLevel.sendParticles(ParticleTypes.CLOUD, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5,
                    this.worldPosition.getZ() + 0.5, 2, 0.2, 0.05, 0.2, 0.01);
            level.playSound(null, this.worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.15F, 1.6F);
        }
        if (this.heatTicks >= EVAPORATE_TICKS) {
            this.heatTicks = 0;
            this.water--;
            if (this.infusion.size() == MixedLiquid.INGREDIENTS) {
                // три ингредиента сварились в одну жидкость: слой воды заменился слоем смешанной жидкости
                long seed = MixedLiquid.seedOf(this.infusion, this.worldPosition.asLong());
                this.mixed.add(MixedLiquid.brew(this.infusion, seed));
                this.infusion.clear();
                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.6,
                        this.worldPosition.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.0);
            } else if (!this.meats.isEmpty()) {
                this.fats.add(JuiceHelper.sourceId(this.meats.remove(0))); // слой воды ушёл, кусок мяса отдал слой жира
            } else {
                this.salt = Math.min(CAPACITY, this.salt + 1);
            }
            this.sync();
        }
    }

    // ------------------------------------------------------------ состояние блока и синхронизация

    /** Переносит слои, содержимое и соль в состояние блока (модель выбирается по нему) и рассылает клиентам. */
    private void sync() {
        this.setChanged();
        if (this.level == null) {
            return;
        }
        int layers = Math.min(CAPACITY, this.water + this.juices.size() + this.mixed.size() + this.fats.size());
        BasinContent content = this.water > 0 ? BasinContent.WATER
                : !this.juices.isEmpty() || !this.mixed.isEmpty() ? BasinContent.JUICE
                : !this.fats.isEmpty() ? BasinContent.FAT : BasinContent.NONE;
        BlockState state = this.getBlockState()
                .setValue(JuiceBasinBlock.LAYERS, layers)
                .setValue(JuiceBasinBlock.CONTENT, content)
                .setValue(JuiceBasinBlock.SALT, this.salt);
        this.level.setBlock(this.worldPosition, state, Block.UPDATE_ALL);
        this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
    }

    /** При разрушении ингредиенты и соль выпадают, сок и вода пропадают. */
    public void dropContents() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        for (ItemStack stack : this.ingredients) {
            net.minecraft.world.Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.3,
                    this.worldPosition.getZ() + 0.5, stack);
        }
        for (ItemStack stack : this.infusion) {
            net.minecraft.world.Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.3,
                    this.worldPosition.getZ() + 0.5, stack);
        }
        for (ItemStack stack : this.meats) {
            net.minecraft.world.Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.3,
                    this.worldPosition.getZ() + 0.5, stack);
        }
        if (this.salt > 0) {
            net.minecraft.world.Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.3,
                    this.worldPosition.getZ() + 0.5, new ItemStack(ModItems.SPICES.get(SpiceType.SALT).get(), this.salt));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag items = new ListTag();
        for (ItemStack stack : this.ingredients) {
            items.add(stack.save(registries));
        }
        tag.put("Ingredients", items);
        ListTag layers = new ListTag();
        for (ResourceLocation id : this.juices) {
            layers.add(StringTag.valueOf(id.toString()));
        }
        tag.put("Juices", layers);
        ListTag meatList = new ListTag();
        for (ItemStack stack : this.meats) {
            meatList.add(stack.save(registries));
        }
        tag.put("Meats", meatList);
        ListTag fatList = new ListTag();
        for (ResourceLocation id : this.fats) {
            fatList.add(StringTag.valueOf(id.toString()));
        }
        tag.put("Fats", fatList);
        ListTag infusionList = new ListTag();
        for (ItemStack stack : this.infusion) {
            infusionList.add(stack.save(registries));
        }
        tag.put("Infusion", infusionList);
        ListTag mixedList = new ListTag();
        for (MixedLiquid layer : this.mixed) {
            mixedList.add(layer.save());
        }
        tag.put("Mixed", mixedList);
        tag.putInt("Stomps", this.stomps);
        tag.putInt("Water", this.water);
        tag.putInt("Salt", this.salt);
        tag.putInt("Heat", this.heatTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.ingredients.clear();
        for (Tag entry : tag.getList("Ingredients", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.parseOptional(registries, (CompoundTag) entry);
            if (!stack.isEmpty()) {
                this.ingredients.add(stack);
            }
        }
        this.juices.clear();
        for (Tag entry : tag.getList("Juices", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(entry.getAsString());
            if (id != null) {
                this.juices.add(id);
            }
        }
        this.meats.clear();
        for (Tag entry : tag.getList("Meats", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.parseOptional(registries, (CompoundTag) entry);
            if (!stack.isEmpty()) {
                this.meats.add(stack);
            }
        }
        this.fats.clear();
        for (Tag entry : tag.getList("Fats", Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(entry.getAsString());
            if (id != null) {
                this.fats.add(id);
            }
        }
        this.infusion.clear();
        for (Tag entry : tag.getList("Infusion", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.parseOptional(registries, (CompoundTag) entry);
            if (!stack.isEmpty()) {
                this.infusion.add(stack);
            }
        }
        this.mixed.clear();
        for (Tag entry : tag.getList("Mixed", Tag.TAG_COMPOUND)) {
            SafeNbt.run("слой смешанной жидкости", () -> {
                MixedLiquid layer = MixedLiquid.load((CompoundTag) entry);
                if (layer != null) {
                    this.mixed.add(layer);
                }
            });
        }
        this.stomps = Math.max(0, tag.getInt("Stomps"));
        this.water = Math.min(CAPACITY, Math.max(0, tag.getInt("Water")));
        this.salt = Math.min(CAPACITY, Math.max(0, tag.getInt("Salt")));
        this.heatTicks = Math.max(0, tag.getInt("Heat"));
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
