package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.example.kaleidoscopecuisine.item.SpicemillItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Содержимое поставленного Спецмола. При установке его берёт из компонента BUNDLE_CONTENTS предмета, при поломке
 * (loot_table copy_components) и «взять блок» отдаёт обратно: специи не пропадают.
 */
public class SpicemillBlockEntity extends BlockEntity {
    private List<ItemStack> spices = new ArrayList<>();

    public SpicemillBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SPICEMILL.get(), pos, state);
    }

    public List<ItemStack> getSpices() {
        return this.spices;
    }

    public int count() {
        int total = 0;
        for (ItemStack stack : this.spices) {
            total += stack.getCount();
        }
        return total;
    }

    /** Кладёт специи (до вместимости Спецмола); возвращает, сколько вошло. */
    public int insert(ItemStack stack) {
        int inserted = SpicemillItem.insert(this.spices, stack);
        if (inserted > 0) {
            this.setChanged();
        }
        return inserted;
    }

    /** Достаёт верхнюю стопку или пустой стек. */
    public ItemStack removeTop() {
        if (this.spices.isEmpty()) {
            return ItemStack.EMPTY;
        }
        this.setChanged();
        return this.spices.remove(0);
    }

    // ------------------------------------------------------------ компоненты предмета

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        this.spices = new ArrayList<>();
        for (ItemStack stack : input.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).items()) {
            this.spices.add(stack.copy());
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.copyOf(this.copySpices())));
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Spices");
    }

    private List<ItemStack> copySpices() {
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack stack : this.spices) {
            copy.add(stack.copy());
        }
        return copy;
    }

    // ------------------------------------------------------------ сохранение

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (ItemStack stack : this.spices) {
            list.add(stack.save(registries));
        }
        tag.put("Spices", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.spices = new ArrayList<>();
        for (Tag entry : tag.getList("Spices", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.parseOptional(registries, (CompoundTag) entry);
            if (!stack.isEmpty()) {
                this.spices.add(stack);
            }
        }
    }
}
