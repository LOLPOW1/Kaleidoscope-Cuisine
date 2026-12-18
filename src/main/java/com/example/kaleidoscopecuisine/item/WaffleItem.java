package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.init.ModComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Вафля. Если на разделочной доске её намазали вареньем, у неё есть слой варенья (JAM_LAYER): цвет, название и вкус банки. */
public class WaffleItem extends Item {
    public WaffleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        DishInfo jam = stack.get(ModComponents.JAM_LAYER.get());
        if (jam == null || jam.ingredients().isEmpty()) {
            return super.getName(stack);
        }
        return Component.translatable("item.kaleidoscope_cuisine.waffle.jam",
                BuiltInRegistries.ITEM.get(jam.ingredients().get(0)).getDescription());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        DishInfo jam = stack.get(ModComponents.JAM_LAYER.get());
        if (jam == null) {
            return;
        }
        for (ResourceLocation id : jam.ingredients()) {
            tooltip.add(Component.literal("• ").append(BuiltInRegistries.ITEM.get(id).getDescription())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
