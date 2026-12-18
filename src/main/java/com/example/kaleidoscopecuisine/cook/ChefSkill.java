package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModAttachments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * Скрытый навык шефа (chef.enableChefSkill, по умолчанию выключен): новичок -> опытный -> шеф. Пока навык выключен,
 * режем по 1 предмету за удар, все соусы доступны, бонусов к блюдам нет. Уровень не показывается игроку.
 */
public final class ChefSkill {
    public static final int LEVEL_2_XP = 150;
    public static final int LEVEL_3_XP = 600;

    public static boolean enabled() {
        return CuisineConfig.ENABLE_CHEF_SKILL.get();
    }

    /** Уровень 1..3 (при выключенном навыке не используется). */
    public static int level(Player player) {
        int xp = player.getData(ModAttachments.CHEF_XP.get());
        return xp >= LEVEL_3_XP ? 3 : xp >= LEVEL_2_XP ? 2 : 1;
    }

    public static void addXp(ServerPlayer player, int amount) {
        if (enabled()) {
            player.setData(ModAttachments.CHEF_XP.get(), player.getData(ModAttachments.CHEF_XP.get()) + amount);
        }
    }

    /** Сколько предметов режется за один удар ножом. */
    public static int cutCount(Player player) {
        return enabled() ? level(player) : 1;
    }

    /** Овощной соус можно применять с уровня 2. */
    public static boolean canUseVegetableSauce(Player player) {
        return !enabled() || level(player) >= 2;
    }

    /** Демиглас и бёр-монте открываются на уровне 3. */
    public static boolean canMakeChefSauces(Player player) {
        return !enabled() || level(player) >= 3;
    }

    /** Бонус к блюду, приготовленному игроком: +1 питательности (ур. 2); +2.5 питательности и +3 насыщения (ур. 3). */
    public static void applyDishBonus(ItemStack dish, Player player) {
        if (!enabled()) {
            return;
        }
        FoodProperties food = dish.get(DataComponents.FOOD);
        int level = level(player);
        if (food == null || level < 2) {
            return;
        }
        float nutrition = level >= 3 ? 2.5F : 1.0F;
        float saturation = level >= 3 ? 3.0F : 0.0F;
        dish.set(DataComponents.FOOD, new FoodProperties(food.nutrition() + Math.round(nutrition),
                food.saturation() + saturation, food.canAlwaysEat(), food.eatSeconds(), food.usingConvertsTo(), food.effects()));
    }

    private ChefSkill() {}
}
