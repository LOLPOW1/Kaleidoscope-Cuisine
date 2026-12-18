package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.item.SauceBottleItem;
import com.example.kaleidoscopecuisine.item.SpiceHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

/** Подсветка «взведённого» слота при нанесении соуса (двойной ПКМ) и строка «Приправлено» в подсказке блюда. */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID, value = Dist.CLIENT)
public final class SauceClientEvents {
    private static final int HIGHLIGHT = 0xFFFFD34A;

    @SubscribeEvent
    public static void onForeground(ContainerScreenEvent.Render.Foreground event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        int armed = SauceBottleItem.armedSlot(minecraft.player);
        if (armed < 0 || armed >= event.getContainerScreen().getMenu().slots.size()) {
            return;
        }
        Slot slot = event.getContainerScreen().getMenu().getSlot(armed);
        event.getGuiGraphics().renderOutline(slot.x - 1, slot.y - 1, 18, 18, HIGHLIGHT);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        addSeasoning(event, SauceBottleItem.saucesOf(event.getItemStack()), "tooltip.kaleidoscope_cuisine.sauced");
        addSeasoning(event, SpiceHelper.spicesOf(event.getItemStack()), "tooltip.kaleidoscope_cuisine.spiced");
    }

    /** Одна строка «Приправлено: A, B» со всеми соусами или специями блюда. */
    private static void addSeasoning(ItemTooltipEvent event, List<ResourceLocation> ids, String key) {
        if (ids.isEmpty()) {
            return;
        }
        MutableComponent names = Component.empty();
        for (int i = 0; i < ids.size(); i++) {
            if (i > 0) {
                names.append(", ");
            }
            names.append(BuiltInRegistries.ITEM.get(ids.get(i)).getDescription());
        }
        event.getToolTip().add(Component.translatable(key, names).withStyle(ChatFormatting.GOLD));
    }

    private SauceClientEvents() {}
}
