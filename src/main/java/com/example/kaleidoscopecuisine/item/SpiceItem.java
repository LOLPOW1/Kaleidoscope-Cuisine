package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.data.SpiceType;
import net.minecraft.world.item.Item;

/** Специя для Спецмола: один предмет на вид (соль, перец, паприка...). Сама по себе не еда; рецептов пока нет. */
public class SpiceItem extends Item {
    private final SpiceType type;

    public SpiceItem(Properties properties, SpiceType type) {
        super(properties);
        this.type = type;
    }

    public SpiceType getType() {
        return this.type;
    }
}
