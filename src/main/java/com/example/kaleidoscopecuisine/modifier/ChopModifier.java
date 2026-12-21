package com.example.kaleidoscopecuisine.modifier;

import com.example.kaleidoscopecuisine.data.CutForm;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/**
 * Одна запись chop_modifier.json: предметы и теги предметов, которые на разделочной доске всегда режутся одной заданной формой
 * (кость: minced). В items допустимы и записи «#тег».
 * <pre>
 * { "entries": [ { "items": ["minecraft:bone"], "shape": "minced" }, { "tags": ["c:bones"], "shape": "minced" } ] }
 * </pre>
 */
public record ChopModifier(List<String> items, List<String> tags, CutForm shape) {
    public static final Codec<ChopModifier> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().optionalFieldOf("items", List.of()).forGetter(ChopModifier::items),
            Codec.STRING.listOf().optionalFieldOf("tags", List.of()).forGetter(ChopModifier::tags),
            CutForm.CODEC.fieldOf("shape").forGetter(ChopModifier::shape)
    ).apply(i, ChopModifier::new));

    /** Файл: объект с массивом entries. */
    public static final Codec<List<ChopModifier>> FILE_CODEC = RecordCodecBuilder.<List<ChopModifier>>create(i -> i.group(
            CODEC.listOf().fieldOf("entries").forGetter(list -> list)
    ).apply(i, list -> list));

    private static final StreamCodec<ByteBuf, List<String>> STRINGS = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list());

    public static final StreamCodec<RegistryFriendlyByteBuf, ChopModifier> STREAM_CODEC = StreamCodec.composite(
            STRINGS, ChopModifier::items,
            STRINGS, ChopModifier::tags,
            CutForm.STREAM_CODEC, ChopModifier::shape,
            ChopModifier::new);
}
