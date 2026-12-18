package com.example.kaleidoscopecuisine.effect;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Свежак: пока действует, снимает утомление и замедление и даёт +15% к скорости разрушения блоков.
 * Достаётся от мяты, цитрусов, слаша и холодных напитков.
 */
public class RefreshmentEffect extends MobEffect {
    public RefreshmentEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x7FE8D8);
        this.addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, KaleidoscopeCuisine.id("effect.refreshment.break_speed"),
                0.15D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        entity.removeEffect(MobEffects.DIG_SLOWDOWN);
        entity.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        return true;
    }
}
