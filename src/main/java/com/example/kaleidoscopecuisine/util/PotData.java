package com.example.kaleidoscopecuisine.util;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Данные нашей системы готовки, добавляемые миксином к PotBlockEntity (вок Kaleidoscope).
 * Клиенту доступны ступень готовности, готовность каждого ингредиента в процентах (для индикаторов у прицела) и цвета слоёв жидкости.
 */
public interface PotData {
    /** Готовность ингредиента в слоте в процентах шкалы CookingModel (0 при простое); синхронизируется клиенту для индикаторов. */
    int kcuisine$getSlotProgress(int slot);

    /** Ступень готовности (CookingModel.STAGE_*). Синхронизируется клиенту. */
    int kcuisine$getStage();

    /** Идёт готовка по нашей системе (статус COOKING). */
    boolean kcuisine$isCooking();

    /** Слои жидкости снизу вверх (для рендера; color == 0 — клиент определяет цвет сам). */
    java.util.List<com.example.kaleidoscopecuisine.cook.LiquidEntry> kcuisine$getLiquids();

    /** Аварийная очистка сгоревшего вока (Shift + пустая рука): сброс всего состояния и уголь. true = сделано. */
    boolean kcuisine$clearBurnt(Level level, Player player);

    /** На воке лежит крышка (томление): блок стал «Покрытым воком». */
    boolean kcuisine$hasLid();

    /** Крышка томления как предмет (пустой стек, если вок без крышки); используется, когда игрок ломает покрытый вок. */
    ItemStack kcuisine$takeLid();

    /**
     * Клик по воку, когда крышка нужна: положить крышку Kaleidoscope (в руке) на вок с водой (блок становится покрытым воком) или снять её (ПКМ пустой рукой).
     * Пока крышка лежит, остальные действия с воком недоступны. true = клик обработан.
     */
    boolean kcuisine$useLid(Level level, Player player, ItemStack stack);

    /** Магматический крем или огненный порошок раскаляют горячий вок. true = предмет использован (или клик поглощён). */
    boolean kcuisine$tryFuel(Level level, Player player, ItemStack stack);

    /**
     * Подача блюда: если в воке есть блюдо (готовится, готово или подгорело) и в руке тара (миска или тара блюда), клик
     * всегда обслуживается здесь: блюдо забирается, а при невозможности (рано, не хватает тары) остаётся на месте. Клик
     * тарой никогда не доходит до добавления ингредиента, масла или проверки жидкостей. true = клик обработан.
     */
    boolean kcuisine$tryPlate(Level level, Player player, ItemStack stack);

    /** Состояние готовки соуса (бёр-монте или овощной) для HUD или null, если в воке сейчас не соус. */
    @org.jetbrains.annotations.Nullable
    SauceHud kcuisine$getSauceHud();

    /** Налить жидкость из предмета в руке. true = клик обработан. */
    boolean kcuisine$pourLiquid(Level level, Player player, ItemStack stack);
}
