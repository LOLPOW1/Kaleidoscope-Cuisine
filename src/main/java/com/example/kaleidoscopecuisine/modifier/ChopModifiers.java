package com.example.kaleidoscopecuisine.modifier;

import com.example.kaleidoscopecuisine.data.CutForm;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Реестр chop_modifier.json: предметы и теги, для которых форма нарезки на доске задана принудительно. Сервер загружает JSON
 * (ChopModifierLoader), клиент получает копию по сети (ChopModifiersPayload): доска считает нарезку на обеих сторонах.
 * Запись выше в списке важнее (встроенный файл мода загружается первым, моды и датапаки могут его дополнять).
 */
public final class ChopModifiers {
    private static volatile List<ChopModifier> entries = List.of();

    public static void set(List<ChopModifier> list) {
        entries = List.copyOf(list);
    }

    public static List<ChopModifier> entries() {
        return entries;
    }

    /** Принудительная форма нарезки для предмета или null, если на доске он режется как обычно. */
    @Nullable
    public static CutForm forcedShape(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        for (ChopModifier modifier : entries) {
            for (String item : modifier.items()) {
                if (item.startsWith("#") ? inTag(stack, item.substring(1)) : id.toString().equals(item)) {
                    return modifier.shape();
                }
            }
            for (String tag : modifier.tags()) {
                if (inTag(stack, tag.startsWith("#") ? tag.substring(1) : tag)) {
                    return modifier.shape();
                }
            }
        }
        return null;
    }

    private static boolean inTag(ItemStack stack, String tagName) {
        ResourceLocation tagId = ResourceLocation.tryParse(tagName);
        return tagId != null && stack.is(TagKey.create(Registries.ITEM, tagId));
    }

    private ChopModifiers() {}
}
