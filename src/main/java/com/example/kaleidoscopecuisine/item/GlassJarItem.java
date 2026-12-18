package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.cook.CookMethod;
import com.example.kaleidoscopecuisine.init.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Стеклянная банка: ванильный мешок (BundleItem, содержимое в DataComponents.BUNDLE_CONTENTS), в который помещаются только
 * еда, нарезка и готовые блюда, не больше {@link #CAPACITY} штук. Управление то же, что у мешка: возьмите банку курсором и
 * кликните ПКМ по еде в инвентаре, чтобы упаковать её; ПКМ по пустому слоту достаёт последний предмет. Если банка лежит в слоте,
 * ПКМ с едой на курсоре кладёт её внутрь, а ПКМ пустым курсором достаёт предмет. Shift + ПКМ с упакованной банкой в руке
 * запечатывает её в банку консервов, которая начинает выдерживаться.
 */
public class GlassJarItem extends BundleItem {
    /** Сколько предметов помещается в банку (в штуках, а не по весу как у мешка). */
    public static final int CAPACITY = 4;
    private static final int BAR_COLOR = 0x6666FF;
    private static final int FULL_BAR_COLOR = 0x55FF55;

    public GlassJarItem(Properties properties) {
        super(properties);
    }

    // ---------------------------------------------------------------- клики по инвентарю (как у ванильного мешка)

    /** Банка на курсоре, ПКМ по слоту: еда из слота уходит в банку, из пустого слота достаётся последний предмет. */
    @Override
    public boolean overrideStackedOnOther(ItemStack jar, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) {
            return false;
        }
        BundleContents contents = contentsOf(jar);
        ItemStack inSlot = slot.getItem();
        if (inSlot.isEmpty() && contents.isEmpty()) {
            return false; // пустая банка и пустой слот: обычная раскладка предметов
        }
        ItemStack target = single(jar);
        List<ItemStack> items = JarContents.copyOf(contents);
        boolean changed = inSlot.isEmpty() ? takeOutInto(slot, items, player) : packFromSlot(slot, items, player);
        if (changed) {
            commit(jar, target, JarContents.toContents(items), player);
        }
        return true; // как у ванильного мешка: клик по предмету с мешком в руке не меняет их местами
    }

    /** Банка лежит в слоте: ПКМ едой на курсоре кладёт её внутрь, ПКМ пустым курсором достаёт предмет на курсор. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack jar, ItemStack carried, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || jar.getCount() != 1 || !slot.allowModification(player)) {
            return false;
        }
        List<ItemStack> items = JarContents.copyOf(contentsOf(jar));
        if (carried.isEmpty()) {
            ItemStack removed = JarContents.removeOne(items);
            if (removed.isEmpty()) {
                return false;
            }
            access.set(removed);
            player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        } else {
            if (!canPack(carried) || JarContents.insert(items, carried) <= 0) {
                return false;
            }
            player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        }
        jar.set(DataComponents.BUNDLE_CONTENTS, JarContents.toContents(items));
        return true;
    }

    private static boolean takeOutInto(Slot slot, List<ItemStack> items, Player player) {
        ItemStack removed = JarContents.removeOne(items);
        if (removed.isEmpty()) {
            return false;
        }
        ItemStack rest = slot.safeInsert(removed);
        JarContents.insert(items, rest); // не поместившееся в слот возвращается в банку
        player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        return true;
    }

    private static boolean packFromSlot(Slot slot, List<ItemStack> items, Player player) {
        ItemStack inSlot = slot.getItem();
        int allowed = Math.min(CAPACITY - JarContents.count(items), inSlot.getCount());
        if (!canPack(inSlot) || allowed <= 0 || !slot.mayPickup(player)) {
            return false;
        }
        ItemStack taken = slot.safeTake(allowed, allowed, player);
        if (taken.isEmpty()) {
            return false;
        }
        JarContents.insert(items, taken); // taken уменьшается на вложенное (в норме полностью)
        if (!taken.isEmpty()) {
            give(player, slot.safeInsert(taken)); // не вошло в банку: возвращаем в слот или игроку
        }
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        return true;
    }

    /** Из стопки пустых банок операция идёт над одной банкой, остальные остаются в стопке. */
    private static ItemStack single(ItemStack jar) {
        return jar.getCount() > 1 ? jar.copyWithCount(1) : jar;
    }

    private static void commit(ItemStack jar, ItemStack target, BundleContents contents, Player player) {
        target.set(DataComponents.BUNDLE_CONTENTS, contents);
        if (target != jar) {
            jar.shrink(1);
            give(player, target);
        }
    }

    private static void give(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** В банку идут только еда, нарезка и готовые блюда. */
    private static boolean canPack(ItemStack stack) {
        return CannedJarItem.canCan(stack);
    }

    public static BundleContents contentsOf(ItemStack jar) {
        return jar.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
    }

    /** Сколько предметов внутри (в штуках). */
    public static int count(BundleContents contents) {
        int total = 0;
        for (ItemStack stack : contents.items()) {
            total += stack.getCount();
        }
        return total;
    }

    /** Банка с одним уже упакованным предметом (результат крафта «банка + блюдо»); запечатывается Shift + ПКМ. */
    public static ItemStack packed(ItemStack food) {
        ItemStack jar = new ItemStack(ModItems.GLASS_JAR.get());
        jar.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(food.copyWithCount(1))));
        return jar;
    }

    // ---------------------------------------------------------------- запечатывание

    /** Shift + ПКМ с упакованной банкой: запечатывает её в банку консервов (выдержка начинается с этого момента). */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack jar = player.getItemInHand(hand);
        BundleContents contents = contentsOf(jar);
        if (!player.isShiftKeyDown() || contents.isEmpty()) {
            return InteractionResultHolder.pass(jar);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(jar); // содержимое и срок созревания считает сервер
        }
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack stack : contents.items()) {
            items.add(stack.copy());
        }
        ItemStack sealed = CannedJarItem.seal(items, new ItemStack(ModItems.GLASS_JAR.get()), CookMethod.CANNED, 1.0F, level, false);
        if (sealed.isEmpty()) {
            return InteractionResultHolder.pass(jar);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.8F, 1.1F);
        return InteractionResultHolder.consume(ItemUtils.createFilledResult(jar, player, sealed));
    }

    // ---------------------------------------------------------------- полоска и подсказки: заполненность по штукам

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
            tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.jar.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.jar.inside", count(contents), CAPACITY)
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.jar.hint").withStyle(ChatFormatting.YELLOW));
    }
}
