package com.example.kaleidoscopecuisine.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/**
 * Цвет рубленой зелени по листу-источнику, общий для предмета в инвентаре и крапинок на блюде в сосуде.
 * <ol>
 * <li>Блок листа из BlockColors (блок берётся из реестра блоков по id источника): окраска листвы зависит от биома, поэтому
 * цвет берётся в точке игрока (у дуба и джунглей яркий зелёный, у ели сине-зелёный, у берёзы светлый, у мангров болотный);
 * без мира (меню, JEI) работает цвет листвы по умолчанию.</li>
 * <li>Если у блока нет окраски (вишня, азалия, осенняя листва модов): цвет предмета из ItemColors, а потом доминирующий
 * цвет текстуры (общий конвейер IngredientColors), поэтому вишня розовая, осенняя листва оранжевая.</li>
 * </ol>
 */
public final class HerbColors {
    private static final int FALLBACK = 0x4C9A2A;

    /** RGB без альфы. source == null (зелень из творческого режима) даёт спокойный зелёный. */
    public static int of(@Nullable ResourceLocation source) {
        if (source == null) {
            return FALLBACK;
        }
        Minecraft mc = Minecraft.getInstance();
        Block block = BuiltInRegistries.BLOCK.get(source);
        if (block != Blocks.AIR) {
            ClientLevel level = mc.level;
            BlockPos pos = mc.player != null ? mc.player.blockPosition() : BlockPos.ZERO;
            int color = mc.getBlockColors().getColor(block.defaultBlockState(), level, pos, 0);
            if (color != -1) {
                return color & 0xFFFFFF;
            }
        }
        Item leaf = BuiltInRegistries.ITEM.get(source);
        if (leaf == Items.AIR) {
            return FALLBACK;
        }
        int tinted = mc.getItemColors().getColor(new ItemStack(leaf), 0);
        if (tinted != -1 && (tinted & 0xFFFFFF) != 0xFFFFFF) {
            return tinted & 0xFFFFFF;
        }
        return IngredientColors.raw(leaf) & 0xFFFFFF;
    }

    private HerbColors() {}
}
