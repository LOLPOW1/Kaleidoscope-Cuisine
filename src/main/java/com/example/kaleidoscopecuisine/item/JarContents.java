package com.example.kaleidoscopecuisine.item;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

import java.util.ArrayList;
import java.util.List;

/**
 * Содержимое стеклянной банки в виде обычного списка предметов (хранится в DataComponents.BUNDLE_CONTENTS).
 * Ванильный BundleContents.Mutable ограничивает мешок по «весу» (1 / размер стопки), поэтому блюдо или еда со стопкой 1
 * занимали бы всю банку целиком. Банка же вмещает {@link GlassJarItem#CAPACITY} предмета независимо от размера стопки,
 * так что вставку и извлечение считаем здесь, а BundleContents используем только как хранилище.
 */
final class JarContents {
    private JarContents() {}

    /** Изменяемая копия содержимого, самый свежий предмет первым. */
    static List<ItemStack> copyOf(BundleContents contents) {
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack stack : contents.items()) {
            items.add(stack.copy());
        }
        return items;
    }

    static BundleContents toContents(List<ItemStack> items) {
        return new BundleContents(List.copyOf(items));
    }

    /** Сколько предметов внутри (в штуках). */
    static int count(List<ItemStack> items) {
        int total = 0;
        for (ItemStack stack : items) {
            total += stack.getCount();
        }
        return total;
    }

    /**
     * Перекладывает из stack в банку сколько войдёт (не больше свободных мест). Одинаковые предметы складываются в одну стопку.
     * stack уменьшается на вложенное; возвращает, сколько вложено.
     */
    static int insert(List<ItemStack> items, ItemStack stack) {
        int amount = Math.min(GlassJarItem.CAPACITY - count(items), stack.getCount());
        if (amount <= 0) {
            return 0;
        }
        int inserted = 0;
        for (ItemStack existing : items) {
            if (amount == 0) {
                break;
            }
            if (ItemStack.isSameItemSameComponents(existing, stack) && existing.getCount() < existing.getMaxStackSize()) {
                int moved = Math.min(amount, existing.getMaxStackSize() - existing.getCount());
                existing.grow(moved);
                stack.shrink(moved);
                amount -= moved;
                inserted += moved;
            }
        }
        if (amount > 0) {
            items.add(0, stack.split(amount));
            inserted += amount;
        }
        return inserted;
    }

    /** Достаёт верхнюю стопку; пустой банке возвращает пустой стек. */
    static ItemStack removeOne(List<ItemStack> items) {
        return items.isEmpty() ? ItemStack.EMPTY : items.remove(0);
    }
}
