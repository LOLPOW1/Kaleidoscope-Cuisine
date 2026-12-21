package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.modifier.ChopModifiers;
import com.example.kaleidoscopecuisine.modifier.IngredientModifiers;
import com.example.kaleidoscopecuisine.network.ChopModifiersPayload;
import com.example.kaleidoscopecuisine.network.IngredientModifiersPayload;
import com.example.kaleidoscopecuisine.network.BrandSyncPayload;
import com.example.kaleidoscopecuisine.network.OpenNameScreenPayload;
import com.example.kaleidoscopecuisine.network.SeasoningAnimationPayload;
import com.example.kaleidoscopecuisine.network.BrandStatusPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public final class ClientPayloadHandler {
    public static void handleOpenNameScreen(OpenNameScreenPayload payload, IPayloadContext context) {
        Minecraft.getInstance().setScreen(new NameItemScreen(payload.token(), payload.hint(), payload.maxLength()));
    }

    public static void handleModifiers(IngredientModifiersPayload payload, IPayloadContext context) {
        IngredientModifiers.setClient(payload.entries());
        IngredientColors.clear();
    }

    /** Принудительные формы нарезки доски (chop_modifier.json) нужны и клиенту: доска считает нарезку на обеих сторонах. */
    public static void handleChopModifiers(ChopModifiersPayload payload, IPayloadContext context) {
        ChopModifiers.set(payload.entries());
    }

    /** Результат действия в окне комиссии: показывается внутри самого окна. */
    public static void handleBrandStatus(BrandStatusPayload payload, IPayloadContext context) {
        if (Minecraft.getInstance().screen instanceof BrandScreen screen) {
            screen.showServerStatus(payload.key(), payload.error(), payload.arg());
        }
    }

    public static void handleBrandSync(BrandSyncPayload payload, IPayloadContext context) {
        ClientBrands.apply(payload.full(), payload.brands());
    }

    /** Игрок рядом приправляет блюдо: запускаем анимацию наклона и встряхивания. */
    public static void handleSeasoningAnimation(SeasoningAnimationPayload payload, IPayloadContext context) {
        SeasoningAnimation.start(payload.entityId(), payload.mainHand(), payload.kind());
    }

    private ClientPayloadHandler() {}
}
