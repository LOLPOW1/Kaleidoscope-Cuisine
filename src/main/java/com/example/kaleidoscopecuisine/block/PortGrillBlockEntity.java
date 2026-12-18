package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Два места на решётке Порт-Гриля (левое и правое). В открытый гриль кладётся до двух порций жидкого теста; редстоун-сигнал
 * закрывает гриль и запускает выпечку (5 секунд), тесто на местах превращается в вафли. Готовые вафли не вылетают и не
 * горят: гриль открывается, и они лежат на решётке, пока игрок не заберёт их правым кликом. Содержимое мест
 * синхронизируется клиенту для отрисовки (PortGrillRenderer).
 */
public class PortGrillBlockEntity extends BlockEntity {
    public static final int SPOTS = 2;
    private static final int BAKE_TICKS = 100;

    private final NonNullList<ItemStack> spots = NonNullList.withSize(SPOTS, ItemStack.EMPTY);
    private int progress;
    private boolean baking;

    public PortGrillBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PORT_GRILL.get(), pos, state);
    }

    public ItemStack getSpot(int index) {
        return this.spots.get(index);
    }

    public boolean isBaking() {
        return this.baking;
    }

    private boolean hasBatter() {
        return this.spots.stream().anyMatch(s -> s.is(ModItems.LIQUID_BATTER.get()));
    }

    private boolean hasWaffles() {
        return this.spots.stream().anyMatch(s -> s.is(ModItems.WAFFLE.get()));
    }

    private boolean isOpen() {
        return this.getBlockState().getValue(PortGrillBlock.OPEN);
    }

    /** Кладёт одну порцию жидкого теста на свободное место открытого гриля. Только сервер. true = положено. */
    public boolean tryInsert(Player player, ItemStack stack) {
        if (!stack.is(ModItems.LIQUID_BATTER.get())) {
            return false;
        }
        if (this.baking || !this.isOpen() || this.hasWaffles()) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.kaleidoscope_cuisine.port_grill.closed"), true);
            return false;
        }
        for (int i = 0; i < SPOTS; i++) {
            if (this.spots.get(i).isEmpty()) {
                this.spots.set(i, stack.copyWithCount(1));
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                this.level.playSound(null, this.worldPosition, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
                this.syncToClients();
                return true;
            }
        }
        return false;
    }

    /** Пустая рука по открытому грилю: забрать готовые вафли. true = что-то забрано. */
    public boolean takeWaffles(Player player) {
        if (!this.hasWaffles()) {
            return false;
        }
        for (int i = 0; i < SPOTS; i++) {
            if (this.spots.get(i).is(ModItems.WAFFLE.get())) {
                ItemHandlerHelper.giveItemToPlayer(player, this.spots.get(i));
                this.spots.set(i, ItemStack.EMPTY);
            }
        }
        this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.2F);
        this.syncToClients();
        return true;
    }

    /** Shift + пустая рука: невыпеченное тесто возвращается игроку. */
    public void giveBack(Player player) {
        for (int i = 0; i < SPOTS; i++) {
            if (this.spots.get(i).is(ModItems.LIQUID_BATTER.get())) {
                ItemHandlerHelper.giveItemToPlayer(player, this.spots.get(i));
                this.spots.set(i, ItemStack.EMPTY);
            }
        }
        this.syncToClients();
    }

    /** При поломке всё, что лежит на решётке, выпадает предметами. */
    public void dropContents() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        for (ItemStack stack : this.spots) {
            Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.3,
                    this.worldPosition.getZ() + 0.5, stack);
        }
        this.spots.clear();
    }

    /** Закрыть гриль с тестом: выпечка начинается (вызывается кликом или редстоуном). */
    private void startBaking() {
        this.level.setBlock(this.worldPosition, this.getBlockState().setValue(PortGrillBlock.OPEN, false), Block.UPDATE_ALL);
        this.level.playSound(null, this.worldPosition, ModSounds.PORT_GRILL_CLOSE.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        this.baking = true;
        this.progress = 0;
        this.setChanged();
    }

    /**
     * Передний фронт редстоун-сигнала: открытый гриль с тестом закрывается и печёт; закрытый с тестом начинает печь; иначе
     * гриль просто открывается или закрывается.
     */
    public void onPulse() {
        if (this.baking || this.level == null) {
            return;
        }
        boolean open = this.isOpen();
        if (this.hasBatter()) {
            if (open) {
                this.startBaking();
            } else {
                this.baking = true;
                this.progress = 0;
                this.setChanged();
            }
            return;
        }
        this.toggle();
    }

    /** Открыть или закрыть гриль пустой рукой со звуком; закрытый гриль с тестом сразу ждёт сигнала редстоуна. */
    public void toggle() {
        boolean open = !this.isOpen();
        this.level.setBlock(this.worldPosition, this.getBlockState().setValue(PortGrillBlock.OPEN, open), Block.UPDATE_ALL);
        this.level.playSound(null, this.worldPosition, open ? ModSounds.PORT_GRILL_OPEN.get() : ModSounds.PORT_GRILL_CLOSE.get(),
                SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    public void serverTick(Level level) {
        if (!this.baking || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        this.progress++;
        if (this.progress % 12 == 1) {
            level.playSound(null, this.worldPosition, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.5F, 1.2F); // шипение выпечки
        }
        if (this.progress % 10 == 0) {
            serverLevel.sendParticles(ParticleTypes.CLOUD, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.2,
                    this.worldPosition.getZ() + 0.5, 1, 0.15, 0.02, 0.15, 0.01);
        }
        if (this.progress >= BAKE_TICKS) {
            // тесто превращается в вафли прямо на местах; вафли не вылетают и не пригорают
            for (int i = 0; i < SPOTS; i++) {
                if (this.spots.get(i).is(ModItems.LIQUID_BATTER.get())) {
                    this.spots.set(i, new ItemStack(ModItems.WAFFLE.get()));
                }
            }
            this.baking = false;
            this.progress = 0;
            level.setBlock(this.worldPosition, this.getBlockState().setValue(PortGrillBlock.OPEN, true), Block.UPDATE_ALL);
            level.playSound(null, this.worldPosition, ModSounds.PORT_GRILL_OPEN.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
            this.syncToClients();
        }
    }

    private void syncToClients() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    // ------------------------------------------------------------ сохранение и синхронизация

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.spots, registries);
        tag.putInt("Progress", this.progress);
        tag.putBoolean("Baking", this.baking);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.spots.clear();
        for (int i = 0; i < SPOTS; i++) {
            this.spots.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, this.spots, registries);
        this.progress = tag.getInt("Progress");
        this.baking = tag.getBoolean("Baking");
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
