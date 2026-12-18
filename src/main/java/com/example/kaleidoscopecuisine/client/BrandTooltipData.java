package com.example.kaleidoscopecuisine.client;

import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

/** Строка подсказки бренда: иконка эмблемы 16x16 и название бренда с его оформлением, без каких-либо подписей. */
public record BrandTooltipData(ItemStack icon, Component name) implements TooltipComponent {
}
