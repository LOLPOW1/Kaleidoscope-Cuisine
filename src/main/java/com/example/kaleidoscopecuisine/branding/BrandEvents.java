package com.example.kaleidoscopecuisine.branding;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.network.BrandSyncPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** Игроку, вошедшему в мир, отправляются все бренды сервера: названия и эмблемы в подсказках предметов. */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID)
public final class BrandEvents {
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new BrandSyncPayload(true, List.copyOf(BrandSavedData.get(player.server).all())));
        }
    }

    private BrandEvents() {}
}
