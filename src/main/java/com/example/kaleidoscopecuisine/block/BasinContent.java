package com.example.kaleidoscopecuisine.block;

import net.minecraft.util.StringRepresentable;

/** Чем заполнены слои Таза: пусто, вода, сок или жир (от этого зависит цвет жидкости). */
public enum BasinContent implements StringRepresentable {
    NONE("none"), WATER("water"), JUICE("juice"), FAT("fat");

    private final String name;

    BasinContent(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
