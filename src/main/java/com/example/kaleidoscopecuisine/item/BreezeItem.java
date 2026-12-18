package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.data.BreezeInfo;
import com.example.kaleidoscopecuisine.init.ModComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/**
 * Продукт разливного автомата «Бриз»: напиток (смузи, газировка, коктейль, слаш, милкшейк), фруктовый лёд или мороженое.
 * Вид и вкус берутся из BreezeInfo, еда и эффекты лежат в стандартном компоненте FOOD (пустая бутылка возвращается игре).
 */
public class BreezeItem extends Item {
    public BreezeItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        BreezeInfo info = stack.get(ModComponents.BREEZE_INFO.get());
        if (info == null) {
            return UseAnim.EAT;
        }
        return switch (info.kind()) {
            case POPSICLE, ICE_CREAM -> UseAnim.EAT;
            default -> UseAnim.DRINK;
        };
    }

    /** «Смузи (Яблоко)», «Мороженое (Дыня)», «Мороженое»; продукт без вкуса называется просто по виду. */
    @Override
    public Component getName(ItemStack stack) {
        BreezeInfo info = stack.get(ModComponents.BREEZE_INFO.get());
        if (info == null) {
            return super.getName(stack);
        }
        String key = "item.kaleidoscope_cuisine.breeze." + info.kind().getSerializedName();
        if (info.sources().isEmpty()) {
            return this.withScoops(Component.translatable(key), info);
        }
        MutableComponent names = Component.empty();
        for (int i = 0; i < info.sources().size(); i++) {
            if (i > 0) {
                names.append(", ");
            }
            ResourceLocation id = info.sources().get(i);
            names.append(BuiltInRegistries.ITEM.get(id).getDescription());
        }
        return this.withScoops(Component.translatable(key + ".named", names), info);
    }

    /** У мороженого из нескольких шариков к названию добавляется «×N». */
    private Component withScoops(MutableComponent name, BreezeInfo info) {
        return info.scoopCount() > 1 ? name.append(" ×" + info.scoopCount()) : name;
    }
}
