package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.init.ModSounds;
import com.example.kaleidoscopecuisine.item.SpiceHelper;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Поставленный Спецмол (3D-модель из Update). Содержимое хранит BlockEntity и переносит его из предмета и обратно.
 * ПКМ специей докладывает её (Shift = всю стопку), ПКМ пустой рукой показывает, сколько специй внутри, Shift + пустая
 * рука достаёт верхнюю стопку.
 */
public class SpicemillBlock extends BaseEntityBlock {
    public static final MapCodec<SpicemillBlock> CODEC = simpleCodec(SpicemillBlock::new);
    private static final VoxelShape SHAPE = Block.box(6.0D, 0.0D, 6.0D, 10.0D, 10.0D, 10.0D);

    public SpicemillBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpicemillBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!SpiceHelper.isSpice(stack) || !(level.getBlockEntity(pos) instanceof SpicemillBlockEntity mill)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            ItemStack offered = player.isShiftKeyDown() ? stack.copy() : stack.copyWithCount(1);
            int inserted = mill.insert(offered);
            if (inserted > 0) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(inserted);
                }
                level.playSound(null, pos, ModSounds.SPICEMILL_SHAKE.get(), net.minecraft.sounds.SoundSource.BLOCKS, 0.6F, 1.2F);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof SpicemillBlockEntity mill) {
            if (player.isShiftKeyDown()) {
                ItemStack removed = mill.removeTop();
                if (!removed.isEmpty() && !player.getInventory().add(removed)) {
                    player.drop(removed, false);
                }
                if (!removed.isEmpty()) {
                    level.playSound(null, pos, ModSounds.SPICEMILL_SHAKE.get(), net.minecraft.sounds.SoundSource.BLOCKS, 0.6F, 1.0F);
                }
            } else {
                player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.spicemill.status",
                        mill.count(), com.example.kaleidoscopecuisine.item.SpicemillItem.CAPACITY), true);
            }
        }
        return InteractionResult.CONSUME;
    }
}
