package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.block.JuicerBlock;
import com.example.kaleidoscopecuisine.block.CellarJarBlock;
import com.example.kaleidoscopecuisine.block.CommissionerTableBlock;
import com.example.kaleidoscopecuisine.block.CoveredCauldronBlock;
import com.example.kaleidoscopecuisine.block.CoveredWokBlock;
import com.example.kaleidoscopecuisine.block.JuiceBasinBlock;
import com.example.kaleidoscopecuisine.block.JuiceBasinBlock;
import com.example.kaleidoscopecuisine.block.PlacedDishBlock;
import com.example.kaleidoscopecuisine.block.SpicemillBlock;
import com.example.kaleidoscopecuisine.block.PortGrillBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KaleidoscopeCuisine.MODID);

    public static final DeferredBlock<JuicerBlock> JUICER = BLOCKS.register("juicer",
            () -> new JuicerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F)
                    .sound(SoundType.METAL)));

    /** Рабочее место профессии «Комиссар»; правый клик открывает комиссию брендов (если к столу привязан комиссар). */
    public static final DeferredBlock<CommissionerTableBlock> COMMISSIONER_TABLE = BLOCKS.register("commissioner_table",
            () -> new CommissionerTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));

    /** Поставленная банка консервов (погреб). Данные банки хранит BlockEntity. */
    public static final DeferredBlock<CellarJarBlock> CELLAR_JAR = BLOCKS.register("cellar_jar",
            () -> new CellarJarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(0.3F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()));

    /** Готовое блюдо, поставленное в мир 3D-блоком (внешний вид — модели Kaleidoscope Cookery). Данные блюда хранит BlockEntity. */
    public static final DeferredBlock<PlacedDishBlock> PLACED_DISH = BLOCKS.register("placed_dish",
            () -> new PlacedDishBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(0.3F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));

    /** Ванильный котёл с крышкой от кастрюли («Покрытый котёл»). Предмета нет: появляется при установке крышки. */
    public static final DeferredBlock<CoveredCauldronBlock> COVERED_CAULDRON = BLOCKS.register("covered_cauldron",
            () -> new CoveredCauldronBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON).noOcclusion()));

    /** Вок Kaleidoscope с крышкой («Покрытый вок»). Предмета нет: появляется при установке крышки. */
    public static final DeferredBlock<CoveredWokBlock> COVERED_WOK = BLOCKS.register("covered_wok", CoveredWokBlock::new);

    /** Таз для выдавливания соков: сок давится здесь (ногами, булавой, поршнем), вода над огнём даёт соль. */
    public static final DeferredBlock<JuiceBasinBlock> JUICE_BASIN = BLOCKS.register("juice_basin",
            () -> new JuiceBasinBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.8F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /** Вафельница: открытая и закрытая модели, запускается редстоуном. */
    public static final DeferredBlock<PortGrillBlock> PORT_GRILL = BLOCKS.register("port_grill",
            () -> new PortGrillBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    /** Поставленный Спецмол: специи хранит BlockEntity, содержимое переносится из предмета и обратно. */
    public static final DeferredBlock<SpicemillBlock> SPICEMILL = BLOCKS.register("spicemill",
            () -> new SpicemillBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));

    private ModBlocks() {}
}
