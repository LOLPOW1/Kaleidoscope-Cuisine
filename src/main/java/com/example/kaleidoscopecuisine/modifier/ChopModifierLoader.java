package com.example.kaleidoscopecuisine.modifier;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.List;

/**
 * Загружает data/&lt;namespace&gt;/chop_modifier.json из любого пространства имён любого датапака (файл лежит в корне data/&lt;ns&gt;/, а не в
 * папке). Файлы всех паков и пространств складываются в один список; перезагружается командой /reload.
 */
public class ChopModifierLoader extends SimplePreparableReloadListener<List<ChopModifier>> {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FILE = "chop_modifier.json";

    @Override
    protected List<ChopModifier> prepare(ResourceManager manager, ProfilerFiller profiler) {
        List<ChopModifier> loaded = new ArrayList<>();
        // сначала встроенный файл мода, затем остальные пространства имён: у моддеров свои записи идут следом
        List<String> namespaces = new ArrayList<>(manager.getNamespaces());
        namespaces.remove("kaleidoscope_cuisine");
        namespaces.add(0, "kaleidoscope_cuisine");
        for (String namespace : namespaces) {
            ResourceLocation file = ResourceLocation.fromNamespaceAndPath(namespace, FILE);
            for (Resource resource : manager.getResourceStack(file)) {
                try (BufferedReader reader = resource.openAsReader()) {
                    JsonElement json = JsonParser.parseReader(reader);
                    ChopModifier.FILE_CODEC.parse(JsonOps.INSTANCE, json)
                            .resultOrPartial(error -> LOGGER.error("[kaleidoscope_cuisine] Bad {} in {} ({}): {}", FILE, namespace,
                                    resource.sourcePackId(), error))
                            .ifPresent(loaded::addAll);
                } catch (Exception e) {
                    LOGGER.error("[kaleidoscope_cuisine] Cannot read {} in {} ({}): {}", FILE, namespace, resource.sourcePackId(),
                            e.toString());
                }
            }
        }
        return loaded;
    }

    @Override
    protected void apply(List<ChopModifier> loaded, ResourceManager manager, ProfilerFiller profiler) {
        ChopModifiers.set(loaded);
        LOGGER.info("[kaleidoscope_cuisine] Loaded {} chop modifier entries", loaded.size());
    }
}
