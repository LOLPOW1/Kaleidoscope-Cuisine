package com.example.kaleidoscopecuisine.block;

import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.PotBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * «Покрытый вок»: вок Kaleidoscope с крышкой от кастрюли на время томления. Появляется, когда игрок кладёт крышку на вок
 * с водой, и снимается обычным ПКМ пустой рукой. Это тот же вок (PotBlock: те же свойства, та же BlockEntity, вся логика
 * готовки), отличается только модель (covered_wok). Содержимое переносится при смене блока, как у покрытого котла. Предмета
 * у блока нет: при разрушении выпадают вок и крышка (loot_table). Тип BlockEntity получает блок через
 * BlockEntityTypeAddBlocksEvent (см. KaleidoscopeCuisine).
 */
public class CoveredWokBlock extends PotBlock {
    public static final MapCodec<CoveredWokBlock> CODEC = simpleCodec(properties -> new CoveredWokBlock());

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModBlocks.POT.get());
    }
}
