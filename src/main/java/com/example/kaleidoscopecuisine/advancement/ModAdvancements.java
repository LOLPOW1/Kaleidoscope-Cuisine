package com.example.kaleidoscopecuisine.advancement;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/**
 * Достижения вкладки kaleidoscope_cuisine:root. Условия выдаются кодом в нужный момент (у каждого достижения единственный
 * критерий «done» с триггером minecraft:impossible, см. data/kaleidoscope_cuisine/advancement).
 */
public final class ModAdvancements {
    /** Первый надрез (корень вкладки). */
    public static final String ROOT = "root";
    public static final String THAI_TRICK = "thai_trick";
    public static final String NO_SHOES = "no_shoes";
    public static final String FRUIT_NINJA = "fruit_ninja_cracker";
    public static final String WINTER_STOCK = "winter_stock";
    public static final String OWN_MENU = "own_menu";
    public static final String OWN_BUSINESS = "own_business";
    public static final String CHILDHOOD_DREAM = "childhood_dream";
    public static final String BANKRUPTCY = "bankruptcy";

    private static final String CRITERION = "done";

    /** Выдаёт достижение игроку (повторный вызов безвреден). */
    public static void award(ServerPlayer player, String id) {
        AdvancementHolder holder = player.server.getAdvancements().get(KaleidoscopeCuisine.id(id));
        if (holder != null && !player.getAdvancements().getOrStartProgress(holder).isDone()) {
            player.getAdvancements().award(holder, CRITERION);
        }
    }

    private ModAdvancements() {}
}
