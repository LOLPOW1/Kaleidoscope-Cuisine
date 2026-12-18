package com.example.kaleidoscopecuisine.event;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.util.PotData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Крышка томления делает вок «Покрытым воком»: когда его ломает игрок, крышка возвращается предметом, а не пропадает. */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID)
public final class WokLidEvents {
    private WokLidEvents() {}

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getPlayer().isCreative()) {
            return;
        }
        BlockPos pos = event.getPos();
        if (level.getBlockEntity(pos) instanceof PotData data) {
            ItemStack lid = data.kcuisine$takeLid();
            if (!lid.isEmpty()) {
                Block.popResource(level, pos, lid);
            }
        }
    }
}
