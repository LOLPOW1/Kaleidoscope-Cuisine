package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Точки интереса жителей. Чтобы безработный житель вообще мог занять рабочее место, тип также перечислен в теге
 * data/minecraft/tags/point_of_interest_type/acquirable_job_site.json.
 */
public final class ModPoiTypes {
    public static final DeferredRegister<PoiType> POI_TYPES =
            DeferredRegister.create(BuiltInRegistries.POINT_OF_INTEREST_TYPE, KaleidoscopeCuisine.MODID);

    public static final DeferredHolder<PoiType, PoiType> COMMISSIONER_TABLE = POI_TYPES.register("commissioner_table",
            () -> new PoiType(ImmutableSet.copyOf(ModBlocks.COMMISSIONER_TABLE.get().getStateDefinition().getPossibleStates()), 1, 1));

    private ModPoiTypes() {}
}
