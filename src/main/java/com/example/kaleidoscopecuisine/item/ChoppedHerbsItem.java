package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.init.ModComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Рубленая зелень. Лист, из которого она нарублена, хранится в компоненте CUT_SOURCE: от него зависит цвет (ItemColor) и
 * название: «Рубленая зелень (Дубовые листья)». Зелень без листа-источника называется просто «Рубленая зелень».
 */
public class ChoppedHerbsItem extends Item {
    public ChoppedHerbsItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceLocation source = stack.get(ModComponents.CUT_SOURCE.get());
        if (source != null) {
            Item leaf = BuiltInRegistries.ITEM.get(source);
            if (leaf != Items.AIR) {
                return Component.translatable("item.kaleidoscope_cuisine.chopped_herbs.named", leaf.getDescription());
            }
        }
        return super.getName(stack);
    }
}
