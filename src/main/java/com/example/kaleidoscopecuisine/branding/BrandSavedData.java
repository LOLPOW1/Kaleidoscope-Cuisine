package com.example.kaleidoscopecuisine.branding;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Все бренды сервера (по одному на игрока). Хранится в мире, переживает перезапуски. */
public class BrandSavedData extends SavedData {
    private static final String NAME = "kaleidoscope_cuisine_brands";

    private final Map<UUID, Brand> brands = new LinkedHashMap<>();

    public static BrandSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(BrandSavedData::new, BrandSavedData::load, null), NAME);
    }

    private static BrandSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        BrandSavedData data = new BrandSavedData();
        for (Tag element : tag.getList("brands", Tag.TAG_COMPOUND)) {
            Brand.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), element)
                    .result().ifPresent(brand -> data.brands.put(brand.owner(), brand));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Brand brand : this.brands.values()) {
            Brand.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), brand)
                    .result().ifPresent(list::add);
        }
        tag.put("brands", list);
        return tag;
    }

    public Optional<Brand> byOwner(UUID owner) {
        return Optional.ofNullable(this.brands.get(owner));
    }

    public Collection<Brand> all() {
        return List.copyOf(new ArrayList<>(this.brands.values()));
    }

    /** Занято ли название другим игроком (без учёта регистра). */
    public boolean nameTaken(String name, UUID except) {
        return this.brands.values().stream()
                .anyMatch(b -> !b.owner().equals(except) && b.name().equalsIgnoreCase(name));
    }

    /** Удаляет бренд владельца; true, если он был. */
    public boolean remove(UUID owner) {
        boolean removed = this.brands.remove(owner) != null;
        if (removed) {
            this.setDirty();
        }
        return removed;
    }

    public void put(Brand brand) {
        this.brands.put(brand.owner(), brand);
        this.setDirty();
    }
}
