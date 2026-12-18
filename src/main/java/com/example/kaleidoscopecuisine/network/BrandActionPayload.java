package com.example.kaleidoscopecuisine.network;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Клиент -> сервер: действие в окне комиссии брендов. Сервер всё перепроверяет (слот, оплата, название, комиссар). */
public record BrandActionPayload(Action action, String name, boolean bold, boolean underlined, int color)
        implements CustomPacketPayload {
    public enum Action { CREATE, RENAME, UPDATE_EMBLEM }

    public static final Type<BrandActionPayload> TYPE = new Type<>(KaleidoscopeCuisine.id("brand_action"));
    public static final StreamCodec<ByteBuf, BrandActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.idMapper(i -> Action.values()[i], Action::ordinal), BrandActionPayload::action,
            ByteBufCodecs.stringUtf8(64), BrandActionPayload::name,
            ByteBufCodecs.BOOL, BrandActionPayload::bold,
            ByteBufCodecs.BOOL, BrandActionPayload::underlined,
            ByteBufCodecs.VAR_INT, BrandActionPayload::color,
            BrandActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
