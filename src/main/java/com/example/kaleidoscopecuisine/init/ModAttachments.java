package com.example.kaleidoscopecuisine.init;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.mojang.serialization.Codec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, KaleidoscopeCuisine.MODID);

    /** Скрытый кулинарный опыт игрока; сохраняется и переживает смерть. */
    public static final Supplier<AttachmentType<Integer>> CHEF_XP = ATTACHMENTS.register("chef_xp",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    private ModAttachments() {}
}
