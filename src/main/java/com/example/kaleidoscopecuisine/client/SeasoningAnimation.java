package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.network.SeasoningAnimationPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Короткая анимация приправления (Shift + ПКМ соусом, Спецмолом или зеленью): предмет наклоняется вверх и слегка трясётся.
 * От первого лица меняется позиция предмета в руке (RenderHandEvent), в третьем лице поднимается и трясётся рука модели
 * (HumanoidModelMixin). Анимацию запускает пакет SeasoningAnimationPayload, время идёт по игровым тикам клиента.
 */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID, value = Dist.CLIENT)
public final class SeasoningAnimation {
    /** Идущая анимация: когда началась, в какой руке и что за предмет. */
    public record Active(long startTick, boolean mainHand, int kind) {}

    private static final Map<Integer, Active> ACTIVE = new HashMap<>();

    public static void start(int entityId, boolean mainHand, int kind) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            ACTIVE.put(entityId, new Active(mc.level.getGameTime(), mainHand, kind));
        }
    }

    /** Доля анимации 0..1 для сущности или -1, если анимации нет. */
    public static float progress(int entityId, float partialTick) {
        Active active = ACTIVE.get(entityId);
        Minecraft mc = Minecraft.getInstance();
        if (active == null || mc.level == null) {
            return -1.0F;
        }
        float elapsed = mc.level.getGameTime() - active.startTick() + partialTick;
        if (elapsed >= SeasoningAnimationPayload.DURATION_TICKS) {
            ACTIVE.remove(entityId);
            return -1.0F;
        }
        return Math.max(0.0F, elapsed / SeasoningAnimationPayload.DURATION_TICKS);
    }

    public static Active active(int entityId) {
        return ACTIVE.get(entityId);
    }

    /** Плавный подъём и опускание: 0 -> 1 -> 0 за время анимации. */
    public static float envelope(float progress) {
        return Mth.sin(progress * Mth.PI);
    }

    /** Лёгкая тряска: быстрые колебания, затухающие к концу. */
    public static float shake(float progress) {
        return Mth.sin(progress * 38.0F) * envelope(progress);
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Active active = ACTIVE.get(mc.player.getId());
        if (active == null || (event.getHand() == InteractionHand.MAIN_HAND) != active.mainHand()) {
            return;
        }
        float progress = progress(mc.player.getId(), event.getPartialTick());
        if (progress < 0.0F) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        float up = envelope(progress);
        float shake = shake(progress);
        boolean right = (event.getHand() == InteractionHand.MAIN_HAND) == (mc.player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT);
        float side = right ? 1.0F : -1.0F;
        pose.translate(side * -0.05F * up, 0.22F * up, -0.12F * up); // предмет к центру, вверх и чуть вперёд
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-55.0F * up + shake * 4.0F)); // наклон горлышком вверх
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(side * shake * 9.0F)); // встряхивание
    }

    private SeasoningAnimation() {}
}
