package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.branding.BrandMenu;
import com.example.kaleidoscopecuisine.init.ModProfessions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Стол комиссара: рабочее место профессии «Комиссар». Услуги брендирования доступны только если к столу привязан
 * комиссар (он занял это рабочее место); иначе то же окно предупреждает об этом внутри себя.
 */
public class CommissionerTableBlock extends Block {
    /** Радиус поиска привязанного комиссара вокруг стола, в блоках. */
    private static final double SEARCH_RADIUS = 32.0D;
    /** Сторона, куда смотрит передняя грань стола: при установке он повёрнут лицом к игроку. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public CommissionerTableBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            // окно открывается всегда: если комиссар не привязан, окно само сообщит об этом у себя внутри
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inventory, p) -> new BrandMenu(id, inventory, ContainerLevelAccess.create(level, pos),
                            hasBoundCommissioner(serverLevel, pos)),
                    Component.translatable("container.kaleidoscope_cuisine.brand")));
        }
        return InteractionResult.CONSUME;
    }

    /** Есть ли житель-комиссар, чьё рабочее место (JOB_SITE) — именно этот стол. */
    public static boolean hasBoundCommissioner(ServerLevel level, BlockPos pos) {
        GlobalPos site = GlobalPos.of(level.dimension(), pos);
        return !level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(SEARCH_RADIUS), villager ->
                villager.getVillagerData().getProfession() == ModProfessions.COMMISSIONER.get()
                        && villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).map(site::equals).orElse(false)).isEmpty();
    }
}
