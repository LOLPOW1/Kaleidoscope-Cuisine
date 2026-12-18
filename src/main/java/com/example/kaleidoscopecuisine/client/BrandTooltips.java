package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.branding.Brand;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.mojang.datafixers.util.Either;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

import java.util.UUID;

/** Бренд в подсказке проштампованного предмета: иконка эмблемы и название бренда, без префиксов. */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID, value = Dist.CLIENT)
public final class BrandTooltips {
    @SubscribeEvent
    public static void onGather(RenderTooltipEvent.GatherComponents event) {
        UUID owner = event.getItemStack().get(ModComponents.BRAND.get());
        Brand brand = owner == null ? null : ClientBrands.get(owner);
        if (brand == null) {
            return;
        }
        if (brand.emblem().isEmpty()) {
            event.getTooltipElements().add(Either.left(brand.displayName()));
        } else {
            event.getTooltipElements().add(Either.right(new BrandTooltipData(brand.emblem(), brand.displayName())));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientBrands.clear();
    }

    private BrandTooltips() {}
}
