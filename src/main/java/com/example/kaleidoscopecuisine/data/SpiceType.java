package com.example.kaleidoscopecuisine.data;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.List;

/**
 * Специи Спецмола (шесть своих предметов и ванильный сахар) и их вклад в блюдо. Голод считается иконками (1 голод = 2 очка еды), насыщение прибавляется
 * к насыщению игрока напрямую. Бонусы небольшие: специя оттеняет вкус, но не заменяет еду.
 */
public enum SpiceType {
    SALT("salt", 0xF2F2EC, 1.5F, 1.5F, List.of()),
    BLACK_PEPPER("black_pepper", 0x2B2622, 0.0F, 1.0F, List.of(effect(MobEffects.MOVEMENT_SPEED, 25, 0))),
    SWEET_PAPRIKA("sweet_paprika", 0xD9462B, 1.0F, 0.0F, List.of(effect(MobEffects.REGENERATION, 6, 0))),
    SMOKED_PAPRIKA("smoked_paprika", 0x8C2F1C, 0.0F, 1.0F, List.of(effect(MobEffects.FIRE_RESISTANCE, 45, 0))),
    GROUND_CHILI("ground_chili", 0xB3180F, 0.0F, 0.0F,
            List.of(effect(MobEffects.DIG_SPEED, 30, 0), effect(MobEffects.MOVEMENT_SPEED, 15, 0))),
    KHMELI_SUNELI("khmeli_suneli", 0x8A7A2E, 0.0F, 1.5F, List.of(effect(MobEffects.REGENERATION, 8, 0))),
    CINNAMON("cinnamon", 0xA9622B, 1.0F, 0.0F, List.of(effect(MobEffects.ABSORPTION, 30, 0))),
    /**
     * Сахар (ванильный minecraft:sugar, своего предмета у этой специи нет): +0.5 голода (1 очко еды) и +2.0 насыщения. Прощает до двух
     * сгоревших ингредиентов, если в блюде меньше 5 ингредиентов (см. Seasoning#burnForgiveness).
     */
    SUGAR("sugar", 0xFFFFFF, 0.5F, 2.0F, List.of());

    private final String id;
    private final int color;
    private final float hunger;
    private final float saturation;
    private final List<MobEffectInstance> effects;

    SpiceType(String id, int color, float hunger, float saturation, List<MobEffectInstance> effects) {
        this.id = id;
        this.color = color;
        this.hunger = hunger;
        this.saturation = saturation;
        this.effects = effects;
    }

    private static MobEffectInstance effect(Holder<MobEffect> effect, int seconds, int amplifier) {
        return new MobEffectInstance(effect, seconds * 20, amplifier);
    }

    /** Есть ли у специи собственный зарегистрированный предмет мода (у сахара нет: это ванильный minecraft:sugar). */
    public boolean hasOwnItem() {
        return this != SUGAR;
    }

    /** Имя предмета (salt, black_pepper...). */
    public String id() {
        return this.id;
    }

    /** Цвет порошка для окраски шаблона предмета. */
    public int color() {
        return this.color;
    }

    /** Прибавка питательности в очках еды (1 голод = 2 очка). */
    public int nutritionPoints() {
        return Math.round(this.hunger * 2.0F);
    }

    /** Прибавка насыщения в очках. */
    public float saturation() {
        return this.saturation;
    }

    public List<MobEffectInstance> effects() {
        return this.effects;
    }
}
