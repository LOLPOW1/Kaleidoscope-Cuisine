package com.example.kaleidoscopecuisine.network;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.modifier.IngredientModifier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Сервер -> клиент: описания ингредиентов (нужны клиенту для цветов). Рассылается при входе и после /reload. */
public record IngredientModifiersPayload(List<IngredientModifier> entries) implements CustomPacketPayload {
    public static final Type<IngredientModifiersPayload> TYPE = new Type<>(KaleidoscopeCuisine.id("ingredient_modifiers"));

    public static final StreamCodec<RegistryFriendlyByteBuf, IngredientModifiersPayload> STREAM_CODEC = StreamCodec.composite(
            IngredientModifier.STREAM_CODEC.apply(ByteBufCodecs.list()), IngredientModifiersPayload::entries,
            IngredientModifiersPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
