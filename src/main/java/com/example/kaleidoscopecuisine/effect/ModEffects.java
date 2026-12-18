package com.example.kaleidoscopecuisine.effect;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Три полезных эффекта еды и метка «форма черепахи» (иконки 18x18 в textures/mob_effect). */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, KaleidoscopeCuisine.MODID);

    public static final DeferredHolder<MobEffect, RefreshmentEffect> REFRESHMENT = EFFECTS.register("refreshment", RefreshmentEffect::new);
    public static final DeferredHolder<MobEffect, SpicyHeatEffect> SPICY_HEAT = EFFECTS.register("spicy_heat", SpicyHeatEffect::new);
    public static final DeferredHolder<MobEffect, CozyHearthEffect> COZY_HEARTH = EFFECTS.register("cozy_hearth", CozyHearthEffect::new);
    public static final DeferredHolder<MobEffect, TurtleFormEffect> TURTLE_FORM = EFFECTS.register("turtle_form", TurtleFormEffect::new);

    private ModEffects() {}
}
