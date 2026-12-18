package com.example.kaleidoscopecuisine.mixin.client;

import com.example.kaleidoscopecuisine.client.HerbGarnish;
import com.example.kaleidoscopecuisine.client.IngredientColors;
import com.example.kaleidoscopecuisine.cook.CookingModel;
import com.example.kaleidoscopecuisine.cook.LiquidEntry;
import com.example.kaleidoscopecuisine.data.DishInfo;
import com.example.kaleidoscopecuisine.data.LiquidData;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.util.StockpotData;
import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IStockpot;
import com.github.ysbbbbbb.kaleidoscopecookery.api.client.render.ISoupBaseRender;
import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.StockpotBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.client.render.block.StockpotBlockEntityRender;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModSoupBases;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.ArrayList;
import java.util.List;

/**
 * Вода в горшке для варки: уровень падает слоями по мере выкипания (оригинал рисует фиксированную высоту),
 * поверхность окрашена налитыми жидкостями (мёд, соки, молоко) и цветом продуктов (единый конвейер IngredientColors) тем сильнее, чем дольше варка.
 * Готовое своё блюдо тонируется по составу из DishInfo, сгоревшее темнеет. Всё это видно только при снятой крышке:
 * оригинальный рендер при закрытой крышке не рисует ничего.
 */
@Mixin(StockpotBlockEntityRender.class)
public abstract class StockpotBlockEntityRenderMixin {
    @Unique private static final ResourceLocation WATER_STILL = ResourceLocation.withDefaultNamespace("block/water_still");
    @Unique private static final float MIN_HEIGHT = 0.065F;
    @Unique private static final float FULL_HEIGHT = 0.38F;
    /** Слой тонировки чуть выше поверхности оригинальной жидкости (z-fighting). */
    @Unique private static final float OVERLAY_LIFT = 0.003F;
    @Unique private static final int OVERLAY_ALPHA = 175;
    /** Оборот ингредиентов в вихре, мс: суп вращается быстрее, густое варенье медленнее. */
    @Unique private static final double SOUP_REVOLUTION_MS = 9000.0D;
    @Unique private static final double JAM_REVOLUTION_MS = 27000.0D;

