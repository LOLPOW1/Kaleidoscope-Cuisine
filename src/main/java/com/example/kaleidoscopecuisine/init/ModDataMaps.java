package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.data.JuiceData;
import com.example.kaleidoscopecuisine.data.LiquidData;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

public final class ModDataMaps {
    /** data/<ns>/data_maps/item/juice.json — какие предметы выжимаются и что получается. Только сервер. */
    public static final DataMapType<Item, JuiceData> JUICE =
            DataMapType.builder(KaleidoscopeCuisine.id("juice"), Registries.ITEM, JuiceData.CODEC).build();

    /** data/<ns>/data_maps/item/liquid.json — предметы, которыми можно заливать вок (кроме воды в бутылке и наших соков). */
    public static final DataMapType<Item, LiquidData> LIQUID =
            DataMapType.builder(KaleidoscopeCuisine.id("liquid"), Registries.ITEM, LiquidData.CODEC).build();

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(JUICE);
        event.register(LIQUID);
    }

    private ModDataMaps() {}
}
