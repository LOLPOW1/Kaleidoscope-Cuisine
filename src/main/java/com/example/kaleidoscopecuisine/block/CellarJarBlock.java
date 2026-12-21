package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import com.example.kaleidoscopecuisine.init.ModBlocks;
import com.example.kaleidoscopecuisine.item.CannedJarItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Банки консервов, поставленные в мир (до 4 в одном блоке, как свечи). Каждая банка со всеми данными (содержимое, цвет,
 * стерильность, выдержка, бренд) лежит в BlockEntity и возвращается при поломке; ПКМ пустой рукой забирает ближайшую банку,
 * ПКМ банкой добавляет ещё одну. В тёмных погребах банки выдерживаются быстрее.
 */
public class CellarJarBlock extends BaseEntityBlock {
    public static final MapCodec<CellarJarBlock> CODEC = simpleCodec(CellarJarBlock::new);
    /** Больше банок в одном блоке не помещается (как у свечей и морских огурцов). */
    public static final int MAX_JARS = 4;
    public static final IntegerProperty JARS = IntegerProperty.create("jars", 1, MAX_JARS);
    private static final VoxelShape SHAPE = Block.box(4.5D, 0.0D, 4.5D, 11.5D, 9.7D, 11.5D);
    /** Несколько банок занимают углы блока: общая форма на весь блок. */
    private static final VoxelShape CLUSTER_SHAPE = Block.box(1.0D, 0.0D, 1.0D, 15.0D, 9.7D, 15.0D);
    /** Центры слоёв банок по номеру (в долях блока: x, z): две по диагонали, третья и четвёртая в оставшихся углах. */
    private static final double[][] SLOT_CENTERS = {{0.25D, 0.25D}, {0.75D, 0.75D}, {0.75D, 0.25D}, {0.25D, 0.75D}};

    public CellarJarBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(JARS, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(JARS);
    }

    /**
     * Добавляет банку в уже стоящий блок (ПКМ банкой по банке или Shift + ПКМ): как свеча к свече. true, если банка добавлена
     * (или клик поглощён); false, если блок не банка или уже полон.
     */
    public static boolean tryStack(Level level, BlockPos pos, Player player, ItemStack stack) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(ModBlocks.CELLAR_JAR.get()) || state.getValue(JARS) >= MAX_JARS) {
            return false;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CellarJarBlockEntity jar && jar.addJar(stack.copyWithCount(1))) {
            level.setBlock(pos, state.setValue(JARS, jar.jarCount()), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return true;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof CannedJarItem && tryStack(level, pos, player, stack)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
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
        return state.getValue(JARS) > 1 ? CLUSTER_SHAPE : SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
                ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CellarJarBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, ModBlockEntities.CELLAR_JAR.get(), CellarJarBlockEntity::serverTick);
    }

    /**
     * ПКМ пустой рукой: забрать одну банку (ближайшую к точке клика) со всеми данными; когда банок не остаётся, блок
     * исчезает без дропа, иначе остальные банки остаются на месте.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CellarJarBlockEntity jar && jar.jarCount() > 0) {
            int index = jar.jarCount() == 1 ? 0 : nearestSlot(jar.jarCount(), hit.getLocation().x - pos.getX(), hit.getLocation().z - pos.getZ());
            ItemStack stack = jar.removeJar(index);
            if (jar.jarCount() == 0) {
                level.removeBlock(pos, false);
            } else {
                level.setBlock(pos, state.setValue(JARS, jar.jarCount()), Block.UPDATE_ALL);
            }
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Номер банки (из count стоящих), чей угол ближе всего к точке клика. */
    private static int nearestSlot(int count, double x, double z) {
        int best = 0;
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < Math.min(count, SLOT_CENTERS.length); i++) {
            double dx = x - SLOT_CENTERS[i][0];
            double dz = z - SLOT_CENTERS[i][1];
            double distance = dx * dx + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    /** Поломка возвращает банку с её данными (лут-таблица не нужна). */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity entity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (!(entity instanceof CellarJarBlockEntity jar)) {
            return List.of();
        }
        List<ItemStack> drops = new java.util.ArrayList<>();
        for (ItemStack stack : jar.getJars()) {
            drops.add(stack.copy()); // каждая банка выпадает со своими данными
        }
        return drops;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof CellarJarBlockEntity jar ? jar.getJar().copy() : ItemStack.EMPTY;
    }
}