    /** Высота жидкости при варке зависит от оставшихся слоёв воды. */
    @ModifyArgs(method = "render",
            at = @At(value = "INVOKE",
                    target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/api/client/render/ISoupBaseRender;renderWhenCooking"))
    private void kcuisine$waterLevel(Args args) {
        if (args.get(0) instanceof StockpotData data) {
            args.set(7, levelHeight(data));
        }
    }

    /**
     * До старта варки оригинал вызывает ДРУГОЙ метод (renderWhenPutIngredient) и всегда рисует полную высоту, как у ведра.
     * Налитое бутылками воды должно быть видно ровно по слоям, поэтому высоту подменяем и здесь.
     */
    @ModifyArgs(method = "render",
            at = @At(value = "INVOKE",
                    target = "Lcom/github/ysbbbbbb/kaleidoscopecookery/api/client/render/ISoupBaseRender;renderWhenPutIngredient"))
    private void kcuisine$fillLevel(Args args) {
        if (args.get(0) instanceof StockpotData data) {
            args.set(6, levelHeight(data));
        }
    }

    /**
     * Вихрь в горшке: ингредиенты плавно вращаются по орбите вокруг центра (в супе быстрее, в варенье медленнее и вязче).
     * Идёт только пока варится; вращение оборачивает отрисовку ингредиентов оригинала (push/pop матрицы).
     */
    @Inject(method = "renderItems", at = @At("HEAD"))
    private void kcuisine$whirlStart(StockpotBlockEntity stockpot, PoseStack poseStack, MultiBufferSource buffer,
                                     int light, int overlay, boolean finished, CallbackInfo ci) {
        poseStack.pushPose();
        if (!(stockpot instanceof StockpotData data) || stockpot.getStatus() != IStockpot.COOKING || finished) {
            return;
        }
        double revolutionMs = data.kcuisine$isJam() ? JAM_REVOLUTION_MS : SOUP_REVOLUTION_MS;
        float angle = (float) ((System.currentTimeMillis() % (long) revolutionMs) / revolutionMs * 360.0D);
        poseStack.translate(0.5D, 0.0D, 0.5D);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(angle));
        poseStack.translate(-0.5D, 0.0D, -0.5D);
    }

    @Inject(method = "renderItems", at = @At("RETURN"))
    private void kcuisine$whirlEnd(StockpotBlockEntity stockpot, PoseStack poseStack, MultiBufferSource buffer,
                                   int light, int overlay, boolean finished, CallbackInfo ci) {
        poseStack.popPose();
    }

    @Unique
    private static float levelHeight(StockpotData data) {
        return MIN_HEIGHT + (FULL_HEIGHT - MIN_HEIGHT) * data.kcuisine$getWaterFraction();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void kcuisine$herbGarnish(StockpotBlockEntity stockpot, float partialTick, PoseStack poseStack,
                                     MultiBufferSource buffer, int packedLight, int packedOverlay, CallbackInfo ci) {
        if (stockpot instanceof StockpotData data && !stockpot.getBlockState().getValue(StockpotBlock.HAS_LID)
                && stockpot.getStatus() == IStockpot.COOKING) {
            // рубленая зелень: крапинки по поверхности супа
            HerbGarnish.render(stockpot, poseStack, buffer, packedLight, levelHeight(data) + OVERLAY_LIFT + 0.004F, 0.25F, 0.75F);
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void kcuisine$tintSurface(StockpotBlockEntity stockpot, float partialTick, PoseStack poseStack,
                                      MultiBufferSource buffer, int packedLight, int packedOverlay, CallbackInfo ci) {
        if (!(stockpot instanceof StockpotData data) || stockpot.getBlockState().getValue(StockpotBlock.HAS_LID)
                || !ModSoupBases.WATER.equals(stockpot.getSoupBaseId())) {
            return;
        }
        List<LiquidEntry> liquids = data.kcuisine$getLiquids();
        List<Item> items = new ArrayList<>();
        int stage = data.kcuisine$getStage();
        int waterLayers = data.kcuisine$getWaterLayers();
        float height;
        int status = stockpot.getStatus();
        if (status == IStockpot.PUT_INGREDIENT) {
            // до старта варки продукты не красят воду, но налитые жидкости видны сразу
            if (liquids.isEmpty()) {
                return;
            }
            height = MIN_HEIGHT + (FULL_HEIGHT - MIN_HEIGHT) * data.kcuisine$getWaterFraction(); // горшок мог быть налит не доверху
        } else if (status == IStockpot.COOKING) {
            for (ItemStack stack : stockpot.getInputs()) {
                if (!stack.isEmpty()) {
                    ResourceLocation source = stack.get(ModComponents.CUT_SOURCE.get());
                    items.add(source != null ? BuiltInRegistries.ITEM.get(source) : stack.getItem());
                }
            }
            height = MIN_HEIGHT + (FULL_HEIGHT - MIN_HEIGHT) * data.kcuisine$getWaterFraction();
        } else if (status == IStockpot.FINISHED) {
            // готовое СВОЁ блюдо (у рецептов Kaleidoscope своя текстура супа); состав берём из результата
            DishInfo info = stockpot.getResult().get(ModComponents.DISH_INFO.get());
            if (info == null) {
                return;
            }
            for (ResourceLocation id : info.ingredients()) {
                items.add(BuiltInRegistries.ITEM.get(id));
            }
            waterLayers = 0; // вода к этому моменту выкипела до бульона: цвет задают налитые жидкости и продукты
            int maxCount = Math.max(1, Math.min(stockpot.getResult().getCount(), StockpotBlockEntity.MAX_TAKEOUT_COUNT));
            height = MIN_HEIGHT + 0.315F / maxCount * stockpot.getTakeoutCount();
        } else {
            return;
        }
        int rgb = tint(liquidBase(liquids, waterLayers), items, stage);
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(WATER_STILL);
        ISoupBaseRender.renderSurface(sprite, (OVERLAY_ALPHA << 24) | rgb, poseStack, buffer, packedLight, height + OVERLAY_LIFT);
    }

    /** Основа цвета: средний цвет слоёв воды и налитых жидкостей (единый конвейер цветов); без них — вода. */
    @Unique
    private static int liquidBase(List<LiquidEntry> liquids, int waterLayers) {
        int water = LiquidData.WATER.color();
        long r = (long) waterLayers * ((water >> 16) & 0xFF);
        long g = (long) waterLayers * ((water >> 8) & 0xFF);
        long b = (long) waterLayers * (water & 0xFF);
        int n = waterLayers;
        for (LiquidEntry entry : liquids) {
            int color = IngredientColors.liquidLayer(entry);
            r += (color >> 16) & 0xFF;
            g += (color >> 8) & 0xFF;
            b += color & 0xFF;
            n++;
        }
        if (n == 0) {
            return water;
        }
        return ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (b / n);
    }

    /** От основы к среднему цвету продуктов (сырое -> готовое -> тёмное при пережарке); без продуктов — сама основа. */
    @Unique
    private static int tint(int base, List<Item> items, int stage) {
        if (items.isEmpty()) {
            return base;
        }
        int doneness;
        float weight;
        switch (stage) {
            case CookingModel.STAGE_UNDER -> { doneness = 60; weight = 0.3F; }
            case CookingModel.STAGE_PERFECT -> { doneness = 100; weight = 0.5F; }
            case CookingModel.STAGE_OVER -> { doneness = 125; weight = 0.6F; }
            case CookingModel.STAGE_BURNT -> { doneness = 150; weight = 0.8F; }
            default -> { doneness = 10; weight = 0.1F; }
        }
        long r = 0, g = 0, b = 0;
        for (Item item : items) {
            int color = IngredientColors.forDoneness(item, doneness);
            r += (color >> 16) & 0xFF;
            g += (color >> 8) & 0xFF;
            b += color & 0xFF;
        }
        int n = items.size();
        int red = Math.round(Mth.lerp(weight, (base >> 16) & 0xFF, r / (float) n));
        int green = Math.round(Mth.lerp(weight, (base >> 8) & 0xFF, g / (float) n));
        int blue = Math.round(Mth.lerp(weight, base & 0xFF, b / (float) n));
        return (red << 16) | (green << 8) | blue;
    }
}
