package com.example.kaleidoscopecuisine.network;

import com.example.kaleidoscopecuisine.client.ClientPayloadHandler;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(OpenNameScreenPayload.TYPE, OpenNameScreenPayload.STREAM_CODEC,
                ClientPayloadHandler::handleOpenNameScreen);
        registrar.playToClient(IngredientModifiersPayload.TYPE, IngredientModifiersPayload.STREAM_CODEC,
                ClientPayloadHandler::handleModifiers);
        registrar.playToClient(ChopModifiersPayload.TYPE, ChopModifiersPayload.STREAM_CODEC,
                ClientPayloadHandler::handleChopModifiers);
        registrar.playToServer(RenameItemPayload.TYPE, RenameItemPayload.STREAM_CODEC,
                ServerPayloadHandler::handleRename);
        registrar.playToClient(BrandStatusPayload.TYPE, BrandStatusPayload.STREAM_CODEC,
                ClientPayloadHandler::handleBrandStatus);
        registrar.playToClient(BrandSyncPayload.TYPE, BrandSyncPayload.STREAM_CODEC,
                ClientPayloadHandler::handleBrandSync);
        registrar.playToClient(SeasoningAnimationPayload.TYPE, SeasoningAnimationPayload.STREAM_CODEC,
                ClientPayloadHandler::handleSeasoningAnimation);
        registrar.playToServer(BrandActionPayload.TYPE, BrandActionPayload.STREAM_CODEC,
                ServerPayloadHandler::handleBrandAction);
    }

    private ModNetwork() {}
}
