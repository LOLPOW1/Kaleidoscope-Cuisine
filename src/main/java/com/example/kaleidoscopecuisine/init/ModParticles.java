package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.particle.JamBubbleOptions;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(BuiltInRegistries.PARTICLE_TYPE, KaleidoscopeCuisine.MODID);

    /** Густой пузырь кипящего варенья (цвет по преобладающему ингредиенту). */
    public static final DeferredHolder<ParticleType<?>, ParticleType<JamBubbleOptions>> JAM_BUBBLE =
            PARTICLES.register("jam_bubble", () -> new ParticleType<JamBubbleOptions>(false) {
                @Override
                public MapCodec<JamBubbleOptions> codec() {
                    return JamBubbleOptions.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, JamBubbleOptions> streamCodec() {
                    return JamBubbleOptions.STREAM_CODEC;
                }
            });

    private ModParticles() {}
}
