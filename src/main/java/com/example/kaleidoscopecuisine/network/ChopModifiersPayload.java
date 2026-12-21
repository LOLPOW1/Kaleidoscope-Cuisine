package com.example.kaleidoscopecuisine.network;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.modifier.ChopModifier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Сервер -> клиент: принудительные формы нарезки (chop_modifier.json). Рассылается при входе и после /reload. */
public record ChopModifiersPayload(List<ChopModifier> entries) implements CustomPacketPayload {
    public static final Type<ChopModifiersPayload> TYPE = new Type<>(KaleidoscopeCuisine.id("chop_modifiers"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChopModifiersPayload> STREAM_CODEC = StreamCodec.composite(
            ChopModifier.STREAM_CODEC.apply(ByteBufCodecs.list()), ChopModifiersPayload::entries,
            ChopModifiersPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
