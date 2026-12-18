package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.block.FieldCauldronBlockEntity;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.util.PotData;
import com.example.kaleidoscopecuisine.util.SauceHud;
import com.example.kaleidoscopecuisine.util.StockpotData;
import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IPot;
import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IStockpot;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * Боковая панель у левого края экрана, когда игрок смотрит на вок Kaleidoscope или горшок для варки (в горшке только при снятой крышке):
 * для каждого ингредиента его иконка и индикатор готовности (по умолчанию радиальный круг {@link RadialProgress}, в режиме повышенной
 * сложности циферблат со стрелкой {@link CookingDial}), без текста.
 * Готовность слотов приходит с сервера целыми процентами шкалы CookingModel.
 */
public final class PotHud {
    /** Не больше 4 ингредиентов в столбце: пятый начинает новый столбец справа. */
    private static final int ROWS_PER_COLUMN = 4;
    /** Размер радиального круга (диаметр 10) и циферблата со стрелкой (12). */
    private static final int RADIAL_SIZE = 10;
    private static final int DIAL_SIZE = 12;
    /** Иконка ингредиента рисуется в масштабе 0.75: 16 x 16 -> 12 x 12, под стать компактному кругу. */
    private static final float ICON_SCALE = 0.75F;
    private static final int ICON_SIZE = 12;
    private static final int ICON_GAP = 2;
    /** Ячейка ингредиента: иконка 12 + зазор 2 + круг 10 + поле 4 до следующего столбца = 28 пикселей. */
    private static final int CELL_WIDTH = 28;
    private static final int CELL_HEIGHT = 16;
    /** Вся панель в 1.2 раза крупнее для читаемости. */
    private static final float HUD_SCALE = 1.2F;
    private static final int LEFT_MARGIN = 6;

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui) {
            return;
        }
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockEntity be = mc.level.getBlockEntity(hit.getBlockPos());
        List<ItemStack> inputs;
        IntUnaryOperator progressOf;
        boolean burnt;
        if (be instanceof PotBlockEntity pot && be instanceof PotData data) {
            SauceHud sauce = data.kcuisine$getSauceHud();
            if (sauce != null) {
                renderSauce(g, mc, sauce); // соус: иконка готового соуса и кольцо по верным помешиваниям
                return;
            }
            burnt = pot.getStatus() == IPot.BURNT;
            if (!burnt && !data.kcuisine$isCooking()) {
                return;
            }
            inputs = pot.getInputs();
            progressOf = data::kcuisine$getSlotProgress;
        } else if (be instanceof StockpotBlockEntity stockpot && be instanceof StockpotData data) {
            // в горшке готовность видна, только когда снята крышка
            if (stockpot.hasLid()) {
                return;
            }
            burnt = data.kcuisine$isBurnt();
            if (!burnt && !(stockpot.getStatus() == IStockpot.COOKING && data.kcuisine$isCooking())) {
                return;
            }
            inputs = stockpot.getInputs();
            progressOf = data::kcuisine$getSlotProgress;
        } else if (be instanceof FieldCauldronBlockEntity cauldron) {
            if (!cauldron.isCooking()) {
                return;
            }
            burnt = false;
            inputs = cauldron.getInputs();
            progressOf = cauldron::slotPercent;
        } else {
            return;
        }
        render(g, mc, delta, inputs, progressOf, burnt);
    }

    /**
     * Сетка у левого края экрана: ячейка ингредиента (иконка со счётчиком и индикатор готовности) имеет фиксированный размер,
     * столбцы по 4 строки, пятый ингредиент уходит в новый столбец справа. Для ингредиента с номером index (0..8):
     * col = index / 4, row = index % 4, x = startX + col * CELL_WIDTH, y = startY + row * CELL_HEIGHT. Индикатор: радиальный
     * круг (по умолчанию) или циферблат со стрелкой (config moreDifficultCookProgressBar).
     */
    private static void render(GuiGraphics g, Minecraft mc, DeltaTracker delta, List<ItemStack> inputs,
                               IntUnaryOperator progressOf, boolean burnt) {
        int count = 0;
        for (ItemStack stack : inputs) {
            if (!stack.isEmpty()) {
                count++;
            }
        }
        if (count == 0) {
            return;
        }
        boolean dial = CuisineConfig.MORE_DIFFICULT_COOK_PROGRESS_BAR.get();
        float time = mc.level.getGameTime() + delta.getGameTimeDeltaPartialTick(false);
        int rows = Math.min(count, ROWS_PER_COLUMN);
        int startX = 0;
        int startY = 0;
        float top = g.guiHeight() / 2.0F - rows * CELL_HEIGHT * HUD_SCALE / 2.0F;
        g.pose().pushPose();
        g.pose().translate(LEFT_MARGIN, top, 0.0F);
        g.pose().scale(HUD_SCALE, HUD_SCALE, 1.0F);
        int index = 0;
        for (int slot = 0; slot < inputs.size(); slot++) {
            ItemStack stack = inputs.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int col = index / ROWS_PER_COLUMN;
            int row = index % ROWS_PER_COLUMN;
            int drawX = startX + col * CELL_WIDTH;
            int drawY = startY + row * CELL_HEIGHT;
            g.pose().pushPose();
            g.pose().translate(drawX, drawY, 0.0F);
            g.pose().scale(ICON_SCALE, ICON_SCALE, 1.0F);
            g.renderItem(stack, 0, 0);
            g.renderItemDecorations(mc.font, stack, 0, 0); // счётчик предметов, если их больше одного
            g.pose().popPose();
            int progress = progressOf.applyAsInt(slot);
            int indicatorX = drawX + ICON_SIZE + ICON_GAP;
            if (dial) {
                CookingDial.draw(g, indicatorX, drawY + (ICON_SIZE - DIAL_SIZE) / 2, DIAL_SIZE, progress, burnt, time);
            } else {
                RadialProgress.draw(g, indicatorX, drawY + (ICON_SIZE - RADIAL_SIZE) / 2, RADIAL_SIZE, progress, burnt);
            }
            index++;
        }
        g.pose().popPose();
    }

    /**
     * Соус (бёр-монте, овощной): вместо сырых ингредиентов показывается целевой соус, а кольцо растёт только от верно
     * выдержанных помешиваний; порча (простой, ранние удары, ожидание сбора) темнит кольцо до чёрного.
     */
    private static void renderSauce(GuiGraphics g, Minecraft mc, SauceHud sauce) {
        float top = g.guiHeight() / 2.0F - CELL_HEIGHT * HUD_SCALE / 2.0F;
        g.pose().pushPose();
        g.pose().translate(LEFT_MARGIN, top, 0.0F);
        g.pose().scale(HUD_SCALE, HUD_SCALE, 1.0F);
        g.pose().pushPose();
        g.pose().scale(ICON_SCALE, ICON_SCALE, 1.0F);
        g.renderItem(sauce.icon(), 0, 0);
        g.pose().popPose();
        RadialProgress.drawSauce(g, ICON_SIZE + ICON_GAP, (ICON_SIZE - RADIAL_SIZE) / 2, RADIAL_SIZE,
                sauce.stirFraction(), sauce.spoil(), sauce.ready(), sauce.resting(), sauce.flash());
        g.pose().popPose();
    }

    private PotHud() {}
}
