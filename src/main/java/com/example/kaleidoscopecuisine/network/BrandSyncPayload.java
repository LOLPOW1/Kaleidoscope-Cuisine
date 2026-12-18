package com.example.kaleidoscopecuisine.network;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.branding.Brand;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Сервер -> клиент: бренды сервера. full = заменить всё (вход в мир), иначе обновить перечисленные. */
public record BrandSyncPayload(boolean full, List<Brand> brands) implements CustomPacketPayload {
    public static final Type<BrandSyncPayload> TYPE = new Type<>(KaleidoscopeCuisine.id("brand_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BrandSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BrandSyncPayload::full,
            Brand.STREAM_CODEC.apply(ByteBufCodecs.list()), BrandSyncPayload::brands,
            BrandSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
