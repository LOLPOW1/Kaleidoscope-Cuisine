package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Профессии жителей мода. Текстура одежды: textures/entity/villager/profession/commissioner.png. */
public final class ModProfessions {
    public static final DeferredRegister<VillagerProfession> PROFESSIONS =
            DeferredRegister.create(BuiltInRegistries.VILLAGER_PROFESSION, KaleidoscopeCuisine.MODID);

    /** Комиссар: работает за столом комиссара. */
    public static final DeferredHolder<VillagerProfession, VillagerProfession> COMMISSIONER = PROFESSIONS.register("commissioner",
            () -> new VillagerProfession("commissioner",
                    poi -> poi.is(ModPoiTypes.COMMISSIONER_TABLE.getKey()),
                    poi -> poi.is(ModPoiTypes.COMMISSIONER_TABLE.getKey()),
                    ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_LIBRARIAN));

    private ModProfessions() {}
}
