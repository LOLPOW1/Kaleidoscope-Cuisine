package com.example.kaleidoscopecuisine.naming;

import com.example.kaleidoscopecuisine.branding.BrandSavedData;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.item.SauceBottleItem;
import com.example.kaleidoscopecuisine.network.OpenNameScreenPayload;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Optional;
import java.util.UUID;

/**
 * Общая система названий для блюд и соков.
 * Схема: предмет получает одноразовый токен -> клиент открывает экран ввода ->
 * сервер находит предмет с этим токеном в инвентаре, ставит CUSTOM_NAME и снимает токен.
 * Весь ввод проверяется на сервере.
 */
public final class Naming {

    /**
     * Помечает предмет токеном и открывает у игрока окно ввода названия.
     * Предмет должен оказаться в инвентаре игрока сразу после вызова.
     * Возвращает false, если название не предлагается (выключено в конфиге или нет свободного слота).
     */
    public static boolean beginNaming(ServerPlayer player, ItemStack stack, String hint) {
        if (!CuisineConfig.NAMING_ENABLED.get() || !isNamingEnabledFor(stack) || player.getInventory().getFreeSlot() < 0) {
            return false;
        }
        UUID token = UUID.randomUUID();
        stack.set(ModComponents.NAMING_TOKEN.get(), token);
        PacketDistributor.sendToPlayer(player,
                new OpenNameScreenPayload(token, hint, CuisineConfig.MAX_NAME_LENGTH.get()));
        return true;
    }

    /** Название предлагается не для всего: соки и жидкий жир, а также соусы включаются отдельными настройками. */
    public static boolean isNamingEnabledFor(ItemStack stack) {
        if (stack.is(ModItems.JUICE_BOTTLE.get()) || stack.is(ModItems.FAT_BOTTLE.get())) {
            return CuisineConfig.ENABLE_JUICE_AND_FAT_NAMING.get();
        }
        if (stack.getItem() instanceof SauceBottleItem) {
            return CuisineConfig.ENABLE_SAUCE_NAMING.get();
        }
        return true;
    }

    /** Выдать предмет игроку и (если включено) предложить дать ему название. */
    public static void giveWithNaming(ServerPlayer player, ItemStack stack, String hint) {
        beginNaming(player, stack, hint);
        give(player, stack);
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** Применить введённое игроком название. Пустая строка = оставить без названия. */
    public static void apply(ServerPlayer player, UUID token, String rawName, Optional<UUID> brand) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (token.equals(stack.get(ModComponents.NAMING_TOKEN.get()))) {
                stack.remove(ModComponents.NAMING_TOKEN.get());
                String name = sanitize(rawName);
                if (!name.isEmpty()) {
                    stack.set(DataComponents.CUSTOM_NAME,
                            Component.literal(name).withStyle(style -> style.withItalic(false)));
                }
                // выбранный в окне названия бренд: только существующий на сервере, любой из зарегистрированных
                brand.filter(owner -> BrandSavedData.get(player.server).byOwner(owner).isPresent())
                        .ifPresent(owner -> stack.set(ModComponents.BRAND.get(), owner));
                inv.setChanged();
                player.containerMenu.broadcastChanges();
                return;
            }
        }
    }

    /** Убирает токены у всех предметов игрока (на случай закрытой игры во время ввода). */
    public static void stripTokens(ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.has(ModComponents.NAMING_TOKEN.get())) {
                stack.remove(ModComponents.NAMING_TOKEN.get());
            }
        }
    }

    static String sanitize(String raw) {
        String s = raw.replaceAll("[\\p{Cntrl}\u00A7]", "").replaceAll("\\s+", " ").trim();
        int max = CuisineConfig.MAX_NAME_LENGTH.get();
        if (s.length() > max) {
            s = s.substring(0, max).trim();
        }
        return s;
    }

    private Naming() {}
}
