package com.example.kaleidoscopecuisine.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

/** Рисует иконку эмблемы (предмет или баннер с узором) рядом с названием бренда. */
public class BrandClientTooltip implements ClientTooltipComponent {
    private static final int ICON = 16;
    private static final int GAP = 4;

    private final BrandTooltipData data;

    public BrandClientTooltip(BrandTooltipData data) {
        this.data = data;
    }

    @Override
    public int getHeight() {
        return ICON + 2;
    }

    @Override
    public int getWidth(Font font) {
        return ICON + GAP + font.width(this.data.name());
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        graphics.renderFakeItem(this.data.icon(), x, y + 1);
        graphics.drawString(font, this.data.name(), x + ICON + GAP, y + 1 + (ICON - font.lineHeight) / 2, 0xFFFFFF);
    }
}
