package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.advancement.ModAdvancements;
import com.example.kaleidoscopecuisine.event.BasinEvents;
import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Таз (модель juice_bowl): здесь давится сок и вытапливается жир, «Бриз» этим больше не занимается. Ингредиенты кладутся
 * по одному (до 3 слоёв) и давятся тремя способами: прыжки на таз (по 2 на слой: прыжок в тазе и приземление на край, см. BasinEvents и fallOn), булава (ПКМ или удар) и
 * поршень, выдвигающийся в таз (PistonBaseBlockMixin). Мясо в воде над огнём даёт жир, одна вода даёт соль. Сок и жир
 * разливаются стеклянными бутылками, а пустая деревянная миска сливает весь сок из таза. Сам таз поршнем не двигается: у блока есть BlockEntity и реакция BLOCK.
 */
public class JuiceBasinBlock extends BaseEntityBlock {
    public static final MapCodec<JuiceBasinBlock> CODEC = simpleCodec(JuiceBasinBlock::new);
    /** Слои жидкости (воды или сока) 0..3. */
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 0, 3);
    public static final EnumProperty<BasinContent> CONTENT = EnumProperty.create("content", BasinContent.class);
    /** Слои соли на дне 0..3. */
    public static final IntegerProperty SALT = IntegerProperty.create("salt", 0, 3);

    /** Дно и борта: внутрь можно встать (пол на высоте 2 пикселей), поэтому прыжки внутрь давят ингредиенты. */
    private static final VoxelShape SHAPE = Shapes.join(Block.box(0.0D, 0.0D, 0.0D, 16.0D, 6.0D, 16.0D),
            Block.box(1.0D, 2.0D, 1.0D, 15.0D, 6.0D, 15.0D), BooleanOp.ONLY_FIRST);

    public JuiceBasinBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(LAYERS, 0).setValue(CONTENT, BasinContent.NONE).setValue(SALT, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAYERS, CONTENT, SALT);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new JuiceBasinBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || (Object) type != ModBlockEntities.JUICE_BASIN.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<JuiceBasinBlockEntity>) (lvl, pos, st, be) -> be.serverTick(lvl);
    }

    // ------------------------------------------------------------ способ 1: ногами

    /** Приземление на край таза после прыжка или падения снаружи (прыжки из самого таза считает BasinEvents). */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        if (!level.isClientSide && entity instanceof LivingEntity && fallDistance >= 0.4F
                && BasinEvents.countLanding(entity) && level.getBlockEntity(pos) instanceof JuiceBasinBlockEntity basin) {
            basin.stomp(level, (LivingEntity) entity);
        }
        super.fallOn(level, state, pos, entity, fallDistance * 0.5F);
    }

    // ------------------------------------------------------------ способ 2: булава

    /** Удар булавой по тазу (левая кнопка) давит ингредиенты. */
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && player.getMainHandItem().is(Items.MACE)
                && level.getBlockEntity(pos) instanceof JuiceBasinBlockEntity basin) {
            smash(level, player, basin);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof JuiceBasinBlockEntity basin)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        boolean handled;
        if (stack.is(Items.MACE)) {
            smash(level, player, basin); // ПКМ булавой: быстрый «пасхальный» способ раздавить
            handled = true;
        } else if (stack.is(Items.GLASS_BOTTLE)) {
            handled = basin.fillBottle(player, stack);
        } else if (stack.is(Items.BOWL)) {
            handled = basin.drainJuice(); // пустая миска сливает весь сок в никуда (предмет не выдаётся)
        } else if (stack.is(Items.WATER_BUCKET) || stack.is(Items.POTION)) {
            handled = basin.addWater(player, stack);
        } else {
            handled = basin.addIngredient(player, stack);
        }
        return handled ? ItemInteractionResult.CONSUME : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Булава раздавливает сразу всё; если было что давить, игрок получает скрытое достижение. */
    private static void smash(Level level, Player player, JuiceBasinBlockEntity basin) {
        boolean hadIngredients = !basin.getIngredients().isEmpty();
        basin.crush(level);
        if (hadIngredients && player instanceof ServerPlayer serverPlayer) {
            ModAdvancements.award(serverPlayer, ModAdvancements.FRUIT_NINJA);
        }
    }

    /** Пустая рука: собрать соль; Shift: вернуть последний целый ингредиент. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof JuiceBasinBlockEntity basin) {
            basin.emptyHand(player);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof JuiceBasinBlockEntity basin) {
            basin.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
