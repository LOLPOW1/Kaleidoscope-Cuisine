package com.example.kaleidoscopecuisine.network;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Сервер -> клиент: итог действия в окне комиссии (ключ сообщения message.kaleidoscope_cuisine.brand.<key>).
 * Окно показывает его у себя внутри; arg подставляется в текст (например, нужное число изумрудов).
 */
public record BrandStatusPayload(String key, boolean error, int arg) implements CustomPacketPayload {
    public static final Type<BrandStatusPayload> TYPE = new Type<>(KaleidoscopeCuisine.id("brand_status"));
    public static final StreamCodec<ByteBuf, BrandStatusPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), BrandStatusPayload::key,
            ByteBufCodecs.BOOL, BrandStatusPayload::error,
            ByteBufCodecs.VAR_INT, BrandStatusPayload::arg,
            BrandStatusPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
