package com.example.kaleidoscopecuisine.branding;

import com.example.kaleidoscopecuisine.block.CommissionerTableBlock;
import com.example.kaleidoscopecuisine.init.ModBlocks;
import com.example.kaleidoscopecuisine.init.ModMenus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Окно комиссии брендов: один слот эмблемы и инвентарь игрока (раскладка по образцу ванильных станков).
 * Привязан ли к столу комиссар, передаётся клиенту через DataSlot: окно показывает предупреждение само.
 * Действия приходят пакетом BrandActionPayload.
 */
public class BrandMenu extends AbstractContainerMenu {
    public static final int EMBLEM_SLOT = 0;
    /** Высота верхней части окна (под ней начинается ванильный блок инвентаря игрока). */
    public static final int UPPER_HEIGHT = 120;
    /** Как часто сервер перепроверяет привязку комиссара: раз в 5 секунд. */
    private static final int RECHECK_TICKS = 100;

    private final Container container = new SimpleContainer(1);
    private final ContainerLevelAccess access;
    private final DataSlot bound = DataSlot.standalone();
    private int ticks;

    /** Клиентская сторона. */
    public BrandMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL, false);
    }

    public BrandMenu(int id, Inventory inventory, ContainerLevelAccess access, boolean commissionerBound) {
        super(ModMenus.BRAND.get(), id);
        this.access = access;
        this.bound.set(commissionerBound ? 1 : 0);
        this.addDataSlot(this.bound);
        this.addSlot(new Slot(this.container, EMBLEM_SLOT, 9, 61) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return BrandService.isValidEmblem(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        // ванильный блок инвентаря игрока: слоты на 14 пикселей ниже его верха
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, UPPER_HEIGHT + 14 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, UPPER_HEIGHT + 72));
        }
    }

    public ItemStack emblemStack() {
        return this.container.getItem(EMBLEM_SLOT);
    }

    /** Привязан ли комиссар (значение синхронизируется клиенту раз в 5 секунд). */
    public boolean isCommissionerBound() {
        return this.bound.get() != 0;
    }

    /** Актуальная проверка на сервере: перед действием и для обновления значения у клиента. */
    public boolean checkBoundNow() {
        return this.access.evaluate((level, pos) -> level instanceof ServerLevel serverLevel
                && CommissionerTableBlock.hasBoundCommissioner(serverLevel, pos), false);
    }

    @Override
    public void broadcastChanges() {
        if (++this.ticks % RECHECK_TICKS == 0) {
            this.bound.set(this.checkBoundNow() ? 1 : 0);
        }
        super.broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == EMBLEM_SLOT) {
            if (!this.moveItemStackTo(stack, 1, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (BrandService.isValidEmblem(stack)) {
            if (!this.moveItemStackTo(stack, EMBLEM_SLOT, EMBLEM_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.COMMISSIONER_TABLE.get());
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((level, pos) -> this.clearContainer(player, this.container));
    }
}
