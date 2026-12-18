package com.example.kaleidoscopecuisine.util;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Защита загрузки чанков: сосуды хранят предметы и жидкости из других модов, а мод могут удалить или обновить. Любая ошибка
 * чтения записи (битый тег, незнакомый предмет, эффект или жидкость пропавшего мода) не должна ронять загрузку мира:
 * запись пропускается, в лог пишется предупреждение, остальное состояние читается дальше.
 */
public final class SafeNbt {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** Выполняет чтение; при любой ошибке пишет предупреждение и продолжает загрузку. */
    public static void run(String what, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("[Kaleidoscope Cuisine] Не удалось прочитать {} (запись пропущена): {}", what, e.toString());
        }
    }

    /** Есть ли предмет с таким id в реестре. Перед разрешением id из NBT всегда проверяйте им: пропавший мод даёт воздух. */
    public static boolean itemExists(@Nullable ResourceLocation id) {
        return id != null && BuiltInRegistries.ITEM.containsKey(id);
    }

    public static void warn(String message, Object... args) {
        LOGGER.warn("[Kaleidoscope Cuisine] " + message, args);
    }

    private SafeNbt() {}
}
