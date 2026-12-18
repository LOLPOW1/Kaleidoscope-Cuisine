package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.block.CellarJarBlockEntity;
import com.example.kaleidoscopecuisine.block.FieldCauldronBlockEntity;
import com.example.kaleidoscopecuisine.block.JuicerBlockEntity;
import net.minecraft.world.level.block.Blocks;
import com.example.kaleidoscopecuisine.block.JuiceBasinBlockEntity;
import com.example.kaleidoscopecuisine.block.PlacedDishBlockEntity;
import com.example.kaleidoscopecuisine.block.SpicemillBlockEntity;
import com.example.kaleidoscopecuisine.block.PortGrillBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, KaleidoscopeCuisine.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<JuicerBlockEntity>> JUICER =
            BLOCK_ENTITIES.register("juicer", () ->
                    BlockEntityType.Builder.of(JuicerBlockEntity::new, ModBlocks.JUICER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CellarJarBlockEntity>> CELLAR_JAR =
            BLOCK_ENTITIES.register("cellar_jar", () ->
                    BlockEntityType.Builder.of(CellarJarBlockEntity::new, ModBlocks.CELLAR_JAR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PlacedDishBlockEntity>> PLACED_DISH =
            BLOCK_ENTITIES.register("placed_dish", () ->
                    BlockEntityType.Builder.of(PlacedDishBlockEntity::new, ModBlocks.PLACED_DISH.get()).build(null));

    /** Ванильный котёл (пустой, с водой) и покрытый котёл с крышкой: походная кухня на 6 порций. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FieldCauldronBlockEntity>> FIELD_CAULDRON =
            BLOCK_ENTITIES.register("field_cauldron", () -> BlockEntityType.Builder.of(
                    FieldCauldronBlockEntity::new, Blocks.CAULDRON, Blocks.WATER_CAULDRON,
                    ModBlocks.COVERED_CAULDRON.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpicemillBlockEntity>> SPICEMILL =
            BLOCK_ENTITIES.register("spicemill", () ->
                    BlockEntityType.Builder.of(SpicemillBlockEntity::new, ModBlocks.SPICEMILL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PortGrillBlockEntity>> PORT_GRILL =
            BLOCK_ENTITIES.register("port_grill", () ->
                    BlockEntityType.Builder.of(PortGrillBlockEntity::new, ModBlocks.PORT_GRILL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<JuiceBasinBlockEntity>> JUICE_BASIN =
            BLOCK_ENTITIES.register("juice_basin", () ->
                    BlockEntityType.Builder.of(JuiceBasinBlockEntity::new, ModBlocks.JUICE_BASIN.get()).build(null));

    private ModBlockEntities() {}
}
