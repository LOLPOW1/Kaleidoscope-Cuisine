package com.example.kaleidoscopecuisine.network;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Сервер -> клиенты рядом: игрок приправляет блюдо в сосуде (Shift + ПКМ соусом, Спецмолом или зеленью). Клиент проигрывает
 * короткую анимацию наклона и встряхивания: от первого лица и в третьем. entityId — игрок, mainHand — в какой руке предмет,
 * kind — 0 бутылка соуса, 1 Спецмол, 2 рубленая зелень (щепотка).
 */
public record SeasoningAnimationPayload(int entityId, boolean mainHand, int kind) implements CustomPacketPayload {
    public static final int SAUCE = 0;
    public static final int SPICE = 1;
    public static final int HERBS = 2;
    /** Длительность анимации в тиках (1 секунда). */
    public static final int DURATION_TICKS = 20;

    public static final Type<SeasoningAnimationPayload> TYPE = new Type<>(KaleidoscopeCuisine.id("seasoning_animation"));
    public static final StreamCodec<ByteBuf, SeasoningAnimationPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SeasoningAnimationPayload::entityId,
            ByteBufCodecs.BOOL, SeasoningAnimationPayload::mainHand,
            ByteBufCodecs.VAR_INT, SeasoningAnimationPayload::kind,
            SeasoningAnimationPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
