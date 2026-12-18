package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.block.JuicerMenu;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;

/**
 * Окно разливного автомата «Бриз» (textures/gui/container/breeze.png). Фон содержит пустую стрелку и пузырьки; заполненные
 * спрайты лежат в той же текстуре справа (x = 176) и дорисовываются по мере работы: стрелка слева направо, пузырьки снизу вверх.
 */
public class JuicerScreen extends AbstractContainerScreen<JuicerMenu> {
    private static final ResourceLocation TEXTURE = KaleidoscopeCuisine.id("textures/gui/container/breeze.png");
    private static final ResourceLocation GHOST_CONTAINER = ResourceLocation.withDefaultNamespace("item/bowl");
    private static final ResourceLocation GHOST_TOPPING = ResourceLocation.withDefaultNamespace("item/sweet_berries");
    private static final float GHOST_ALPHA = 0.4F;
    private static final int ARROW_X = 64;
    private static final int ARROW_Y = 41;
    private static final int ARROW_W = 24;
    private static final int ARROW_H = 17;
    private static final int BUBBLES_X = 94;
    private static final int BUBBLES_Y = 26;
    private static final int BUBBLES_W = 12;
    private static final int BUBBLES_H = 29;

    public JuicerScreen(JuicerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = JuicerMenu.WIDTH;
        this.imageHeight = JuicerMenu.HEIGHT;
        this.inventoryLabelY = 92;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    /** Призрачная подсказка в пустом активном слоте: полупрозрачная иконка предмета из атласа (рисуется под предметами). */
    private void renderGhost(GuiGraphics graphics, int slotIndex, ResourceLocation icon) {
        Slot slot = this.menu.getSlot(slotIndex);
        if (slot.hasItem() || !slot.isActive()) {
            return;
        }
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(icon);
        RenderSystem.enableBlend();
        graphics.blit(this.leftPos + slot.x, this.topPos + slot.y, 0, 16, 16, sprite, 1.0F, 1.0F, 1.0F, GHOST_ALPHA);
        RenderSystem.disableBlend();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        if (this.menu.getSlot(JuicerMenu.TOPPING_SLOT).isActive()) {
            // рамка слота начинки рисуется, только пока он открыт (вафельный рожок в таре)
            graphics.blit(TEXTURE, this.leftPos + JuicerMenu.TOPPING_X - 1, this.topPos + JuicerMenu.TOPPING_Y - 1, 176, 47, 18, 18);
        }
        this.renderGhost(graphics, JuicerMenu.CONTAINER_SLOT, GHOST_CONTAINER);
        this.renderGhost(graphics, JuicerMenu.TOPPING_SLOT, GHOST_TOPPING);
        float progress = this.menu.progress();
        if (progress > 0.0F) {
            int arrow = Math.round(ARROW_W * progress);
            graphics.blit(TEXTURE, this.leftPos + ARROW_X, this.topPos + ARROW_Y, 176, 0, arrow, ARROW_H);
            int bubbles = Math.round(BUBBLES_H * progress);
            graphics.blit(TEXTURE, this.leftPos + BUBBLES_X, this.topPos + BUBBLES_Y + BUBBLES_H - bubbles,
                    176, ARROW_H + BUBBLES_H - bubbles, BUBBLES_W, bubbles);
        }
    }
}
