package com.example.kaleidoscopecuisine.naming;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID)
public final class NamingEvents {
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Naming.stripTokens(player);
        }
    }

    private NamingEvents() {}
}
