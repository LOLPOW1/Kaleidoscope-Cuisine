package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.branding.Brand;
import com.example.kaleidoscopecuisine.network.RenameItemPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Окно ввода названия блюда/сока. Закрытие без ввода = «пропустить».
 * Если на сервере есть хотя бы один бренд, в нижнем углу появляется галочка «Бренд»; когда она отмечена, открывается кнопка
 * выбора бренда (клик перебирает все бренды сервера по кругу), и выбранный бренд ставится на блюдо вместе с названием.
 */
public class NameItemScreen extends Screen {
    private final UUID token;
    private final String hint;
    private final int maxLength;
    private final List<Brand> brands = ClientBrands.all();
    private EditBox input;
    private Checkbox brandCheckbox;
    private Button brandButton;
    private boolean useBrand;
    /** Индекс выбранного бренда в списке; -1 = не выбран. */
    private int selected = -1;
    private boolean sent;

    public NameItemScreen(UUID token, String hint, int maxLength) {
        super(Component.translatable("gui.kaleidoscope_cuisine.name.title"));
        this.token = token;
        this.hint = hint;
        this.maxLength = maxLength;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;
        this.input = new EditBox(this.font, cx - 100, cy - 10, 200, 20,
                Component.translatable("gui.kaleidoscope_cuisine.name.field"));
        this.input.setMaxLength(this.maxLength);
        this.input.setValue(this.hint);
        this.addRenderableWidget(this.input);
        this.setInitialFocus(this.input);

        this.addRenderableWidget(Button.builder(Component.translatable("gui.kaleidoscope_cuisine.name.confirm"),
                b -> submit(this.input.getValue())).bounds(cx - 100, cy + 20, 98, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.kaleidoscope_cuisine.name.skip"),
                b -> submit("")).bounds(cx + 2, cy + 20, 98, 20).build());

        if (!this.brands.isEmpty()) {
            // галочка в нижнем углу окна; по умолчанию снята
            this.brandCheckbox = this.addRenderableWidget(Checkbox.builder(
                            Component.translatable("gui.kaleidoscope_cuisine.name.use_brand"), this.font)
                    .pos(cx - 100, cy + 48)
                    .selected(this.useBrand)
                    .onValueChange((box, checked) -> {
                        this.useBrand = checked;
                        if (!checked) {
                            this.selected = -1;
                        }
                        this.updateBrandButton();
                    })
                    .build());
            this.brandButton = this.addRenderableWidget(Button.builder(Component.empty(), b -> this.cycleBrand())
                    .bounds(cx - 36, cy + 44, 114, 20).build());
            this.updateBrandButton();
        }
    }

    /** Следующий бренд по кругу из всех зарегистрированных на сервере. */
    private void cycleBrand() {
        this.selected = (this.selected + 1) % this.brands.size();
        this.updateBrandButton();
    }

    private void updateBrandButton() {
        if (this.brandButton == null) {
            return;
        }
        this.brandButton.visible = this.useBrand;
        this.brandButton.setMessage(this.selected < 0
                ? Component.translatable("gui.kaleidoscope_cuisine.name.select_brand")
                : this.brands.get(this.selected).displayName());
    }

    private Optional<UUID> chosenBrand() {
        return this.useBrand && this.selected >= 0 ? Optional.of(this.brands.get(this.selected).owner()) : Optional.empty();
    }

    private void submit(String name) {
        send(name, chosenBrand());
        this.onClose();
    }

    private void send(String name, Optional<UUID> brand) {
        if (this.sent) {
            return;
        }
        this.sent = true;
        try {
            PacketDistributor.sendToServer(new RenameItemPayload(this.token, name, brand));
        } catch (Exception ignored) {
            // соединение уже закрыто
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 257 || keyCode == 335) { // Enter / Numpad Enter
            submit(this.input.getValue());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        send("", Optional.empty()); // закрыли без подтверждения: ни названия, ни бренда
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 35, 0xFFFFFF);
        if (this.useBrand && this.selected >= 0) {
            graphics.renderFakeItem(this.brands.get(this.selected).emblem(), this.width / 2 + 82, this.height / 2 + 46);
        }
    }
}
