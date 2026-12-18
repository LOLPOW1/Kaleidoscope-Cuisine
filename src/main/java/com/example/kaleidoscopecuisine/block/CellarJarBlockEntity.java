package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.item.CannedJarItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.Connection;
import net.minecraft.world.level.block.Block;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Хранит поставленную банку (весь предмет с компонентами) и ускоряет её выдержку в темноте. */
public class CellarJarBlockEntity extends BlockEntity {
    /** Освещённость ниже этого значения считается погребом. */
    private static final int DARK_LIGHT = 8;
    /** Раз в сколько тиков проверяем освещённость и добавляем ускорение. */
    private static final int CHECK_INTERVAL = 20;

    private ItemStack jar = ItemStack.EMPTY;

    public CellarJarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CELLAR_JAR.get(), pos, state);
    }

    public ItemStack getJar() {
        return this.jar;
    }

    public void setJar(ItemStack jar) {
        this.jar = jar;
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    /**
     * В тёмных условиях (освещённость < 8) выдержка идёт вдвое быстрее: каждую секунду срок созревания сдвигается ещё на
     * секунду. Метка созревания хранится в игровом времени, поэтому остальное время банка зреет и без этого тика.
     */
    public static void serverTick(Level level, BlockPos pos, BlockState state, CellarJarBlockEntity entity) {
        if (level.getGameTime() % CHECK_INTERVAL != 0 || entity.jar.isEmpty()) {
            return;
        }
        Long matureAt = entity.jar.get(ModComponents.MATURE_AT.get());
        if (matureAt == null || CannedJarItem.isUnsterilized(entity.jar) || level.getGameTime() >= matureAt
                || level.getMaxLocalRawBrightness(pos) >= DARK_LIGHT) {
            return;
        }
        entity.jar.set(ModComponents.MATURE_AT.get(), matureAt - CHECK_INTERVAL);
        entity.setChanged();
        if (level.getGameTime() >= matureAt - CHECK_INTERVAL) {
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL); // созрела: клиенту нужна обновлённая подсказка
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Jar", this.jar.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.jar = ItemStack.parseOptional(registries, tag.getCompound("Jar"));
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

    /**
     * Клиент получил содержимое банки уже ПОСЛЕ того, как чанк был перестроен по пакету о смене блока (тогда банка ещё
     * пустая, и цвет содержимого запёкся серым/стандартным). Перестраиваем чанк заново, чтобы BlockColor увидел банку.
     */
    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        super.onDataPacket(connection, packet, registries);
        if (this.level != null && this.level.isClientSide) {
            BlockState state = this.getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
        }
    }
}
