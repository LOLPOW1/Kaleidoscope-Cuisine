package com.example.kaleidoscopecuisine;

import com.example.kaleidoscopecuisine.effect.ModEffects;
import com.example.kaleidoscopecuisine.init.*;
import com.example.kaleidoscopecuisine.network.ModNetwork;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;

/**
 * Аддон к Kaleidoscope Cookery. Этап 1: каркас, компоненты данных, система названий, соковыжималка.
 * Хуки в вок и доску Kaleidoscope (миксины) добавляются на следующем этапе.
 */
@Mod(KaleidoscopeCuisine.MODID)
public class KaleidoscopeCuisine {
    public static final String MODID = "kaleidoscope_cuisine";

    public KaleidoscopeCuisine(IEventBus modBus, ModContainer container) {
        ModComponents.COMPONENTS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModParticles.PARTICLES.register(modBus);
        ModRecipes.SERIALIZERS.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        ModPoiTypes.POI_TYPES.register(modBus);
        ModProfessions.PROFESSIONS.register(modBus);
        ModTabs.TABS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        modBus.addListener(ModNetwork::register);
        modBus.addListener(ModDataMaps::register);
        modBus.addListener(KaleidoscopeCuisine::addBlocksToBlockEntityTypes);
        container.registerConfig(ModConfig.Type.COMMON, CuisineConfig.SPEC);
    }

    /** Воронки и трубы могут подавать в соковыжималку стеклянные бутылки. */

    /** «Покрытый вок» делит BlockEntity с обычным воком Kaleidoscope: блок добавляется в допустимые блоки её типа. */
    private static void addBlocksToBlockEntityTypes(BlockEntityTypeAddBlocksEvent event) {
        event.modify(com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks.POT_BE.get(), ModBlocks.COVERED_WOK.get());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
