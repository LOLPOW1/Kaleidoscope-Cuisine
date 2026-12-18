package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.block.BasinContent;
import com.example.kaleidoscopecuisine.block.JuiceBasinBlock;
import com.example.kaleidoscopecuisine.block.JuiceBasinBlockEntity;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;

/**
 * Цвет жидкости в Тазе (tintindex 0 модели): вода окрашена биомом, как в котле, жир золотисто-кремовый, а сок: средним цветом
 * продуктов-слоёв, который берётся из того же конвейера (SpriteColors и ingredient_modifiers), что у бутылок сока.
 */
public final class BasinTint {
    private static final int FAT_COLOR = 0xFFE9D9A6;

    public static int liquidColor(BlockAndTintGetter level, BlockPos pos) {
        int water = BiomeColors.getAverageWaterColor(level, pos);
        if (level.getBlockState(pos).hasProperty(JuiceBasinBlock.CONTENT)
                && level.getBlockState(pos).getValue(JuiceBasinBlock.CONTENT) == BasinContent.FAT) {
            return FAT_COLOR; // вытопленный жир: золотисто-кремовый
        }
        if (!level.getBlockState(pos).hasProperty(JuiceBasinBlock.CONTENT)
                || level.getBlockState(pos).getValue(JuiceBasinBlock.CONTENT) != BasinContent.JUICE
                || !(level.getBlockEntity(pos) instanceof JuiceBasinBlockEntity basin) || basin.getTintSources().isEmpty()) {
            return water;
        }
        long r = 0;
        long g = 0;
        long b = 0;
        for (ResourceLocation id : basin.getTintSources()) {
            int color = IngredientColors.raw(BuiltInRegistries.ITEM.get(id));
            r += color >> 16 & 0xFF;
            g += color >> 8 & 0xFF;
            b += color & 0xFF;
        }
        int n = basin.getTintSources().size();
        return 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    private BasinTint() {}
}
