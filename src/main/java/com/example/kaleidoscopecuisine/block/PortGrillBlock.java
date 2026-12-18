package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModSounds;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Порт-Гриль (прежде вафельница). Пустая рука открывает и закрывает его (со своими звуками), в открытый кладётся до двух
 * порций жидкого теста. Редстоун-сигнал закрывает заряженный гриль и запускает выпечку; готовые вафли остаются на решётке
 * открытого гриля до правого клика.
 * Модели open/closed из папки Update выбираются свойством open.
 */
public class PortGrillBlock extends BaseEntityBlock {
    public static final MapCodec<PortGrillBlock> CODEC = simpleCodec(PortGrillBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /**
     * Формы точно по 3D-модели (единицы 1/16 блока, модель смотрит на север): закрытый гриль занимает x 3..13, y 0..2,
     * z 1.85..11 (вместе с ручкой на переднем краю), открытый x 3..13, y 0..8.2, z 3..9.2 (с поднятой крышкой). Для остальных
     * сторон коробка поворачивается вокруг центра блока так же, как модель в blockstate (north 0, east 90, south 180, west 270).
     */
    private static final Map<Direction, VoxelShape> CLOSED_SHAPES = shapes(3.0D, 0.0D, 1.85D, 13.0D, 2.0D, 11.0D);
    private static final Map<Direction, VoxelShape> OPEN_SHAPES = shapes(3.0D, 0.0D, 3.0D, 13.0D, 8.2D, 9.2D);

    private static Map<Direction, VoxelShape> shapes(double x1, double y1, double z1, double x2, double y2, double z2) {
        Map<Direction, VoxelShape> map = new EnumMap<>(Direction.class);
        double ax = x1, az = z1, bx = x2, bz = z2;
        for (Direction direction : new Direction[] {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            map.put(direction, Block.box(ax, y1, az, bx, y2, bz));
            // поворот на 90 градусов по часовой стрелке (вид сверху): (x, z) -> (16 - z, x)
            double nx1 = 16.0D - bz;
            double nx2 = 16.0D - az;
            double nz1 = ax;
            double nz2 = bx;
            ax = nx1;
            bx = nx2;
            az = nz1;
            bz = nz2;
        }
        return map;
    }

    public PortGrillBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH).setValue(OPEN, false).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, POWERED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(OPEN) ? OPEN_SHAPES : CLOSED_SHAPES).get(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.getShape(state, level, pos, context);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PortGrillBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || (Object) type != ModBlockEntities.PORT_GRILL.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<PortGrillBlockEntity>) (lvl, pos, st, be) -> be.serverTick(lvl);
    }

    /** Редстоун: передний фронт сигнала запускает вафельницу (см. PortGrillBlockEntity#onPulse). */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moved) {
        if (level.isClientSide) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
            if (powered && level.getBlockEntity(pos) instanceof PortGrillBlockEntity grill) {
                grill.onPulse();
            }
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.LIQUID_BATTER.get()) || !(level.getBlockEntity(pos) instanceof PortGrillBlockEntity grill)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            grill.tryInsert(player, stack);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Пустая рука: на открытом гриле с вафлями забирает их; Shift возвращает невыпеченное тесто; иначе открывает или
     * закрывает гриль (закрытый гриль с тестом печёт по редстоун-сигналу).
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof PortGrillBlockEntity grill) || grill.isBaking()) {
            return InteractionResult.CONSUME;
        }
        if (state.getValue(OPEN)) {
            if (grill.takeWaffles(player)) {
                return InteractionResult.CONSUME;
            }
            if (player.isShiftKeyDown()) {
                grill.giveBack(player);
                return InteractionResult.CONSUME;
            }
        }
        grill.toggle();
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PortGrillBlockEntity grill) {
            grill.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
