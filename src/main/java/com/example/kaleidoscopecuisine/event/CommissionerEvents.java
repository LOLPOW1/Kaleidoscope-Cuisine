package com.example.kaleidoscopecuisine.event;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModProfessions;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Скупка шедевров: ПКМ по комиссару (житель с профессией «Комиссар») готовым блюдом ступени «Шедевр» в руке покупает одно
 * блюдо за {@link #PRICE} изумрудов, со звуком и частицами. Блюда других ступеней комиссар не берёт (о чём сообщает), а
 * обычное окно торговли комиссара без блюда в руке не затрагивается.
 */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID)
public final class CommissionerEvents {
    public static final int PRICE = 5;

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Villager villager)
                || !villager.getVillagerData().getProfession().equals(ModProfessions.COMMISSIONER.get())) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Technique tier = stack.get(ModComponents.TECHNIQUE.get());
        if (tier == null || !stack.has(DataComponents.FOOD)) {
            return; // не блюдо: обычное взаимодействие с жителем
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (villager.isBaby() || villager.isSleeping()) {
            return;
        }
        if (tier != Technique.MASTERPIECE) {
            player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.commissioner.only_masterwork"), true);
            level.playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0F, 1.0F);
            return;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Items.EMERALD, PRICE));
        level.playSound(null, villager.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0F, 1.0F);
        level.playSound(null, villager.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getY(1.5), villager.getZ(), 8, 0.4, 0.3, 0.4, 0.0);
        player.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.commissioner.sold", PRICE), true);
        villager.setUnhappyCounter(0);
    }

    private CommissionerEvents() {}
}
