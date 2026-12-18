package com.example.kaleidoscopecuisine.branding;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/**
 * Бренд игрока. На предметах хранится только владелец (компонент brand), поэтому переименование бренда
 * сразу меняет подсказку у всех уже проштампованных предметов. Эмблема — копия выбранного предмета (баннер с его цветом
 * и узором, еда, инструмент, дверь и т.п.).
 *
 * @param color номер цвета ChatFormatting (0..15)
 */
public record Brand(UUID owner, String name, boolean bold, boolean underlined, int color, ItemStack emblem) {
    public static final int COLORS = 16;
    public static final int DEFAULT_COLOR = ChatFormatting.GOLD.getId();

    public static final Codec<Brand> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(Brand::owner),
            Codec.STRING.fieldOf("name").forGetter(Brand::name),
            Codec.BOOL.optionalFieldOf("bold", false).forGetter(Brand::bold),
            Codec.BOOL.optionalFieldOf("underlined", false).forGetter(Brand::underlined),
            Codec.INT.optionalFieldOf("color", DEFAULT_COLOR).forGetter(Brand::color),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("emblem", ItemStack.EMPTY).forGetter(Brand::emblem)
    ).apply(i, Brand::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Brand> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Brand::owner,
            ByteBufCodecs.stringUtf8(64), Brand::name,
            ByteBufCodecs.BOOL, Brand::bold,
            ByteBufCodecs.BOOL, Brand::underlined,
            ByteBufCodecs.VAR_INT, Brand::color,
            ItemStack.OPTIONAL_STREAM_CODEC, Brand::emblem,
            Brand::new);

    /** Название с выбранным оформлением (цвет, жирный, подчёркнутый). */
    public Component displayName() {
        return styled(this.name, this.bold, this.underlined, this.color);
    }

    public static Component styled(String text, boolean bold, boolean underlined, int color) {
        Style style = Style.EMPTY.withBold(bold).withUnderlined(underlined);
        ChatFormatting formatting = ChatFormatting.getById(color);
        if (formatting != null && formatting.isColor()) {
            style = style.withColor(formatting);
        }
        return Component.literal(text).withStyle(style);
    }
}
