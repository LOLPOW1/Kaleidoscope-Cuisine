package com.example.kaleidoscopecuisine.event;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.modifier.ChopModifierLoader;
import com.example.kaleidoscopecuisine.modifier.ChopModifiers;
import com.example.kaleidoscopecuisine.modifier.IngredientModifierLoader;
import com.example.kaleidoscopecuisine.modifier.IngredientModifiers;
import com.example.kaleidoscopecuisine.network.ChopModifiersPayload;
import com.example.kaleidoscopecuisine.network.IngredientModifiersPayload;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Загрузка ingredient_modifiers и рассылка клиентам. */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID)
public final class ModifierEvents {
    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new IngredientModifierLoader());
        event.addListener(new ChopModifierLoader());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        IngredientModifiersPayload payload = new IngredientModifiersPayload(IngredientModifiers.serverEntries());
        ChopModifiersPayload chop = new ChopModifiersPayload(ChopModifiers.entries());
        event.getRelevantPlayers().forEach(player -> {
            PacketDistributor.sendToPlayer(player, payload);
            PacketDistributor.sendToPlayer(player, chop);
        });
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        IngredientModifiers.clearCaches();
    }

    private ModifierEvents() {}
}
