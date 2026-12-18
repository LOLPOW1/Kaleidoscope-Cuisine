package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Звуки мода (файлы .ogg лежат в assets/kaleidoscope_cuisine/sounds, описание в sounds.json). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, KaleidoscopeCuisine.MODID);

    /** Помол специи на блюдо. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SPICEMILL_GRIND = register("spicemill.grind");
    /** Встряхивание: специя кладётся в Спецмол или достаётся из него. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SPICEMILL_SHAKE = register("spicemill.shake");
    public static final DeferredHolder<SoundEvent, SoundEvent> PORT_GRILL_OPEN = register("port_grill.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> PORT_GRILL_CLOSE = register("port_grill.close");
    /** Работа разливного автомата «Бриз». */
    public static final DeferredHolder<SoundEvent, SoundEvent> BREEZE_WORK = register("breeze.work");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(KaleidoscopeCuisine.id(name)));
    }

    private ModSounds() {}
}
