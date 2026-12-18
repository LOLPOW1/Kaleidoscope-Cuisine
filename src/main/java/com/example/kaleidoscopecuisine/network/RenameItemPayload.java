package com.example.kaleidoscopecuisine.network;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Optional;
import java.util.UUID;

/**
 * Клиент -> сервер: введённое название (пустое = пропустить) и выбранный бренд (владелец бренда, если игрок отметил
 * «Бренд» в окне названия). Сервер всё перепроверяет.
 */
public record RenameItemPayload(UUID token, String name, Optional<UUID> brand) implements CustomPacketPayload {
    public static final Type<RenameItemPayload> TYPE = new Type<>(KaleidoscopeCuisine.id("rename_item"));

    public static final StreamCodec<ByteBuf, RenameItemPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, RenameItemPayload::token,
            ByteBufCodecs.stringUtf8(128), RenameItemPayload::name,
            ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), RenameItemPayload::brand,
            RenameItemPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
