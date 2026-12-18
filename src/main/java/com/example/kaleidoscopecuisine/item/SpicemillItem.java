package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.init.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Спецмол: работает как ванильный мешок (DataComponents.BUNDLE_CONTENTS), но принимает ТОЛЬКО предметы с тегом
 * #kaleidoscope_cuisine:spices. Курсор со специей + ПКМ по Спецмолу в инвентаре кладёт специю внутрь, ПКМ пустым курсором достаёт
 * верхнюю стопку. Спецмол на курсоре + двойной ПКМ по готовому блюду (как соус) приправляет его верхней специей. Предмет
 * ставится в мир 3D-блоком (SpicemillBlock): содержимое переходит блоку и возвращается при поломке.
 */
public class SpicemillItem extends BlockItem {
    /** Сколько специй (в штуках) помещается внутрь. */
    public static final int CAPACITY = 32;
    private static final int BAR_COLOR = 0xB5651D;
    private static final int FULL_BAR_COLOR = 0x55FF55;

    public SpicemillItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static BundleContents contentsOf(ItemStack mill) {
        return mill.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
    }

    public static int count(BundleContents contents) {
        int total = 0;
        for (ItemStack stack : contents.items()) {
            total += stack.getCount();
        }
        return total;
    }

    /** Кладёт специи из stack в список (одинаковые складываются), не больше свободного места; возвращает, сколько вошло. */
    public static int insert(List<ItemStack> items, ItemStack stack) {
        int amount = Math.min(CAPACITY - count(new BundleContents(List.copyOf(items))), stack.getCount());
        if (amount <= 0 || !SpiceHelper.isSpice(stack)) {
            return 0;
        }
        for (ItemStack existing : items) {
            if (ItemStack.isSameItemSameComponents(existing, stack)) {
                existing.grow(amount);
                stack.shrink(amount);
                return amount;
            }
        }
        items.add(0, stack.split(amount));
        return amount;
    }

    // ---------------------------------------------------------------- клики по инвентарю

    /** Спецмол на курсоре, ПКМ по слоту: блюдо приправляется (двойной ПКМ), специя из слота уходит внутрь, пустой слот получает верхнюю стопку. */
    @Override
    public boolean overrideStackedOnOther(ItemStack mill, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY || mill.getCount() != 1) {
            return false;
        }
        ItemStack inSlot = slot.getItem();
        if (SauceBottleItem.canSauce(inSlot)) { // готовое блюдо: приправляем или объясняем, почему нельзя
            return this.sprinkleFromSlot(mill, slot, player);
        }
        List<ItemStack> items = JarContents.copyOf(contentsOf(mill));
        boolean changed;
        if (inSlot.isEmpty()) {
            if (items.isEmpty()) {
                return false;
            }
            ItemStack removed = items.remove(0);
            ItemStack rest = slot.safeInsert(removed);
            insert(items, rest);
            player.playSound(ModSounds.SPICEMILL_SHAKE.get(), 0.6F, 1.0F);
            changed = true;
        } else if (SpiceHelper.isSpice(inSlot) && slot.mayPickup(player)) {
            int allowed = Math.min(CAPACITY - count(contentsOf(mill)), inSlot.getCount());
            ItemStack taken = allowed > 0 ? slot.safeTake(allowed, allowed, player) : ItemStack.EMPTY;
            if (taken.isEmpty()) {
                return true;
            }
            insert(items, taken);
            if (!taken.isEmpty()) {
                give(player, slot.safeInsert(taken));
            }
            player.playSound(ModSounds.SPICEMILL_SHAKE.get(), 0.6F, 1.2F);
            changed = true;
        } else {
            return false;
        }
        if (changed) {
            mill.set(DataComponents.BUNDLE_CONTENTS, JarContents.toContents(items));
        }
        return true;
    }

    /** Двойной ПКМ: первый клик «взводит» слот, второй приправляет одну порцию блюда верхней специей. */
    private boolean sprinkleFromSlot(ItemStack mill, Slot slot, Player player) {
        ItemStack dish = slot.getItem();
        if (SpiceHelper.topSpice(mill).isEmpty()) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(Component.translatable("message.kaleidoscope_cuisine.spicemill.empty"), true);
            }
            return true;
        }
        String problem = SpiceHelper.problem(dish, SpiceHelper.topSpice(mill));
        if (problem != null) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(Component.translatable(problem), true);
            }
            return true;
        }
        if (!SauceBottleItem.confirmArm(player, slot.index)) {
            return true;
        }
        ItemStack target = dish.getCount() > 1 ? slot.safeTake(1, 1, player) : dish;
        SpiceHelper.sprinkle(mill, target);
        if (target != dish) {
            give(player, target);
        } else {
            slot.setChanged();
        }
        player.playSound(ModSounds.SPICEMILL_GRIND.get(), 0.8F, 1.0F);
        return true;
    }

    /** Спецмол лежит в слоте: ПКМ специей на курсоре кладёт её внутрь, ПКМ пустым курсором достаёт верхнюю стопку. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack mill, ItemStack carried, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || mill.getCount() != 1 || !slot.allowModification(player)) {
            return false;
        }
        List<ItemStack> items = JarContents.copyOf(contentsOf(mill));
        if (carried.isEmpty()) {
            if (items.isEmpty()) {
                return false;
            }
            access.set(items.remove(0));
        } else if (insert(items, carried) <= 0) {
            return false;
        }
        player.playSound(ModSounds.SPICEMILL_SHAKE.get(), 0.6F, carried.isEmpty() ? 1.0F : 1.2F);
        mill.set(DataComponents.BUNDLE_CONTENTS, JarContents.toContents(items));
        return true;
    }

    private static void give(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    // ---------------------------------------------------------------- полоска и подсказки

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return count(contentsOf(stack)) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.min(1 + 12 * count(contentsOf(stack)) / CAPACITY, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return count(contentsOf(stack)) >= CAPACITY ? FULL_BAR_COLOR : BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BundleContents contents = contentsOf(stack);
        if (contents.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.spicemill.empty").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.spicemill.inside", count(contents), CAPACITY)
                    .withStyle(ChatFormatting.GRAY));
            for (ItemStack spice : contents.items()) {
                tooltip.add(Component.literal("• ").append(spice.getHoverName()).append(" ×" + spice.getCount())
                        .withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.spicemill.hint").withStyle(ChatFormatting.YELLOW));
    }
}
