package com.example.kaleidoscopecuisine.effect;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Пряный жар: полная защита от замерзания в рыхлом снеге (счётчик заморозки каждый тик сбрасывается) и +10% к скорости
 * движения. Достаётся от чили, перца и имбиря.
 */
public class SpicyHeatEffect extends MobEffect {
    public SpicyHeatEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE0502A);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, KaleidoscopeCuisine.id("effect.spicy_heat.speed"),
                0.10D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        entity.setTicksFrozen(0);
        return true;
    }
}
