package com.example.kaleidoscopecuisine.util;

import com.example.kaleidoscopecuisine.block.FieldCauldronBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Перенос содержимого котла через ванильные действия. Когда игрок наливает воду в пустой котёл или забирает последний
 * слой, ваниль заменяет блок (CAULDRON <-> WATER_CAULDRON), и Minecraft создаёт новую BlockEntity: ингредиенты и ход
 * готовки пропали бы. Перед ванильным действием снимается снимок, после него, если BlockEntity заменилась, он
 * восстанавливается. Только сервер; состояние живёт в пределах одного вызова useItemOn.
 */
public final class CauldronCarryOver {
    private record Pending(BlockEntity before, CompoundTag snapshot) {}

    private static final ThreadLocal<Pending> PENDING = new ThreadLocal<>();

    /** Перед ванильным действием: запоминает BlockEntity котла и её содержимое. */
    public static void begin(Level level, BlockPos pos) {
        PENDING.remove();
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FieldCauldronBlockEntity cauldron) {
            PENDING.set(new Pending(cauldron, cauldron.snapshot(level.registryAccess())));
        }
    }

    /** После ванильного действия: если котёл получил новую BlockEntity, возвращает ей прежнее содержимое. */
    public static void end(Level level, BlockPos pos) {
        Pending pending = PENDING.get();
        PENDING.remove();
        if (pending == null || level.isClientSide) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof FieldCauldronBlockEntity fresh && fresh != pending.before()) {
            fresh.restore(pending.snapshot(), level.registryAccess());
        }
    }

    /** Действие обработал наш код (он сам переносит данные): снимок не нужен. */
    public static void discard() {
        PENDING.remove();
    }

    private CauldronCarryOver() {}
}
