package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.LiquidData;
import com.example.kaleidoscopecuisine.util.SafeNbt;
import com.mojang.serialization.DataResult;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Один слой жидкости в воке. color нужен клиенту для рендера слоёв. custom — свойства, снятые в момент налива и хранимые
 * в слое простыми тегами: так слой читается без обращения к реестрам и data map других модов (кроме простой воды, которая
 * восстанавливается по ключу).
 */
public record LiquidEntry(LiquidKind kind, ResourceLocation key, int color, @Nullable LiquidData custom) {
    public LiquidEntry(LiquidKind kind, ResourceLocation key, int color) {
        this(kind, key, color, null);
    }

    public boolean isFat() {
        return kind == LiquidKind.FAT;
    }

    /**
     * Слой из жидкости; цвет 0 = клиент определит его сам (сок), иначе непрозрачный цвет из данных. Свойства (цвет, слои,
     * нагрев, питательность, эффекты) снимаются в момент налива и хранятся в слое примитивами, поэтому после перезагрузки
     * мира они не зависят от реестров и data map других модов; без них остаётся только простая вода (она восстановима всегда).
     */
    public static LiquidEntry of(Liquid liquid) {
        boolean store = liquid.storesData() || liquid.kind() != LiquidKind.WATER;
        return new LiquidEntry(liquid.kind(), liquid.key(), liquid.data().color() == 0 ? 0 : 0xFF000000 | liquid.data().color(),
                store ? liquid.data() : null);
    }

    /**
     * Запись в NBT: вид, ключ, цвет и (если есть) свойства в виде простых тегов (числа и строки id эффектов), без
     * ItemStack и кодеков предметов.
     */
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Kind", kind.name());
        tag.putString("Key", key.toString());
        tag.putInt("Color", color);
        if (custom != null) {
            CompoundTag data = new CompoundTag();
            data.putInt("Color", custom.color());
            data.putInt("Layers", custom.layers());
            data.putFloat("Heat", custom.heat());
            data.putInt("Nutrition", custom.nutrition());
            data.putFloat("Saturation", custom.saturation());
            ListTag effects = saveEffects(custom.effects());
            data.put("Effects", effects);
            ListTag sources = new ListTag();
            custom.sources().forEach(source -> sources.add(StringTag.valueOf(source.toString())));
            data.put("Sources", sources);
            tag.put("Data", data);
        }
        return tag;
    }

    /**
     * Чтение слоя. Никогда не бросает исключений: битый слой или слой с неизвестным видом даёт null (его пропускают), а
     * эффект пропавшего мода просто выпадает из списка с предупреждением в логе.
     */
    @Nullable
    public static LiquidEntry load(CompoundTag tag) {
        try {
            ResourceLocation key = ResourceLocation.tryParse(tag.getString("Key"));
            if (key == null) {
                return null;
            }
            LiquidData custom = tag.contains("Data", Tag.TAG_COMPOUND) ? loadData(tag.getCompound("Data")) : null;
            return new LiquidEntry(LiquidKind.valueOf(tag.getString("Kind")), key, tag.getInt("Color"), custom);
        } catch (RuntimeException e) {
            SafeNbt.warn("Слой жидкости пропущен: {}", e.toString());
            return null;
        }
    }

    @Nullable
    private static LiquidData loadData(CompoundTag data) {
        if (!data.contains("Effects", Tag.TAG_LIST)) {
            // старый формат (кодек LiquidData): читается мягко, при ошибке свойства восстановятся по ключу
            DataResult<LiquidData> parsed = LiquidData.CODEC.parse(NbtOps.INSTANCE, data);
            return parsed.result().orElse(null);
        }
        List<MobEffectInstance> effects = loadEffects(data.getList("Effects", Tag.TAG_COMPOUND));
        List<ResourceLocation> sources = new ArrayList<>();
        for (Tag raw : data.getList("Sources", Tag.TAG_STRING)) {
            ResourceLocation source = ResourceLocation.tryParse(raw.getAsString());
            if (source != null) {
                sources.add(source);
            }
        }
        return new LiquidData(data.getInt("Color"), Math.max(1, data.getInt("Layers")), data.getFloat("Heat"), data.getInt("Nutrition"),
                data.getFloat("Saturation"), List.copyOf(effects), List.copyOf(sources));
    }

    /** Эффекты простыми тегами: id, длительность, уровень и флаги (без кодеков и ItemStack). */
    public static ListTag saveEffects(List<MobEffectInstance> effects) {
        ListTag list = new ListTag();
        for (MobEffectInstance effect : effects) {
            effect.getEffect().unwrapKey().ifPresent(effectKey -> {
                CompoundTag e = new CompoundTag();
                e.putString("Id", effectKey.location().toString());
                e.putInt("Duration", effect.getDuration());
                e.putInt("Amplifier", effect.getAmplifier());
                e.putBoolean("Ambient", effect.isAmbient());
                e.putBoolean("Visible", effect.isVisible());
                e.putBoolean("ShowIcon", effect.showIcon());
                list.add(e);
            });
        }
        return list;
    }

    /** Чтение эффектов: эффект пропавшего мода выпадает из списка с предупреждением в логе. */
    public static List<MobEffectInstance> loadEffects(ListTag list) {
        List<MobEffectInstance> effects = new ArrayList<>();
        for (Tag raw : list) {
            CompoundTag e = (CompoundTag) raw;
            ResourceLocation id = ResourceLocation.tryParse(e.getString("Id"));
            Optional<Holder.Reference<MobEffect>> effect = id == null ? Optional.empty() : BuiltInRegistries.MOB_EFFECT.getHolder(id);
            if (effect.isEmpty()) {
                SafeNbt.warn("Эффект {} не найден (мод удалён?), он пропущен", e.getString("Id"));
                continue;
            }
            effects.add(new MobEffectInstance(effect.get(), e.getInt("Duration"), e.getInt("Amplifier"), e.getBoolean("Ambient"),
                    e.getBoolean("Visible"), e.getBoolean("ShowIcon")));
        }
        return effects;
    }
}
