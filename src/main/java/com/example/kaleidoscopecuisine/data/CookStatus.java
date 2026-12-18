package com.example.kaleidoscopecuisine.data;

import com.example.kaleidoscopecuisine.cook.CookingModel;

import java.util.Locale;

/** Текстовый статус готовности. Именно он (а не проценты) виден клиенту. Строки — в lang: status.kaleidoscope_cuisine.<name>. */
public enum CookStatus {
    RAW(0xFFE6C84C),
    COOKED(0xFF4CD964),
    OVERCOOKED(0xFFE67E22),
    BURNT(0xFFB0B0B0);

    private final int color;

    CookStatus(int color) {
        this.color = color;
    }

    public int color() {
        return color;
    }

    public String key() {
        return "status.kaleidoscope_cuisine." + name().toLowerCase(Locale.ROOT);
    }

    public static CookStatus fromStage(int stage) {
        return switch (stage) {
            case CookingModel.STAGE_PERFECT -> COOKED;
            case CookingModel.STAGE_OVER -> OVERCOOKED;
            case CookingModel.STAGE_BURNT -> BURNT;
            default -> RAW;
        };
    }

    public static CookStatus fromProgress(float progress) {
        return fromStage(CookingModel.stage(progress));
    }

    public static CookStatus byOrdinal(int ordinal) {
        CookStatus[] values = values();
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }
}
