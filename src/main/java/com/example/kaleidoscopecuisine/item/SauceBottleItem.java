package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.cook.AdditiveBudget;
import com.example.kaleidoscopecuisine.cook.ChefSkill;
import com.example.kaleidoscopecuisine.data.SauceData;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.QualityUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import com.example.kaleidoscopecuisine.util.CookeryQualityHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Бутылка соуса (4 порции). Соус (до двух на блюдо) наносится на готовое блюдо в инвентаре двойным ПКМ: берёте бутылку курсором, первый ПКМ
 * по блюду «взводит» слот (подсвечивается на 1.5 с), второй ПКМ по тому же слоту выливает одну порцию: эффекты и
 * питательность соуса уходят в блюдо (LiquidFlavor), а в подсказке появляется «Приправлено: …».
 */
public class SauceBottleItem extends Item {
    /** Сколько тиков слот остаётся взведённым (1.5 секунды). */
    private static final int ARM_TICKS = 30;
    /** На одном блюде не больше двух соусов (любое сочетание). */
    public static final int MAX_SAUCES = 2;

    private record Arm(int slot, long time) {}

    // клиент и сервер обрабатывают один и тот же клик, у каждой стороны своё состояние «взведено»
    private static final Map<UUID, Arm> SERVER_ARMS = new HashMap<>();
    private static final Map<UUID, Arm> CLIENT_ARMS = new HashMap<>();

    private final boolean chef;

    /** chef = шефский соус (демиглас, бёр-монте): требует уровня 3; иначе овощной: уровень 2. */
    public SauceBottleItem(Properties properties, boolean chef) {
        super(properties);
        this.chef = chef;
    }

    /** Шефский соус (демиглас, бёр-монте): нужен уровень навыка 3, иначе овощной (уровень 2). */
    public boolean isChefSauce() {
        return this.chef;
    }

    /** Овощной соус называется по овощу, из которого сварен: «Овощной соус (Морковь)». */
    @Override
    public Component getName(ItemStack stack) {
        SauceData data = stack.get(ModComponents.SAUCE_DATA.get());
        if (data != null && !data.sources().isEmpty()) {
            return Component.translatable(this.getDescriptionId() + ".named", sourceNames(data));
        }
        return super.getName(stack);
    }

    private static Component sourceNames(SauceData data) {
        MutableComponent names = Component.empty();
        for (int i = 0; i < data.sources().size(); i++) {
            if (i > 0) {
                names.append(", ");
            }
            names.append(BuiltInRegistries.ITEM.get(data.sources().get(i)).getDescription());
        }
        return names;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        SauceData data = stack.get(ModComponents.SAUCE_DATA.get());
        if (data != null && !data.sources().isEmpty()) {
            tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.sauce.source", sourceNames(data))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (data != null) {
            tooltip.add(Component.translatable("tooltip.kaleidoscope_cuisine.sauce.uses", data.uses(), SauceData.USES_PER_BOTTLE)
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * Двойной ПКМ в инвентаре (общий для соусов и специй): первый клик по слоту «взводит» его на 1.5 секунды и возвращает
     * false, второй клик по тому же слоту в срок возвращает true и сбрасывает взвод.
     */
    public static boolean confirmArm(Player player, int slotIndex) {
        long now = player.level().getGameTime();
        Arm arm = arms(player).get(player.getUUID());
        if (arm == null || arm.slot() != slotIndex || now - arm.time() > ARM_TICKS) {
            arms(player).put(player.getUUID(), new Arm(slotIndex, now));
            player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.4F, 1.4F);
            return false;
        }
        arms(player).remove(player.getUUID());
        return true;
    }

    /** Индекс взведённого слота у этой стороны или -1 (для подсветки в окне инвентаря). */
    public static int armedSlot(Player player) {
        Arm arm = arms(player).get(player.getUUID());
        if (arm == null) {
            return -1;
        }
        if (player.level().getGameTime() - arm.time() > ARM_TICKS) {
            arms(player).remove(player.getUUID());
            return -1;
        }
        return arm.slot();
    }

    private static Map<UUID, Arm> arms(Player player) {
        return player.level().isClientSide ? CLIENT_ARMS : SERVER_ARMS;
    }

    /** Что можно приправить: готовое блюдо (наше или Kaleidoscope с качеством). */
    public static boolean canSauce(ItemStack dish) {
        return !dish.isEmpty() && dish.has(DataComponents.FOOD)
                && (dish.has(ModComponents.DISH_INFO.get()) || CookeryQualityHelper.hasQuality(dish));
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack sauce, Slot slot, ClickAction action, Player player) {
        ItemStack dish = slot.getItem();
        SauceData data = sauce.get(ModComponents.SAUCE_DATA.get());
        if (action != ClickAction.SECONDARY || data == null || data.uses() <= 0 || !canSauce(dish)) {
            return false;
        }
        boolean allowed = this.chef ? ChefSkill.canMakeChefSauces(player) : ChefSkill.canUseVegetableSauce(player);
        if (!allowed || saucesOf(dish).size() >= MAX_SAUCES) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(Component.translatable(allowed
                        ? "message.kaleidoscope_cuisine.sauce.limit" : "message.kaleidoscope_cuisine.sauce.locked"), true);
            }
            return true;
        }
        if (!confirmArm(player, slot.index)) {
            return true; // первый ПКМ: слот взведён
        }
        // второй ПКМ: вылить порцию
        ItemStack target = dish.getCount() > 1 ? slot.safeTake(1, 1, player) : dish;
        pour(target, data, BuiltInRegistries.ITEM.getKey(this));
        if (target != dish) {
            if (!player.getInventory().add(target)) {
                player.drop(target, false);
            }
        } else {
            slot.setChanged();
        }
        player.playSound(SoundEvents.BOTTLE_EMPTY, 0.8F, 1.1F);
        if (data.uses() - 1 <= 0) {
            player.containerMenu.setCarried(new ItemStack(Items.GLASS_BOTTLE));
        } else {
            sauce.set(ModComponents.SAUCE_DATA.get(), data.withUses(data.uses() - 1));
        }
        return true;
    }

    /** Эффект, питательность и насыщение порции соуса добавляются к добавке вкуса блюда; эффект тратит бюджет добавок (3 очка). */
    private static void pour(ItemStack dish, SauceData data, ResourceLocation sauceId) {
        AdditiveBudget.add(dish, AdditiveBudget.SAUCE, data.effects(), data.nutrition(), data.saturation(), 0.0F);
        List<ResourceLocation> sauces = new ArrayList<>(saucesOf(dish));
        sauces.add(sauceId);
        dish.set(ModComponents.SAUCED.get(), List.copyOf(sauces));
    }

    /** Соусы, которыми блюдо уже приправлено (пустой список, если нет). */
    public static List<ResourceLocation> saucesOf(ItemStack dish) {
        List<ResourceLocation> sauces = dish.get(ModComponents.SAUCED.get());
        return sauces == null ? List.of() : sauces;
    }
}
