package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.branding.Brand;
import com.example.kaleidoscopecuisine.branding.BrandMenu;
import com.example.kaleidoscopecuisine.branding.BrandService;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.network.BrandActionPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Комиссия брендов в ванильном оформлении: фон и слоты берутся из текстуры контейнера (как у наковальни или станка),
 * верхняя часть растянута ванильными полосками, ниже стандартный блок инвентаря игрока.
 * Название, кнопки A (жирный) и A (подчёркнутый), мини-палитра справа, слот эмблемы и кнопки действий. Все предупреждения
 * и результаты действий показываются прямо в окне красным или зелёным текстом.
 */
public class BrandScreen extends AbstractContainerScreen<BrandMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int HEADER = 17;
    /** Высота ровной полоски фона перед блоком инвентаря в текстуре (v = 126). */
    private static final int PLAIN_STRIP = 13;
    private static final int PALETTE_X = 133;
    private static final int PALETTE_Y = 19;
    private static final int SWATCH = 8;
    private static final int SWATCH_STEP = 9;
    private static final int STATUS_Y = 98;

    private EditBox nameBox;
    private Button boldButton;
    private Button underlineButton;
    private Button primaryButton;
    /** Полупрозрачная рамка-подсказка в пустом слоте эмблемы. */
    private static final int GHOST_FRAME = 0x70FFFFFF;
    private static final int GHOST_FRAME_SOFT = 0x40FFFFFF;
    private Button emblemButton;
    private boolean bold;
    private boolean underlined;
    private int color = Brand.DEFAULT_COLOR;
    @Nullable
    private Component status;
    private boolean statusError;

    public BrandScreen(BrandMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = BrandMenu.UPPER_HEIGHT + 96;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = BrandMenu.UPPER_HEIGHT + 3;
    }

    @Override
    protected void init() {
        super.init();
        Brand brand = this.currentBrand();
        if (brand != null) {
            this.bold = brand.bold();
            this.underlined = brand.underlined();
            this.color = brand.color();
        }
        this.nameBox = new EditBox(this.font, this.leftPos + 8, this.topPos + 20, 84, 16,
                Component.translatable("gui.kaleidoscope_cuisine.brand.name"));
        this.nameBox.setMaxLength(CuisineConfig.BRAND_MAX_NAME_LENGTH.get());
        this.nameBox.setHint(Component.translatable("gui.kaleidoscope_cuisine.brand.name_hint").withStyle(ChatFormatting.DARK_GRAY));
        if (brand != null) {
            this.nameBox.setValue(brand.name());
        }
        this.addRenderableWidget(this.nameBox);

        this.boldButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> this.bold = !this.bold)
                .bounds(this.leftPos + 95, this.topPos + 20, 16, 16)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.kaleidoscope_cuisine.brand.bold")))
                .build());
        this.underlineButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> this.underlined = !this.underlined)
                .bounds(this.leftPos + 113, this.topPos + 20, 16, 16)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.kaleidoscope_cuisine.brand.underlined")))
                .build());

        this.primaryButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> this.act(
                this.currentBrand() == null ? BrandActionPayload.Action.CREATE : BrandActionPayload.Action.RENAME))
                .bounds(this.leftPos + 36, this.topPos + 58, 132, 18).build());
        this.emblemButton = this.addRenderableWidget(Button.builder(Component.translatable("gui.kaleidoscope_cuisine.brand.update_emblem"),
                b -> this.act(BrandActionPayload.Action.UPDATE_EMBLEM)).bounds(this.leftPos + 36, this.topPos + 78, 132, 18).build());
        this.updateWidgets();
    }

    @Nullable
    private Brand currentBrand() {
        return this.minecraft == null || this.minecraft.player == null ? null : ClientBrands.get(this.minecraft.player.getUUID());
    }

    /** Подписи кнопок зависят от того, есть ли уже бренд и от цен в конфиге. */
    private void updateWidgets() {
        boolean hasBrand = this.currentBrand() != null;
        this.emblemButton.visible = hasBrand;
        this.primaryButton.setMessage(hasBrand
                ? Component.translatable("gui.kaleidoscope_cuisine.brand.apply", CuisineConfig.BRAND_RENAME_COST.get())
                : Component.translatable("gui.kaleidoscope_cuisine.brand.create", CuisineConfig.BRAND_CREATE_COST.get()));
        this.boldButton.setMessage(Component.literal("A")
                .withStyle(this.bold ? ChatFormatting.GREEN : ChatFormatting.WHITE, ChatFormatting.BOLD));
        this.underlineButton.setMessage(Component.literal("A")
                .withStyle(this.underlined ? ChatFormatting.GREEN : ChatFormatting.WHITE, ChatFormatting.UNDERLINE));
    }

    // ---------------------------------------------------------------- действия и предупреждения внутри окна

    private void act(BrandActionPayload.Action action) {
        if (!this.validate(action)) {
            return;
        }
        this.status = null;
        PacketDistributor.sendToServer(new BrandActionPayload(action, this.nameBox.getValue(), this.bold, this.underlined, this.color));
    }

    /** Быстрая проверка до отправки (то же перепроверит сервер): мгновенное предупреждение без лишнего пакета. */
    private boolean validate(BrandActionPayload.Action action) {
        if (!this.menu.isCommissionerBound()) {
            return this.warn("no_commissioner");
        }
        boolean needName = action != BrandActionPayload.Action.UPDATE_EMBLEM;
        if (needName && this.nameBox.getValue().isBlank()) {
            return this.warn("name_empty");
        }
        boolean needEmblem = action != BrandActionPayload.Action.RENAME;
        if (needEmblem) {
            ItemStack emblem = this.menu.emblemStack();
            if (emblem.isEmpty()) {
                return this.warn("need_emblem");
            }
            if (!BrandService.isValidEmblem(emblem)) {
                return this.warn("bad_emblem");
            }
        }
        int cost = this.costOf(action);
        if (cost > 0 && this.emeralds() < cost) {
            this.setStatus(Component.translatable("message.kaleidoscope_cuisine.brand.need_emeralds", cost), true);
            return false;
        }
        return true;
    }

    private int costOf(BrandActionPayload.Action action) {
        Brand brand = this.currentBrand();
        return switch (action) {
            case CREATE -> CuisineConfig.BRAND_CREATE_COST.get();
            case RENAME -> brand != null && !this.nameBox.getValue().strip().equals(brand.name())
                    ? CuisineConfig.BRAND_RENAME_COST.get() : 0;
            case UPDATE_EMBLEM -> 0;
        };
    }

    private int emeralds() {
        if (this.minecraft == null || this.minecraft.player == null || this.minecraft.player.getAbilities().instabuild) {
            return Integer.MAX_VALUE;
        }
        int total = 0;
        Inventory inventory = this.minecraft.player.getInventory();
        for (ItemStack stack : inventory.items) {
            if (stack.is(Items.EMERALD)) {
                total += stack.getCount();
            }
        }
        for (ItemStack stack : inventory.offhand) {
            if (stack.is(Items.EMERALD)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private boolean warn(String key) {
        this.setStatus(Component.translatable("message.kaleidoscope_cuisine.brand." + key), true);
        return false;
    }

    private void setStatus(Component message, boolean error) {
        this.status = message;
        this.statusError = error;
    }

    /** Ответ сервера на действие (пакет BrandStatusPayload). */
    public void showServerStatus(String key, boolean error, int arg) {
        this.setStatus(Component.translatable("message.kaleidoscope_cuisine.brand." + key, arg), error);
    }

    // ---------------------------------------------------------------- отрисовка

    @Override
    protected void containerTick() {
        super.containerTick();
        this.updateWidgets();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        // ванильный фон: заголовок, ровные полоски и стандартный блок инвентаря игрока из текстуры сундука
        graphics.blit(TEXTURE, x, y, 0, 0, this.imageWidth, HEADER);
        for (int filled = HEADER; filled < BrandMenu.UPPER_HEIGHT; filled += PLAIN_STRIP) {
            graphics.blit(TEXTURE, x, y + filled, 0, 126, this.imageWidth, Math.min(PLAIN_STRIP, BrandMenu.UPPER_HEIGHT - filled));
        }
        graphics.blit(TEXTURE, x, y + BrandMenu.UPPER_HEIGHT, 0, 126, this.imageWidth, 96);
        // ванильная рамка слота эмблемы
        graphics.blit(TEXTURE, x + 8, y + 60, 7, 17, 18, 18);
        if (this.menu.emblemStack().isEmpty()) {
            // подсказка в пустом слоте эмблемы: бледная рамка с уголками, чтобы было видно, куда класть предмет эмблемы
            int slotX = x + 9;
            int slotY = y + 61;
            graphics.renderOutline(slotX + 1, slotY + 1, 14, 14, GHOST_FRAME);
            graphics.fill(slotX + 4, slotY + 4, slotX + 12, slotY + 5, GHOST_FRAME_SOFT);
            graphics.fill(slotX + 4, slotY + 11, slotX + 12, slotY + 12, GHOST_FRAME_SOFT);
        }
        // мини-палитра справа от поля ввода
        for (int i = 0; i < Brand.COLORS; i++) {
            int sx = x + PALETTE_X + (i % 4) * SWATCH_STEP;
            int sy = y + PALETTE_Y + (i / 4) * SWATCH_STEP;
            Integer rgb = ChatFormatting.getById(i).getColor();
            graphics.fill(sx - 1, sy - 1, sx + SWATCH + 1, sy + SWATCH + 1, i == this.color ? 0xFFFFFFFF : 0xFF373737);
            graphics.fill(sx, sy, sx + SWATCH, sy + SWATCH, 0xFF000000 | (rgb == null ? 0 : rgb));
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0x404040, false);
        String preview = this.nameBox.getValue().isEmpty() ? "…" : this.nameBox.getValue();
        graphics.drawString(this.font, Brand.styled(preview, this.bold, this.underlined, this.color), 8, 42, 0xFFFFFF, true);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 0x404040, false);
        // предупреждения и результаты: красным или зелёным прямо в окне; пока комиссар не привязан, предупреждение висит всегда
        Component message = this.status;
        boolean error = this.statusError;
        if (message == null && !this.menu.isCommissionerBound()) {
            message = Component.translatable("message.kaleidoscope_cuisine.brand.no_commissioner");
            error = true;
        }
        if (message != null) {
            int lineY = STATUS_Y;
            List<FormattedCharSequence> lines = this.font.split(message, this.imageWidth - 16);
            for (FormattedCharSequence line : lines.subList(0, Math.min(2, lines.size()))) {
                graphics.drawString(this.font, line, 8, lineY, error ? 0xCC2222 : 0x2A8A2A, false);
                lineY += 10;
            }
        }
    }

    @Override
    protected void slotClicked(@Nullable Slot slot, int slotId, int mouseButton, ClickType type) {
        // попытка положить в слот эмблемы неподходящий предмет: предупреждение в окне
        if (slot != null) {
            ItemStack moved = type == ClickType.QUICK_MOVE ? slot.getItem() : this.menu.getCarried();
            boolean toEmblem = type == ClickType.QUICK_MOVE ? slot.index != BrandMenu.EMBLEM_SLOT : slot.index == BrandMenu.EMBLEM_SLOT;
            if (toEmblem && !moved.isEmpty() && !BrandService.isValidEmblem(moved)) {
                this.warn("bad_emblem");
            }
        }
        super.slotClicked(slot, slotId, mouseButton, type);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < Brand.COLORS; i++) {
            int sx = this.leftPos + PALETTE_X + (i % 4) * SWATCH_STEP;
            int sy = this.topPos + PALETTE_Y + (i / 4) * SWATCH_STEP;
            if (mouseX >= sx && mouseX < sx + SWATCH && mouseY >= sy && mouseY < sy + SWATCH) {
                this.color = i;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // пока вводится название, клавиши (в том числе E) не должны закрывать окно
        if (this.nameBox.isFocused() && keyCode != 256) {
            return this.nameBox.keyPressed(keyCode, scanCode, modifiers) || this.nameBox.canConsumeInput();
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
