package com.example.kaleidoscopecuisine.event;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.block.JuiceBasinBlockEntity;
import com.example.kaleidoscopecuisine.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Прыжки на Таз давят сок (по 2 на слой). Два источника, чтобы засчитывалось всё и в любом режиме игры:
 * <ul>
 * <li>прыжок, когда ноги внутри таза (событие прыжка): внутри таза пол на высоте 2 пикселей, и игра считает опорой блок под
 * тазом, поэтому ни fallOn, ни событие падения здесь не помогали; в творческом режиме событие падения не приходит вовсе;</li>
 * <li>приземление на край таза (fallOn блока) после прыжка или падения снаружи.</li>
 * </ul>
 * Прыжок, начатый в тазе, помечается, и его приземление на край не засчитывается второй раз.
 */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID)
public final class BasinEvents {
    /** Через сколько тиков метка прыжка из таза устаревает. */
    private static final long JUMP_MARK_TICKS = 40L;
    private static final Map<UUID, Long> JUMPED = new ConcurrentHashMap<>();

    private BasinEvents() {}

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        Level level = entity.level();
        if (level.isClientSide) {
            return;
        }
        BlockPos feet = BlockPos.containing(entity.getX(), entity.getY() + 0.01D, entity.getZ());
        if (level.getBlockState(feet).is(ModBlocks.JUICE_BASIN.get())
                && level.getBlockEntity(feet) instanceof JuiceBasinBlockEntity basin) {
            JUMPED.put(entity.getUUID(), level.getGameTime());
            basin.stomp(level, entity);
        }
    }

    /**
     * Приземление на таз (вызывается из fallOn блока). false = это приземление после прыжка из самого таза, оно уже
     * засчитано при взлёте.
     */
    public static boolean countLanding(Entity entity) {
        Long mark = JUMPED.remove(entity.getUUID());
        return mark == null || entity.level().getGameTime() - mark > JUMP_MARK_TICKS;
    }
}
