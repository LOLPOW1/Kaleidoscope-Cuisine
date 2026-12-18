package com.example.kaleidoscopecuisine.mixin;

import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.util.PotData;
import com.example.kaleidoscopecuisine.util.WokFilter;
import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IPot;
import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.PotBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Блок вока Kaleidoscope: разрешаем готовить БЕЗ масла.
 * В оригинале без масла блок не тикает и отвечает «нужно масло». Теперь без масла всё работает так же,
 * но блюдо горит быстрее и получается хуже (см. PotBlockEntityMixin). Масло по-прежнему кладётся как раньше.
 */
@Mixin(PotBlock.class)
public abstract class PotBlockMixin {

    /** Тикер нужен и без масла (иначе без масла нечему считать готовность). Холостые вызовы отсекаются в PotBlockEntityMixin. */
    @Inject(method = "getTicker", at = @At("HEAD"), cancellable = true)
    private <T extends BlockEntity> void kcuisine$alwaysTick(Level level, BlockState state, BlockEntityType<T> type,
                                                             CallbackInfoReturnable<BlockEntityTicker<T>> cir) {
        if (!CuisineConfig.WOK_ENABLED.get() || level.isClientSide || (Object) type != ModBlocks.POT_BE.get()) {
            return;
        }
        cir.setReturnValue((lvl, pos, st, be) -> ((PotBlockEntity) be).tick(lvl));
    }

    /**
     * Налив жидкости + копия логики PotBlock.useItemOn без проверки масла. Копия срабатывает только если масла нет и в руке не масло
     * (масло кладётся оригинальным кодом).
     */
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void kcuisine$cookWithoutOil(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                         InteractionHand hand, BlockHitResult hit,
                                         CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (!CuisineConfig.WOK_ENABLED.get() || hand != InteractionHand.MAIN_HAND) {
            return;
        }
        // крышка для томления: положить или снять; пока она лежит, с воком больше ничего не сделать
        if (level.getBlockEntity(pos) instanceof PotData lidData && lidData.kcuisine$useLid(level, player, stack)) {
            cir.setReturnValue(ItemInteractionResult.SUCCESS);
            return;
        }
        if (!stack.isEmpty() && level.getBlockEntity(pos) instanceof PotData fuel && fuel.kcuisine$tryFuel(level, player, stack)) {
            cir.setReturnValue(ItemInteractionResult.SUCCESS); // раскалить горячий вок
            return;
        }
        // подача блюда раньше всего остального: клик тарой всегда выдаёт блюдо (или молча оставляет его готовиться) и никогда
        // не доходит до проверок масла, жидкостей и «это не ингредиент»
        if (!stack.isEmpty() && level.getBlockEntity(pos) instanceof PotData plating
                && plating.kcuisine$tryPlate(level, player, stack)) {
            cir.setReturnValue(ItemInteractionResult.SUCCESS);
            return;
        }
        // 0) сгоревшее блюдо: Shift + пустая рука — убрать вручную (аварийная очистка, чтобы вок не залипал)
        if (stack.isEmpty() && player.isSecondaryUseActive() && level.getBlockEntity(pos) instanceof PotData burnt
                && burnt.kcuisine$clearBurnt(level, player)) {
            cir.setReturnValue(ItemInteractionResult.SUCCESS);
            return;
        }
        // 1) налив жидкости (вода, мёд, соки...) — раньше любой другой логики, с маслом и без
        if (!stack.isEmpty() && level.getBlockEntity(pos) instanceof PotData data
                && data.kcuisine$pourLiquid(level, player, stack)) {
            cir.setReturnValue(ItemInteractionResult.SUCCESS);
            return;
        }
        // 2) дальше — только готовка без масла (с маслом работает оригинальный код)
        if (state.getValue(PotBlock.HAS_OIL) || WokFilter.isOilSource(player.getItemInHand(hand))) {
            return;
        }
        if (!(level.getBlockEntity(pos) instanceof IPot pot)) {
            return;
        }
        ItemStack inHand = player.getItemInHand(hand);
        RandomSource random = level.random;

        if ((inHand.isEmpty() || inHand.is(TagMod.INGREDIENT_CONTAINER)) && pot.removeIngredient(level, player)) {
            cir.setReturnValue(ItemInteractionResult.SUCCESS);
            return;
        }
        if (pot.takeOutProduct(level, player, player.getMainHandItem())) {
            cir.setReturnValue(ItemInteractionResult.SUCCESS);
            return;
        }
        if (!pot.hasHeatSource(level)) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(Component.translatable("tip.kaleidoscope_cookery.pot.need_lit_stove"), true);
            }
            cir.setReturnValue(ItemInteractionResult.FAIL);
            return;
        }
        if (inHand.is(TagMod.KITCHEN_SHOVEL)) {
            if (random.nextDouble() < 0.25) {
                inHand.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            }
            pot.onShovelHit(level, player, inHand);
            level.playSound(player, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                    1.0F + (random.nextFloat() - random.nextFloat()) * 0.8F);
            cir.setReturnValue(ItemInteractionResult.SUCCESS);
            return;
        }
        if (pot.addIngredient(level, player, inHand)) {
            cir.setReturnValue(ItemInteractionResult.SUCCESS);
            return;
        }
        cir.setReturnValue(ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION);
    }
}
