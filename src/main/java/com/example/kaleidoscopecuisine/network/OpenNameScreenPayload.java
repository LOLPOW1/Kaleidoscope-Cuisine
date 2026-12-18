package com.example.kaleidoscopecuisine.network;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

/** Сервер -> клиент: открыть экран ввода названия. */
public record OpenNameScreenPayload(UUID token, String hint, int maxLength) implements CustomPacketPayload {
    public static final Type<OpenNameScreenPayload> TYPE = new Type<>(KaleidoscopeCuisine.id("open_name_screen"));

    public static final StreamCodec<ByteBuf, OpenNameScreenPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, OpenNameScreenPayload::token,
            ByteBufCodecs.stringUtf8(64), OpenNameScreenPayload::hint,
            ByteBufCodecs.VAR_INT, OpenNameScreenPayload::maxLength,
            OpenNameScreenPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
