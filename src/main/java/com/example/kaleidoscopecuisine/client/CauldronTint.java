package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.block.FieldCauldronBlockEntity;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.juice.JuiceHelper;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;

/**
 * Цвет воды в ванильном котле (tintindex 0 модели water_cauldron). Пока готовка идёт, вода принимает цвет ингредиентов
 * на их текущей готовности (сырое -> готовое -> чёрное), после готовки: цвет блюда. Пустой котёл и чистая вода остаются
 * обычного цвета биома.
 */
public final class CauldronTint {
    /** Насколько вода окрашивается ингредиентами (остальное: обычная вода). */
    private static final float STRENGTH = 0.65F;

    public static int waterColor(BlockAndTintGetter level, BlockPos pos) {
        int base = BiomeColors.getAverageWaterColor(level, pos);
        if (!(level.getBlockEntity(pos) instanceof FieldCauldronBlockEntity cauldron)) {
            return base;
        }
        int content = contentColor(cauldron);
        return content < 0 ? base : 0xFF000000 | mix(base, content, STRENGTH);
    }

    /** Средний цвет содержимого котла, -1 если окрашивать нечем. */
    private static int contentColor(FieldCauldronBlockEntity cauldron) {
        long r = 0;
        long g = 0;
        long b = 0;
        int n = 0;
        if (cauldron.isFinished()) {
            DishInfo info = cauldron.getResult().get(ModComponents.DISH_INFO.get());
            if (info == null) {
                return -1;
            }
            for (ResourceLocation id : info.ingredients()) {
                int color = IngredientColors.forDoneness(BuiltInRegistries.ITEM.get(id), 100);
                r += color >> 16 & 0xFF;
                g += color >> 8 & 0xFF;
                b += color & 0xFF;
                n++;
            }
        } else {
            int slot = 0;
            for (ItemStack stack : cauldron.getInputs()) {
                if (!stack.isEmpty()) {
                    Item source = BuiltInRegistries.ITEM.get(JuiceHelper.sourceId(stack));
                    int color = IngredientColors.forDoneness(source, cauldron.slotPercent(slot));
                    r += color >> 16 & 0xFF;
                    g += color >> 8 & 0xFF;
                    b += color & 0xFF;
                    n++;
                }
                slot++;
            }
        }
        return n == 0 ? -1 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    private static int mix(int a, int b, float weight) {
        int r = Math.round(Mth.lerp(weight, a >> 16 & 0xFF, b >> 16 & 0xFF));
        int g = Math.round(Mth.lerp(weight, a >> 8 & 0xFF, b >> 8 & 0xFF));
        int bl = Math.round(Mth.lerp(weight, a & 0xFF, b & 0xFF));
        return r << 16 | g << 8 | bl;
    }

    private CauldronTint() {}
}
