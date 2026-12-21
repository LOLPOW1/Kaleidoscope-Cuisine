package com.example.kaleidoscopecuisine.event;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModProfessions;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;

/**
 * Скупка шедевров через окно торговли комиссара (быстрой продажи по ПКМ больше нет). Блюда уникальны по компонентам
 * (состав, названия, модификаторы), поэтому готовая сделка не может лежать в списке заранее: при каждом открытии окна
 * комиссар получает сделку «одно блюдо-шедевр из инвентаря игрока -> 5 изумрудов» под первое найденное блюдо. Лимит: не
 * больше {@link #MAX_USES} продаж за окно в {@link #WINDOW_TICKS} тиков (8 минут) у каждого комиссара; остаток и начало
 * окна хранятся в постоянных данных (NBT) жителя, поэтому повторное открытие окна лимит не сбрасывает.
 */
@EventBusSubscriber(modid = KaleidoscopeCuisine.MODID)
public final class CommissionerEvents {
    public static final int PRICE = 5;
    public static final int MAX_USES = 3;
    public static final long WINDOW_TICKS = 9600L;

    private static final String KEY_USES = "kcuisine_masterwork_uses";
    private static final String KEY_START = "kcuisine_masterwork_window_start";

    /** Перед тем как ванильное взаимодействие откроет окно торговли, под игрока подбирается сделка на шедевр. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || !(event.getTarget() instanceof Villager villager) || !isCommissioner(villager)
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        refreshOffer(villager, player);
    }

    /** Сделка состоялась: уменьшаем остаток, при первой продаже запускаем окно в 8 минут и подбираем следующее блюдо. */
    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        if (!(event.getAbstractVillager() instanceof Villager villager) || !isCommissioner(villager) || !isBuyout(event.getMerchantOffer())
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag data = villager.getPersistentData();
        long now = villager.level().getGameTime();
        int remaining = remaining(villager, now);
        data.putInt(KEY_USES, Math.max(0, remaining - 1));
        if (data.getLong(KEY_START) <= 0L) {
            data.putLong(KEY_START, now); // окно начинается с первой проданной сделки
        }
        refreshOffer(villager, player);
        // окно торговли уже открыто: отправляем игроку обновлённый список
        player.sendMerchantOffers(player.containerMenu.containerId, villager.getOffers(), villager.getVillagerData().getLevel(),
                villager.getVillagerXp(), villager.showProgressBar(), villager.canRestock());
    }

    /** Заменяет сделку на шедевр в списке комиссара: убирает прежнюю и добавляет новую под первый шедевр в инвентаре игрока. */
    private static void refreshOffer(Villager villager, ServerPlayer player) {
        MerchantOffers offers = villager.getOffers();
        offers.removeIf(CommissionerEvents::isBuyout);
        ItemStack dish = firstMasterwork(player);
        if (dish.isEmpty()) {
            return;
        }
        int remaining = remaining(villager, villager.level().getGameTime());
        ItemCost cost = new ItemCost(dish.getItemHolder(), 1, DataComponentPredicate.allOf(dish.getComponents()), dish.copyWithCount(1));
        ItemStack payment = new ItemStack(Items.EMERALD, PRICE);
        // исчерпанный лимит показывается зачёркнутой сделкой; цена без наценок и скидок
              MerchantOffer offer = remaining > 0
                ? new MerchantOffer(cost, payment, remaining, 0, 0.0F)
                : new MerchantOffer(cost, payment, 1, 0, 0.0F);
        if (remaining <= 0) {
            offer.setToOutOfStock(); }
        }

    /** Остаток продаж в текущем окне; по истечении 9600 тиков с начала окна возвращается к {@link #MAX_USES}. */
    private static int remaining(Villager villager, long now) {
        CompoundTag data = villager.getPersistentData();
        long start = data.getLong(KEY_START);
        if (start > 0L && now - start >= WINDOW_TICKS) {
            data.putInt(KEY_USES, MAX_USES);
            data.putLong(KEY_START, 0L);
        }
        return data.contains(KEY_USES) ? Math.min(MAX_USES, data.getInt(KEY_USES)) : MAX_USES;
    }

    private static ItemStack firstMasterwork(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) {
            if (isMasterworkDish(stack)) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (isMasterworkDish(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean isMasterworkDish(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD) && stack.get(ModComponents.TECHNIQUE.get()) == Technique.MASTERPIECE;
    }

       /** Сделка скупки: цена требует блюдо ступени «Шедевр» (по компоненту мастерства в условии) за изумруды. */
    private static boolean isBuyout(MerchantOffer offer) {
        if (!offer.getResult().is(Items.EMERALD)) {
            return false;
        }
        return offer.getItemCostA().itemStack().get(ModComponents.TECHNIQUE.get()) == Technique.MASTERPIECE;
    }

    /** Комиссар ли это: профессия сравнивается по ключу реестра. */
    private static boolean isCommissioner(Villager villager) {
        var profession = villager.getVillagerData().getProfession();
        return profession == ModProfessions.COMMISSIONER.get()
                || ModProfessions.COMMISSIONER.getId().equals(BuiltInRegistries.VILLAGER_PROFESSION.getKey(profession));
    }

    private CommissionerEvents() {}
}
