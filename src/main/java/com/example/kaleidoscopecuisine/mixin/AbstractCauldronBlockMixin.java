package com.example.kaleidoscopecuisine.mixin;

import com.example.kaleidoscopecuisine.block.FieldCauldronBlockEntity;
import com.example.kaleidoscopecuisine.init.ModBlockEntities;
import com.example.kaleidoscopecuisine.util.CauldronCarryOver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Делает ванильный котёл блоком с BlockEntity: пустой и с водой котёл готовит на 6 порций (FieldCauldronBlockEntity).
 * Лава и снег в котле остаются обычными. Ванильные взаимодействия (вода, ведро, краска, щиты) не затрагиваются: наш код
 * получает предмет только когда ваниль на него не реагирует (кроме лопатки, миски и крышки, которые ваниле не нужны).
 */
@Mixin(AbstractCauldronBlock.class)
public abstract class AbstractCauldronBlockMixin implements EntityBlock {
    @Shadow
    protected CauldronInteraction.InteractionMap interactions;

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.is(Blocks.CAULDRON) || state.is(Blocks.WATER_CAULDRON) ? new FieldCauldronBlockEntity(pos, state) : null;
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || (Object) type != ModBlockEntities.FIELD_CAULDRON.get()) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<FieldCauldronBlockEntity>) (lvl, pos, st, be) -> be.serverTick(lvl);
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void kcuisine$fieldCooking(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                       InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (hand != InteractionHand.MAIN_HAND || !(level.getBlockEntity(pos) instanceof FieldCauldronBlockEntity cauldron)) {
            return;
        }
        boolean vanillaHandles = !stack.isEmpty() && this.interactions.map().containsKey(stack.getItem());
        ItemInteractionResult result = cauldron.interact(level, player, stack, vanillaHandles);
        if (result != null) {
            CauldronCarryOver.discard();
            cir.setReturnValue(result);
            return;
        }
        CauldronCarryOver.begin(level, pos); // дальше действие ванильное: оно может заменить блок и пересоздать BlockEntity
    }

    /** Ванильное действие закончено: содержимое котла возвращается, если блок и его BlockEntity были заменены. */
    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void kcuisine$keepContents(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                       InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<ItemInteractionResult> cir) {
        CauldronCarryOver.end(level, pos);
    }
}
