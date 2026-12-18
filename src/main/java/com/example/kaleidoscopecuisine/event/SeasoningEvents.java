package com.example.kaleidoscopecuisine.event;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.cook.ChefSkill;
import com.example.kaleidoscopecuisine.cook.CookingModel;
import com.example.kaleidoscopecuisine.cook.Seasoning;
import com.example.kaleidoscopecuisine.data.SauceData;
import com.example.kaleidoscopecuisine.data.SpiceType;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModSounds;
import com.example.kaleidoscopecuisine.item.SauceBottleItem;
import com.example.kaleidoscopecuisine.item.SpiceHelper;
import com.example.kaleidoscopecuisine.item.SpiceItem;
import com.example.kaleidoscopecuisine.item.SpicemillItem;
import com.example.kaleidoscopecuisine.network.SeasoningAnimationPayload;
import com.example.kaleidoscopecuisine.util.SeasoningVessel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * Приправы во время готовки. Shift + ПКМ бутылкой соуса или Спецмолом по вoку, горшку или котлу, где идёт готовка, добавляет
 * соус или верхнюю специю прямо в блюдо (правила те же: до 2 соусов, до 2 разных специй, скрытый бюджет добавок). Рубленая
 * зелень добавляется простым ПКМ. Обычный ПКМ бутылкой соуса (без Shift) работает как раньше. Событие приходит до обработки
 * блока, поэтому сосуд не принимает предмет как ингредиент; перехватывается и на клиенте, чтобы результат совпадал.
 */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID)
public final class SeasoningEvents {
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        boolean sauce = stack.getItem() instanceof SauceBottleItem;
        boolean mill = stack.getItem() instanceof SpicemillItem;
        boolean herbs = stack.is(ModItems.CHOPPED_HERBS.get());
        if (!sauce && !mill && !herbs) {
            return;
        }
        if ((sauce || mill) && !player.isShiftKeyDown()) {
            return; // без Shift: как раньше (ингредиент, налив, установка Спецмола)
        }
        BlockEntity be = event.getLevel().getBlockEntity(event.getPos());
        if (!(be instanceof SeasoningVessel vessel) || !vessel.kcuisine$canSeasonNow()) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(event.getLevel() instanceof ServerLevel level) || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        InteractionHand hand = event.getHand();
        boolean done;
        if (sauce) {
            done = seasonSauce(serverPlayer, stack, vessel, level, event.getPos(), hand);
        } else if (mill) {
            done = seasonSpice(serverPlayer, stack, vessel, level, event.getPos(), hand);
        } else {
            done = sprinkleHerbs(serverPlayer, stack, vessel, level, event.getPos(), hand);
        }
        if (done) {
            vessel.kcuisine$seasoningChanged();
        }
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    private static boolean seasonSauce(ServerPlayer player, ItemStack stack, SeasoningVessel vessel, ServerLevel level, BlockPos pos,
                                       InteractionHand hand) {
        SauceBottleItem bottle = (SauceBottleItem) stack.getItem();
        SauceData data = stack.get(ModComponents.SAUCE_DATA.get());
        if (data == null || data.uses() <= 0) {
            return false;
        }
        boolean allowed = bottle.isChefSauce() ? ChefSkill.canMakeChefSauces(player) : ChefSkill.canUseVegetableSauce(player);
        if (!allowed) {
            message(player, "message.kaleidoscope_cuisine.sauce.locked");
            return false;
        }
        Seasoning seasoning = vessel.kcuisine$seasoning();
        String problem = seasoning.sauceProblem();
        if (problem != null) {
            message(player, problem);
            return false;
        }
        seasoning.addSauce(BuiltInRegistries.ITEM.getKey(bottle), data);
        if (!player.getAbilities().instabuild) {
            if (data.uses() - 1 <= 0) {
                player.setItemInHand(hand, new ItemStack(Items.GLASS_BOTTLE)); // порции кончились: остаётся пустая бутылка
            } else {
                stack.set(ModComponents.SAUCE_DATA.get(), data.withUses(data.uses() - 1));
            }
        }
        level.playSound(null, pos, SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 1.0F, 1.0F);
        effects(level, pos, 0xFF000000 | data.color());
        animate(player, hand, SeasoningAnimationPayload.SAUCE);
        return true;
    }

    private static boolean seasonSpice(ServerPlayer player, ItemStack mill, SeasoningVessel vessel, ServerLevel level, BlockPos pos,
                                       InteractionHand hand) {
        ItemStack top = SpiceHelper.topSpice(mill);
        if (top.isEmpty() || !(top.getItem() instanceof SpiceItem spice)) {
            message(player, "message.kaleidoscope_cuisine.spicemill.empty");
            return false;
        }
        SpiceType type = spice.getType();
        Seasoning seasoning = vessel.kcuisine$seasoning();
        String problem = seasoning.spiceProblem(type);
        if (problem != null) {
            message(player, problem);
            return false;
        }
        seasoning.addSpice(BuiltInRegistries.ITEM.getKey(top.getItem()));
        if (!player.getAbilities().instabuild) {
            SpiceHelper.consumeTop(mill, top);
        }
        level.playSound(null, pos, ModSounds.SPICEMILL_GRIND.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        effects(level, pos, 0xFF000000 | type.color());
        animate(player, hand, SeasoningAnimationPayload.SPICE);
        return true;
    }

    private static boolean sprinkleHerbs(ServerPlayer player, ItemStack stack, SeasoningVessel vessel, ServerLevel level, BlockPos pos,
                                         InteractionHand hand) {
        if (vessel.kcuisine$isSweetDish()) {
            message(player, "message.kaleidoscope_cuisine.herbs.sweet"); // в десерты зелень не кладут
            return false;
        }
        boolean early = vessel.kcuisine$cookProgress() < CookingModel.PERFECT_MIN;
        if (!vessel.kcuisine$seasoning().addHerbs(early, level.getGameTime(), stack.get(ModComponents.CUT_SOURCE.get()))) {
            message(player, "message.kaleidoscope_cuisine.herbs.already");
            return false;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.PLAYERS, 1.0F, 1.2F);
        level.sendParticles(ParticleTypes.COMPOSTER, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 8, 0.25, 0.1, 0.25, 0.02);
        animate(player, hand, SeasoningAnimationPayload.HERBS);
        return true;
    }

    /** Капли цвета добавки падают в сосуд, а после успешного приправления вокруг сосуда идут частицы WAX_OFF и SCRAPE. */
    private static void effects(ServerLevel level, BlockPos pos, int argb) {
        Vector3f color = new Vector3f(((argb >> 16) & 0xFF) / 255.0F, ((argb >> 8) & 0xFF) / 255.0F, (argb & 0xFF) / 255.0F);
        level.sendParticles(new DustParticleOptions(color, 1.0F), pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 14, 0.18, 0.05, 0.18, 0.0);
        level.sendParticles(ParticleTypes.WAX_OFF, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 10, 0.45, 0.25, 0.45, 0.0);
        level.sendParticles(ParticleTypes.SCRAPE, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 8, 0.45, 0.25, 0.45, 0.0);
    }

    private static void animate(ServerPlayer player, InteractionHand hand, int kind) {
        player.swing(hand, true);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new SeasoningAnimationPayload(player.getId(), hand == InteractionHand.MAIN_HAND, kind));
    }

    private SeasoningEvents() {}
}
