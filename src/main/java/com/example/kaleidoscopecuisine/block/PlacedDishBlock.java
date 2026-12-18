package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.cook.FoodEffects;
import com.example.kaleidoscopecuisine.cook.StuffyFuns;
import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.init.ModBlocks;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModSounds;
import com.example.kaleidoscopecuisine.item.SpiceHelper;
import com.example.kaleidoscopecuisine.item.SpicemillItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Готовое блюдо нашего мода, поставленное в мир 3D-блоком (как еда Kaleidoscope Cookery). Один блок на все блюда:
 * свойство dish выбирает 3D-модель Kaleidoscope (blockstates/placed_dish.json), bites — стадию съеденности.
 * Блюда из двух блоков (рыба, рёбра) повторяют схему оригинала: правая половина стоит там, куда кликнули, левая — справа
 * от игрока (по часовой стрелке от FACING); данные блюда хранит BlockEntity правой половины.
 * Укус даёт долю питательности блюда (1/число укусов), все его эффекты и вкус соуса; целое блюдо можно забрать обратно
 * (ломать блок), надкусанное возвращает только посуду.
 */
public class PlacedDishBlock extends BaseEntityBlock {
    public static final MapCodec<PlacedDishBlock> CODEC = simpleCodec(PlacedDishBlock::new);
    public static final EnumProperty<PlacedDishType> DISH = EnumProperty.create("dish", PlacedDishType.class);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty BITES = IntegerProperty.create("bites", 0, PlacedDishType.MAX_BITES);
    public static final IntegerProperty POSITION = IntegerProperty.create("position", 0, 1);
    public static final int LEFT = 0;
    public static final int RIGHT = 1;

