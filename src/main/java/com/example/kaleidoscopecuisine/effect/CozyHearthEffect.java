package com.example.kaleidoscopecuisine.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;

/**
 * Уют: раз в 4 секунды лечит на 1 единицу здоровья (половину сердца), но только там, где уровень блочного освещения выше 12
 * (у очага, факелов и ламп). Достаётся от корицы, тёплых супов и варенья.
 */
public class CozyHearthEffect extends MobEffect {
    private static final int INTERVAL_TICKS = 80;
    private static final int MIN_LIGHT_EXCLUSIVE = 12;

    public CozyHearthEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xF2A65A);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % INTERVAL_TICKS == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide && entity.getHealth() < entity.getMaxHealth()
                && entity.level().getBrightness(LightLayer.BLOCK, entity.blockPosition()) > MIN_LIGHT_EXCLUSIVE) {
            entity.heal(1.0F);
        }
        return true;
    }
}
