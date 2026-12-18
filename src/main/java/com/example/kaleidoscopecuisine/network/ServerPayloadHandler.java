package com.example.kaleidoscopecuisine.network;

import com.example.kaleidoscopecuisine.naming.Naming;
import com.example.kaleidoscopecuisine.branding.BrandMenu;
import com.example.kaleidoscopecuisine.branding.BrandService;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ServerPayloadHandler {
    public static void handleRename(RenameItemPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Naming.apply(player, payload.token(), payload.name(), payload.brand());
        }
    }

    /** Действие в окне комиссии: только если игрок действительно держит это меню открытым рядом со столом. */
    public static void handleBrandAction(BrandActionPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof BrandMenu menu
                && menu.stillValid(player)) {
            BrandService.apply(player, menu, payload);
        }
    }

    private ServerPayloadHandler() {}
}
