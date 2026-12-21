package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.item.CannedJarItem;
import com.example.kaleidoscopecuisine.util.SafeNbt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Хранит поставленные банки блока (до {@link CellarJarBlock#MAX_JARS}, как свечи): каждая банка лежит целым предметом со
 * своими данными (содержимое, стерильность, выдержка, бренд), поэтому каждая выдерживается и возвращается отдельно. В тёмных
 * условиях выдержка идёт вдвое быстрее.
 */
public class CellarJarBlockEntity extends BlockEntity {
    /** Освещённость ниже этого значения считается погребом. */
    private static final int DARK_LIGHT = 8;
    /** Раз в сколько тиков проверяем освещённость и добавляем ускорение. */
    private static final int CHECK_INTERVAL = 20;

    private final List<ItemStack> jars = new ArrayList<>();

    public CellarJarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CELLAR_JAR.get(), pos, state);
    }

    public List<ItemStack> getJars() {
        return this.jars;
    }

    public int jarCount() {
        return this.jars.size();
    }

    /** Первая банка блока (для цвета, подсказки и совместимости); пустой стек, если банок нет. */
    public ItemStack getJar() {
        return this.jars.isEmpty() ? ItemStack.EMPTY : this.jars.get(0);
    }

    /** Банка по номеру слоя (для окраски каждой банки своим содержимым). */
    public ItemStack getJar(int index) {
        return index >= 0 && index < this.jars.size() ? this.jars.get(index) : ItemStack.EMPTY;
    }

    /** Заменяет всё содержимое одной банкой (первая установка блока). */
    public void setJar(ItemStack jar) {
        this.jars.clear();
        if (!jar.isEmpty()) {
            this.jars.add(jar);
        }
        this.changed();
    }

    /** Добавляет банку в блок; false, если уже {@link CellarJarBlock#MAX_JARS}. */
    public boolean addJar(ItemStack jar) {
        if (this.jars.size() >= CellarJarBlock.MAX_JARS || jar.isEmpty()) {
            return false;
        }
        this.jars.add(jar);
        this.changed();
        return true;
    }

    /** Забирает банку по номеру (остальные сдвигаются). */
    public ItemStack removeJar(int index) {
        if (index < 0 || index >= this.jars.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack removed = this.jars.remove(index);
        this.changed();
        return removed;
    }

    private void changed() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    /**
     * В тёмных условиях (освещённость < 8) выдержка каждой банки идёт вдвое быстрее: каждую секунду срок созревания
     * сдвигается ещё на секунду. Метка созревания хранится в игровом времени, поэтому остальное время банки зреют и без этого тика.
     */
    public static void serverTick(Level level, BlockPos pos, BlockState state, CellarJarBlockEntity entity) {
        if (level.getGameTime() % CHECK_INTERVAL != 0 || entity.jars.isEmpty() || level.getMaxLocalRawBrightness(pos) >= DARK_LIGHT) {
            return;
        }
        boolean changed = false;
        boolean matured = false;
        for (ItemStack jar : entity.jars) {
            Long matureAt = jar.get(ModComponents.MATURE_AT.get());
            if (matureAt == null || CannedJarItem.isUnsterilized(jar) || level.getGameTime() >= matureAt) {
                continue;
            }
            jar.set(ModComponents.MATURE_AT.get(), matureAt - CHECK_INTERVAL);
            changed = true;
            matured |= level.getGameTime() >= matureAt - CHECK_INTERVAL;
        }
        if (changed) {
            entity.setChanged();
        }
        if (matured) {
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL); // созрела: клиенту нужна обновлённая подсказка
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (ItemStack jar : this.jars) {
            list.add(jar.saveOptional(registries));
        }
        tag.put("Jars", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.jars.clear();
        // чтение под защитой: банка с продуктом из удалённого мода не должна ронять загрузку чанка
        SafeNbt.run("банки погреба", () -> {
            if (tag.contains("Jars", Tag.TAG_LIST)) {
                for (Tag entry : tag.getList("Jars", Tag.TAG_COMPOUND)) {
                    ItemStack jar = ItemStack.parseOptional(registries, (CompoundTag) entry);
                    if (!jar.isEmpty() && this.jars.size() < CellarJarBlock.MAX_JARS) {
                        this.jars.add(jar);
                    }
                }
            } else if (tag.contains("Jar", Tag.TAG_COMPOUND)) { // старый формат: одна банка
                ItemStack jar = ItemStack.parseOptional(registries, tag.getCompound("Jar"));
                if (!jar.isEmpty()) {
                    this.jars.add(jar);
                }
            }
        });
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
     * Клиент получил содержимое банок уже ПОСЛЕ того, как чанк был перестроен по пакету о смене блока (тогда банки ещё
     * пустые, и цвет содержимого запёкся серым/стандартным). Перестраиваем чанк заново, чтобы BlockColor увидел банки.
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
