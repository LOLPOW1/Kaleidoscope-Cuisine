package com.example.kaleidoscopecuisine.mixin;

import com.example.kaleidoscopecuisine.block.JuiceBasinBlockEntity;
import com.example.kaleidoscopecuisine.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SignalGetter;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Поршень (обычный или липкий), нацеленный прямо в Таз, не двигает его, а давит ингредиенты внутри за одно срабатывание.
 * Таз с BlockEntity поршнем не двигается, а раз структура не собирается, поршень вообще не доходит до выдвижения и события
 * PistonEvent не получает: поэтому проверка стоит в начале checkIfExtend, до сборки структуры.
 */
@Mixin(PistonBaseBlock.class)
public abstract class PistonBaseBlockMixin {
    @Shadow
    private boolean getNeighborSignal(SignalGetter level, BlockPos pos, Direction direction) {
        return false;
    }

    @Inject(method = "checkIfExtend", at = @At("HEAD"))
    private void kcuisine$crushBasin(Level level, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (level.isClientSide || state.getValue(PistonBaseBlock.EXTENDED)) {
            return;
        }
        Direction facing = state.getValue(PistonBaseBlock.FACING);
        if (!this.getNeighborSignal(level, pos, facing)) {
            return;
        }
        BlockPos target = pos.relative(facing);
        if (level.getBlockState(target).is(ModBlocks.JUICE_BASIN.get())
                && level.getBlockEntity(target) instanceof JuiceBasinBlockEntity basin) {
            level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5F, 1.2F);
            basin.crush(level);
        }
    }
}
