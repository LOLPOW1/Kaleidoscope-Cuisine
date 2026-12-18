package com.example.kaleidoscopecuisine.data;

import com.mojang.datafixers.util.Either;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import net.minecraft.world.effect.MobEffectInstance;
import org.slf4j.Logger;

import java.util.List;

/** Кодеки, которые переживают данные пропавших модов: незнакомый элемент списка пропускается, а не ломает весь предмет. */
public final class LenientCodecs {
    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Список эффектов, где эффект неизвестного мода (или битая запись) молча пропускается с предупреждением в логе. Без
     * этого один пропавший эффект делал недействительным весь предмет-блюдо или жидкость.
     */
    public static final Codec<List<MobEffectInstance>> EFFECTS = Codec.either(MobEffectInstance.CODEC, Codec.PASSTHROUGH).listOf().xmap(
            list -> list.stream().flatMap(entry -> {
                if (entry.right().isPresent()) {
                    LOGGER.warn("[Kaleidoscope Cuisine] Пропущен нечитаемый эффект (возможно, мод удалён): {}", entry.right().get().getValue());
                }
                return entry.left().stream();
            }).toList(),
            list -> list.stream().map(effect -> Either.<MobEffectInstance, Dynamic<?>>left(effect)).toList());

    private LenientCodecs() {}
}
