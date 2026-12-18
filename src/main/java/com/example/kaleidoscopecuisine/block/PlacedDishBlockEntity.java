package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Хранит блюдо, поставленное в мир, целиком (предмет со всеми компонентами: еда и эффекты, вкус соуса, качество, название,
 * бренд). Внешний вид блока зависит только от его состояния (блюдо, укусы, поворот), поэтому клиенту данные нужны лишь для
 * «взять блок» в творческом режиме. Данные есть только у правой половины двухблочного блюда.
 */
public class PlacedDishBlockEntity extends BlockEntity {
    private ItemStack dish = ItemStack.EMPTY;

    public PlacedDishBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLACED_DISH.get(), pos, state);
    }

    public ItemStack getDish() {
        return this.dish;
    }

    public void setDish(ItemStack dish) {
        this.dish = dish;
        this.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Dish", this.dish.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.dish = ItemStack.parseOptional(registries, tag.getCompound("Dish"));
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
