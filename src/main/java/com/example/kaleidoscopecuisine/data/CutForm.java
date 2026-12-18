package com.example.kaleidoscopecuisine.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;
import java.util.Map;

/**
 * Форма нарезки: 6 стадий от крупной к мелкой, каждая следующая — следующий удар ножом.
 * 1 chunks (ломтики) -> 2 strips (бруски) -> 3 slices (слайсы) -> 4 julienne (соломка) -> 5 diced (кубики) -> 6 minced (крошка).
 * Отсутствие компонента = продукт целиком. Названия из прежних версий мода читаются и преобразуются (LEGACY).
 */
public enum CutForm implements StringRepresentable {
    CHUNKS("chunks"),
    STRIPS("strips"),
    SLICES("slices"),
    JULIENNE("julienne"),
    DICED("diced"),
    MINCED("minced");

    /** Миграция данных: названия форм из версий 0.4 - 0.6. */
    private static final Map<String, CutForm> LEGACY = Map.of(
            "batons", STRIPS, "dice", DICED,
            "cubed", CHUNKS, "sliced", SLICES, "shredded", JULIENNE, "paste", MINCED);

    public static final Codec<CutForm> CODEC = Codec.STRING.comapFlatMap(CutForm::parse, CutForm::getSerializedName);
    public static final StreamCodec<ByteBuf, CutForm> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[i], CutForm::ordinal);

    private final String name;

    CutForm(String name) {
        this.name = name;
    }

    /** Следующая, более мелкая форма; у последней (minced) — она же. */
    public CutForm next() {
        return values()[Math.min(ordinal() + 1, values().length - 1)];
    }

    public boolean isFinest() {
        return this == MINCED;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    private static DataResult<CutForm> parse(String value) {
        String key = value.toLowerCase(Locale.ROOT);
        for (CutForm form : values()) {
            if (form.name.equals(key)) {
                return DataResult.success(form);
            }
        }
        CutForm legacy = LEGACY.get(key);
        return legacy != null ? DataResult.success(legacy) : DataResult.error(() -> "Unknown cut form: " + value);
    }
}
