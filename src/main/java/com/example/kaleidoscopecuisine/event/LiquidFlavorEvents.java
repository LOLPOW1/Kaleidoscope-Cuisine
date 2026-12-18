package com.example.kaleidoscopecuisine.event;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.cook.FoodEffects;
import com.example.kaleidoscopecuisine.cook.StuffyFuns;
import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.init.ModComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Применяет добавку блюда из вока при употреблении (любого: и по рецепту Kaleidoscope, и своего):
 * эффекты и питательность жидкостей / редких ингредиентов, а также предел питательности (nutrition_cap),
 * когда блюдо помешивали меньше минимума. Предел работает и для блюд Kaleidoscope, у которых сытность считается
 * внутри предмета: уровень голода игрока запоминается в начале употребления и после него ограничивается.
 */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID)
public final class LiquidFlavorEvents {
    private static final Map<UUID, Integer> FOOD_BEFORE = new ConcurrentHashMap<>();

    @SubscribeEvent
    public static void onStart(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide) {
            LiquidFlavor flavor = event.getItem().get(ModComponents.LIQUID_FLAVOR.get());
            if (flavor != null && flavor.nutritionCap() >= 0) {
                FOOD_BEFORE.put(player.getUUID(), player.getFoodData().getFoodLevel());
            }
        }
    }

    @SubscribeEvent
    public static void onStop(LivingEntityUseItemEvent.Stop event) {
        if (event.getEntity() instanceof Player player) {
            FOOD_BEFORE.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onFinish(LivingEntityUseItemEvent.Finish event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        StuffyFuns.trigger(entity, event.getItem()); // скрытые эффекты Stuffy'n'Funs: никаких подсказок и сообщений
        LiquidFlavor flavor = event.getItem().get(ModComponents.LIQUID_FLAVOR.get());
        if (flavor == null) {
            return;
        }
        FoodEffects.applyFlavorEffects(entity, event.getItem(), flavor.effects(), 1.0F, flavor.maxTicksOverride()); // допуск и потолок длительности зависят от ступени блюда
        if (entity instanceof Player player) {
            if (flavor.nutrition() > 0 || flavor.saturation() > 0.0F) {
                player.getFoodData().eat(Math.max(0, flavor.nutrition()), Math.max(0.0F, flavor.saturation()));
            }
            if (flavor.extraSaturation() > 0.0F) {
                var food = player.getFoodData();
                food.setSaturation(Math.min(food.getSaturationLevel() + flavor.extraSaturation(), food.getFoodLevel()));
            }
            Integer before = FOOD_BEFORE.remove(player.getUUID());
            if (before != null && flavor.nutritionCap() >= 0) {
                int allowed = before + flavor.nutritionCap();
                if (player.getFoodData().getFoodLevel() > allowed) {
                    player.getFoodData().setFoodLevel(allowed);
                }
            }
        }
    }

    private LiquidFlavorEvents() {}
}
