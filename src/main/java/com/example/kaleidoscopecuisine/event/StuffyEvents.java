package com.example.kaleidoscopecuisine.event;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.cook.StuffyFuns;
import com.example.kaleidoscopecuisine.effect.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Тики Stuffy'n'Funs: принудительная плавательная поза у «черепахи» (на обеих сторонах, чтобы клиент не сбрасывал позу)
 * и отложенное Медленное падение после запуска панцирем шалкера (оно включается, когда игрок начинает падать).
 */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID)
public final class StuffyEvents {
    private static final int SLOW_FALLING_TICKS = 300;
    private static final int MIN_FLIGHT_TICKS = 5;
    private static final int MAX_FLIGHT_TICKS = 200;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.hasEffect(ModEffects.TURTLE_FORM)) {
            // поза плавания даже на суше: вместе с замедлением игрок буквально ползёт по земле
            player.setSwimming(true);
            player.setPose(Pose.SWIMMING);
        }
        if (player.level().isClientSide || !player.getPersistentData().contains(StuffyFuns.SHULKER_FLIGHT_KEY)) {
            return;
        }
        int ticks = player.getPersistentData().getInt(StuffyFuns.SHULKER_FLIGHT_KEY) + 1;
        boolean falling = ticks >= MIN_FLIGHT_TICKS && (player.getDeltaMovement().y < 0.0 || player.onGround());
        if (falling || ticks >= MAX_FLIGHT_TICKS) {
            player.getPersistentData().remove(StuffyFuns.SHULKER_FLIGHT_KEY);
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW_FALLING_TICKS, 0)); // мягкая посадка после подъёма
        } else {
            player.getPersistentData().putInt(StuffyFuns.SHULKER_FLIGHT_KEY, ticks);
        }
    }

    private StuffyEvents() {}
}
