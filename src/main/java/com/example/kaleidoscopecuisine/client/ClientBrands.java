package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.branding.Brand;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Копия реестра брендов сервера на клиенте (приходит пакетом BrandSyncPayload): подсказки и выбор бренда при именовании. */
public final class ClientBrands {
    private static final Map<UUID, Brand> BRANDS = new HashMap<>();

    public static void apply(boolean full, List<Brand> brands) {
        if (full) {
            BRANDS.clear();
        }
        for (Brand brand : brands) {
            BRANDS.put(brand.owner(), brand);
        }
    }

    @Nullable
    public static Brand get(UUID owner) {
        return BRANDS.get(owner);
    }

    /** Все бренды сервера по алфавиту (для выбора в окне названия). */
    public static List<Brand> all() {
        return BRANDS.values().stream()
                .sorted(Comparator.comparing(brand -> brand.name().toLowerCase(Locale.ROOT)))
                .toList();
    }

    public static void clear() {
        BRANDS.clear();
    }

    private ClientBrands() {}
}
