package com.example.kaleidoscopecuisine.modifier;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Загружает data/&lt;namespace&gt;/ingredient_modifiers/*.json (перезагружается командой /reload). */
public class IngredientModifierLoader extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();

    public IngredientModifierLoader() {
        super(new Gson(), "ingredient_modifiers");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<IngredientModifier> loaded = new ArrayList<>();
        files.forEach((id, json) -> IngredientModifier.FILE_CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> LOGGER.error("[kaleidoscope_cuisine] Bad ingredient modifier {}: {}", id, error))
                .ifPresent(loaded::addAll));
        IngredientModifiers.setServer(loaded);
        LOGGER.info("[kaleidoscope_cuisine] Loaded {} ingredient modifier definitions", loaded.size());
    }
}
