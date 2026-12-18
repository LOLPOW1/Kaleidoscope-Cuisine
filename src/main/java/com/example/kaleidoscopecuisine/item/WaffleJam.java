package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.cook.CookMethod;
import com.example.kaleidoscopecuisine.cook.FoodEffects;
import com.example.kaleidoscopecuisine.data.AgedFood;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Варенье на вафле: банка варенья, поднесённая к вафле на разделочной доске, намазывается на неё. Вафля получает слой
 * варенья (JAM_LAYER: состав банки, цвет слоя красит ItemColor как содержимое банки) и вкус банки: половину её питательности
 * и, если банка созрела, усиленные эффекты. Пустая банка возвращается игроку.
 */
public final class WaffleJam {
    /** Можно ли намазать: на доске вафля без варенья, в руке готовая банка варенья без сырого содержимого. */
    public static boolean canSpread(ItemStack waffle, ItemStack jar) {
        if (!waffle.is(ModItems.WAFFLE.get()) || waffle.has(ModComponents.JAM_LAYER.get())
                || !jar.is(ModItems.CANNED_JAR.get()) || CannedJarItem.isUnsterilized(jar)) {
            return false;
        }
        DishInfo info = jar.get(ModComponents.DISH_INFO.get());
        return info != null && info.method() == CookMethod.JAM && !info.ingredients().isEmpty();
    }

    /** Намазывает варенье (waffle меняется на месте), тратит банку и возвращает пустую. Только сервер. */
    public static void spread(Level level, LivingEntity user, ItemStack waffle, ItemStack jar) {
        DishInfo info = jar.get(ModComponents.DISH_INFO.get());
        waffle.set(ModComponents.JAM_LAYER.get(), info);
        waffle.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(1)); // модель с слоем варенья: только после доски
        FoodProperties food = jar.get(DataComponents.FOOD);
        int share = food == null ? 1 : Math.max(1, food.nutrition() / 2);
        List<MobEffectInstance> effects = new ArrayList<>();
        if (food != null) {
            // эффекты ингредиентов варенья переходят на вафлю вместе со вкусом (в пределах потолка сладостей)
            for (FoodProperties.PossibleEffect effect : food.effects()) {
                effects.add(new MobEffectInstance(effect.effect()));
            }
        }
        AgedFood aged = CannedJarItem.isMature(jar, level) ? jar.get(ModComponents.AGED_FOOD.get()) : null;
        if (aged != null) {
            for (FoodProperties.PossibleEffect effect : aged.effects()) {
                effects.add(new MobEffectInstance(effect.effect()));
            }
            share += aged.nutrition() / 2;
        }
        LiquidFlavor old = waffle.get(ModComponents.LIQUID_FLAVOR.get());
        if (old != null) {
            old.effects().forEach(e -> effects.add(new MobEffectInstance(e)));
        }
        waffle.set(ModComponents.LIQUID_FLAVOR.get(), new LiquidFlavor(FoodEffects.capTicks(FoodEffects.merge(effects), FoodEffects.SWEET_MAX_TICKS),
                (old == null ? 0 : old.nutrition()) + share, old == null ? 0.3F : old.saturation(), -1,
                old == null ? 0.0F : old.extraSaturation(), old == null ? 0 : old.additivePoints()));
        if (!(user instanceof Player player && player.getAbilities().instabuild)) {
            jar.shrink(1);
            if (user instanceof Player player) {
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(ModItems.GLASS_JAR.get()));
            }
        }
    }

    private WaffleJam() {}
}
