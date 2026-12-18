package com.example.kaleidoscopecuisine.block;

import com.example.kaleidoscopecuisine.advancement.ModAdvancements;
import com.example.kaleidoscopecuisine.data.BreezeInfo;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModMenus;
import com.example.kaleidoscopecuisine.juice.BreezeRecipes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Окно разливного автомата «Бриз»: три входных слота (слева), нижний слот тары (стеклянная бутылка, палочка или вафельный
 * рожок), стрелка с пузырьками посередине и выходной слот справа. Рецепты и обработка: BreezeRecipes, JuicerBlockEntity.
 */
public class JuicerMenu extends AbstractContainerMenu {
    public static final int INPUT_SLOTS = BreezeRecipes.INPUT_SLOTS;
    public static final int CONTAINER_SLOT = BreezeRecipes.CONTAINER_SLOT;
    public static final int OUTPUT_SLOT = CONTAINER_SLOT + 1;
    public static final int TOPPING_SLOT = BreezeRecipes.TOPPING_SLOT;
    public static final int CONTAINER_SIZE = TOPPING_SLOT + 1;
    public static final int TOPPING_X = 50;
    public static final int TOPPING_Y = 75;
    public static final int WIDTH = 176;
    public static final int HEIGHT = 184;
    private static final int PLAYER_INV_Y = 102;

    private final Container container;
    private final ContainerData data;

    /** Клиентская сторона. */
    public JuicerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CONTAINER_SIZE), new SimpleContainerData(2));
    }

    /** Серверная сторона: слоты привязаны к контейнеру блока, прогресс синхронизируется через ContainerData. */
    public JuicerMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenus.JUICER.get(), id);
        checkContainerSize(container, CONTAINER_SIZE);
        this.container = container;
        this.data = data;
        container.startOpen(inventory.player);
        for (int row = 0; row < INPUT_SLOTS; row++) {
            this.addSlot(new Slot(container, row, 26, 17 + row * 18));
        }
        this.addSlot(new Slot(container, CONTAINER_SLOT, 26, 75) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return BreezeRecipes.isContainer(stack);
            }
        });
        this.addSlot(new Slot(container, OUTPUT_SLOT, 132, 40) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            /** Забрать мороженое с тремя шариками: достижение «Детская мечта». */
            @Override
            public void onTake(Player player, ItemStack stack) {
                BreezeInfo info = stack.get(ModComponents.BREEZE_INFO.get());
                if (info != null && info.kind() == BreezeInfo.Kind.ICE_CREAM && info.scoopCount() >= BreezeInfo.MAX_SCOOPS
                        && player instanceof ServerPlayer serverPlayer) {
                    ModAdvancements.award(serverPlayer, ModAdvancements.CHILDHOOD_DREAM);
                }
                super.onTake(player, stack);
            }
        });
        // слот начинки сбоку от слота тары: виден и доступен, только пока в таре лежит вафельный рожок
        this.addSlot(new Slot(container, TOPPING_SLOT, TOPPING_X, TOPPING_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return BreezeRecipes.isTopping(stack);
            }

            @Override
            public boolean isActive() {
                return BreezeRecipes.allowsTopping(container.getItem(CONTAINER_SLOT));
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, PLAYER_INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, PLAYER_INV_Y + 58));
        }
        this.addDataSlots(data);
    }

    /** Доля выполненной работы 0..1 (для стрелки и пузырьков). */
    public float progress() {
        int total = this.data.get(1);
        return total <= 0 ? 0.0F : Math.min(1.0F, this.data.get(0) / (float) total);
    }

    public boolean isWorking() {
        return this.data.get(1) > 0 && this.data.get(0) > 0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack moved = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            moved = stack.copy();
            if (index < CONTAINER_SIZE) {
                if (!this.moveItemStackTo(stack, CONTAINER_SIZE, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                // тара идёт в нижний слот, остальное во входные
                boolean placed = BreezeRecipes.isContainer(stack)
                        ? this.moveItemStackTo(stack, CONTAINER_SLOT, CONTAINER_SLOT + 1, false)
                        : this.moveItemStackTo(stack, 0, INPUT_SLOTS, false);
                if (!placed && BreezeRecipes.isTopping(stack) && this.slots.get(TOPPING_SLOT).isActive()) {
                    placed = this.moveItemStackTo(stack, TOPPING_SLOT, TOPPING_SLOT + 1, false);
                }
                if (!placed) {
                    return ItemStack.EMPTY;
                }
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return moved;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
    }
}