    public PlacedDishBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(DISH, PlacedDishType.GOLDEN_SALAD)
                .setValue(FACING, Direction.SOUTH)
                .setValue(BITES, 0)
                .setValue(POSITION, RIGHT));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DISH, FACING, BITES, POSITION);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(DISH).shape();
    }

    // ------------------------------------------------------------ размещение

    /**
     * Ставит блюдо из стека как блок. true = блюдо поставлено (стек уменьшает вызывающий).
     * Правая половина (или единственный блок) встаёт в место клика, левая половина двухблочного блюда — справа от игрока.
     */
    public static boolean place(BlockPlaceContext context, PlacedDishType type, ItemStack dish) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!context.canPlace()) {
            return false;
        }
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockState right = ModBlocks.PLACED_DISH.get().defaultBlockState()
                .setValue(DISH, type).setValue(FACING, facing).setValue(BITES, 0).setValue(POSITION, RIGHT);
        if (!right.canSurvive(level, pos)) {
            return false;
        }
        BlockPos leftPos = pos.relative(facing.getClockWise());
        BlockState left = right.setValue(POSITION, LEFT);
        if (type.twoBlock() && !(level.getBlockState(leftPos).canBeReplaced(context)
                && !level.isOutsideBuildHeight(leftPos) && left.canSurvive(level, leftPos))) {
            return false;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, right, Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof PlacedDishBlockEntity entity) {
                entity.setDish(dish.copyWithCount(1));
            }
            if (type.twoBlock()) {
                level.setBlock(leftPos, left, Block.UPDATE_ALL);
            }
        }
        Player player = context.getPlayer();
        level.playSound(player, pos, right.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.8F, 1.0F);
        level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, right));
        return true;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    /** Блюдо без опоры исчезает; половина двухблочного блюда исчезает вместе со второй (с дропом, как у оригинала). */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (state.getValue(DISH).twoBlock()) {
            int position = state.getValue(POSITION);
            Direction facing = state.getValue(FACING);
            if ((position == LEFT && direction == facing.getCounterClockWise())
                    || (position == RIGHT && direction == facing.getClockWise())) {
                if (!neighborState.is(this) || neighborState.getValue(DISH) != state.getValue(DISH)
                        || neighborState.getValue(FACING) != facing || neighborState.getValue(POSITION) == position) {
                    return Blocks.AIR.defaultBlockState();
                }
                int neighborBites = neighborState.getValue(BITES);
                if (neighborBites != state.getValue(BITES)) {
                    return state.setValue(BITES, neighborBites);
                }
            }
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // в творческом режиме левая половина забирает правую без дропа (в оригинале то же)
        if (!level.isClientSide && player.isCreative() && state.getValue(DISH).twoBlock() && state.getValue(POSITION) == LEFT) {
            BlockPos right = partnerPos(state, pos);
            BlockState rightState = level.getBlockState(right);
            if (rightState.is(this)) {
                level.setBlock(right, Blocks.AIR.defaultBlockState(), Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    // ------------------------------------------------------------ BlockEntity и дроп

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(POSITION) == LEFT ? null : new PlacedDishBlockEntity(pos, state);
    }

    /** Блюдо лежит в BlockEntity правой половины (или единственного блока). */
    @Nullable
    private PlacedDishBlockEntity dishEntity(Level level, BlockPos pos, BlockState state) {
        BlockPos primary = state.getValue(POSITION) == LEFT ? partnerPos(state, pos) : pos;
        return level.getBlockEntity(primary) instanceof PlacedDishBlockEntity entity ? entity : null;
    }

    /** Позиция второй половины двухблочного блюда (для левой — правая, для правой — левая). */
    private static BlockPos partnerPos(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return state.getValue(POSITION) == LEFT ? pos.relative(facing.getCounterClockWise()) : pos.relative(facing.getClockWise());
    }

    /** Целое блюдо возвращается предметом со всеми данными, надкусанное и пустая посуда — только посудой. Левая половина не даёт ничего. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (state.getValue(POSITION) == LEFT || !(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PlacedDishBlockEntity entity)
                || entity.getDish().isEmpty()) {
            return List.of();
        }
        ItemStack dish = entity.getDish();
        return List.of(state.getValue(BITES) == 0 ? dish.copy() : container(dish));
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        BlockPos primary = state.getValue(POSITION) == LEFT ? partnerPos(state, pos) : pos;
        return level.getBlockEntity(primary) instanceof PlacedDishBlockEntity entity ? entity.getDish().copy() : ItemStack.EMPTY;
    }

    /** Посуда блюда (миска по умолчанию) — то, во что оно превращается после еды. */
    private static ItemStack container(ItemStack dish) {
        FoodProperties food = dish.get(DataComponents.FOOD);
        return food != null ? food.usingConvertsTo().map(ItemStack::copy).orElseGet(() -> new ItemStack(Items.BOWL))
                : new ItemStack(Items.BOWL);
    }

    // ------------------------------------------------------------ специи

    /** ПКМ Спецмолом по поставленному блюду: приправляет его верхней специей (не больше двух разных на блюдо). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof SpicemillItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        PlacedDishBlockEntity entity = this.dishEntity(level, pos, state);
        ItemStack dish = entity == null ? ItemStack.EMPTY : entity.getDish();
        if (dish.isEmpty() || state.getValue(BITES) >= state.getValue(DISH).maxBites()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        ItemStack topSpice = SpiceHelper.topSpice(stack);
        String problem = topSpice.isEmpty() ? "message.kaleidoscope_cuisine.spicemill.empty" : SpiceHelper.problem(dish, topSpice);
        if (problem != null) {
            player.displayClientMessage(Component.translatable(problem), true);
            return ItemInteractionResult.CONSUME;
        }
        SpiceHelper.sprinkle(stack, dish);
        entity.setDish(dish);
        level.playSound(null, pos, ModSounds.SPICEMILL_GRIND.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        return ItemInteractionResult.CONSUME;
    }

    // ------------------------------------------------------------ еда

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        PlacedDishType type = state.getValue(DISH);
        int bites = state.getValue(BITES);
        PlacedDishBlockEntity entity = this.dishEntity(level, pos, state);
        ItemStack dish = entity == null ? ItemStack.EMPTY : entity.getDish();
        if (bites >= type.maxBites()) {
            if (!level.isClientSide) {
                this.finish(level, pos, state, player, dish);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        FoodProperties food = dish.get(DataComponents.FOOD);
        if (food != null && !player.canEat(food.canAlwaysEat())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            this.bite(level, pos, state, player, dish, type, bites);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Один укус: доля питательности и насыщения, все эффекты еды и вкуса соуса; блок переходит на следующую стадию. */
    private void bite(Level level, BlockPos pos, BlockState state, Player player, ItemStack dish, PlacedDishType type, int bites) {
        int total = type.maxBites();
        FoodProperties food = dish.get(DataComponents.FOOD);
        if (food != null) {
            player.getFoodData().eat(share(food.nutrition(), bites, total), food.saturation() / total);
            for (FoodProperties.PossibleEffect possible : food.effects()) {
                // укус куска поставленного блюда даёт вдвое более короткие невредные эффекты, чем целое блюдо из рук
                MobEffectInstance effect = possible.effect();
                player.addEffect(FoodEffects.isHarmful(effect) || effect.isInfiniteDuration() ? effect
                        : FoodEffects.scale(effect, FoodEffects.BITE_DURATION_FACTOR));
            }
        }
        LiquidFlavor flavor = dish.get(ModComponents.LIQUID_FLAVOR.get());
        if (flavor != null) {
            FoodEffects.applyFlavorEffects(player, dish, flavor.effects(), FoodEffects.BITE_DURATION_FACTOR, flavor.maxTicksOverride()); // укус: вдвое короче
            if (flavor.nutrition() > 0 || flavor.saturation() > 0.0F) {
                player.getFoodData().eat(share(Math.max(0, flavor.nutrition()), bites, total),
                        Math.max(0.0F, flavor.saturation()) / total);
            }
            if (flavor.extraSaturation() > 0.0F) {
                var food2 = player.getFoodData();
                food2.setSaturation(Math.min(food2.getSaturationLevel() + flavor.extraSaturation() / total, food2.getFoodLevel()));
            }
        }
        level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
        level.gameEvent(player, GameEvent.EAT, pos);
        BlockState next = state.setValue(BITES, bites + 1);
        level.setBlock(pos, next, Block.UPDATE_ALL);
        if (type.twoBlock()) {
            BlockPos partner = partnerPos(state, pos);
            BlockState partnerState = level.getBlockState(partner);
            if (partnerState.is(this)) {
                level.setBlock(partner, partnerState.setValue(BITES, bites + 1), Block.UPDATE_ALL);
            }
        }
        if (!level.isClientSide) {
            StuffyFuns.trigger(player, dish); // каждый укус (после смены стадии блюда, чтобы взрыв не воскресил блок): скрытые эффекты Stuffy'n'Funs
        }
    }

    /** Целая часть питательности, приходящаяся на укус номер bites (сумма по всем укусам равна питательности блюда). */
    private static int share(int nutrition, int bites, int total) {
        return Math.round((bites + 1) * (float) nutrition / total) - Math.round(bites * (float) nutrition / total);
    }

    /** Блюдо съедено: пустая посуда возвращается игроку, блок (обе половины) убирается. */
    private void finish(Level level, BlockPos pos, BlockState state, Player player, ItemStack dish) {
        ItemStack container = container(dish);
        if (state.getValue(DISH).twoBlock()) {
            level.removeBlock(partnerPos(state, pos), false);
        }
        level.removeBlock(pos, false);
        if (!player.getInventory().add(container)) {
            player.drop(container, false);
        }
    }
}
