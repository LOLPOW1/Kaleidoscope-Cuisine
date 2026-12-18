package com.example.kaleidoscopecuisine.mixin.client;

import com.example.kaleidoscopecuisine.item.CutFoodItem;
import com.example.kaleidoscopecuisine.util.CutBoardData;
import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.ChoppingBoardBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.ChoppingBoardBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.client.render.block.ChoppingBoardBlockEntityRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Наша нарезка рисуется на доске в реальном времени: целый продукт, после каждого удара — окрашенная cut_food текущей формы.
 * Всё остальное (рецепты Kaleidoscope и их модели) рисует оригинальный рендер без изменений.
 */
@Mixin(ChoppingBoardBlockEntityRender.class)
public abstract class ChoppingBoardRenderMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void kcuisine$renderFlatIcon(ChoppingBoardBlockEntity board, float partialTick, PoseStack poseStack,
                                         MultiBufferSource buffer, int packedLight, int packedOverlay, CallbackInfo ci) {
        // свои нарезки и листва (рубится одним ударом в рубленую зелень, своей 3D-модели у неё у Kaleidoscope нет)
        boolean leaves = board.getCurrentCutStack().is(ItemTags.LEAVES);
        if (!(board instanceof CutBoardData data) || !(data.kcuisine$isOurs() || leaves)) {
            return;
        }
        ci.cancel();
        ItemStack source = board.getCurrentCutStack();
        if (source.isEmpty()) {
            return;
        }
        // до первого удара — целый продукт; после каждого удара — окрашенная нарезка текущей формы (листва остаётся целой)
        ItemStack stack = leaves || board.getCurrentCutCount() == 0 ? source : CutFoodItem.create(source, data.kcuisine$currentForm());
        int rotation = board.getBlockState().getValue(ChoppingBoardBlock.FACING).get2DDataValue() * 90;
        poseStack.pushPose();
        poseStack.translate(0.5, 0.14, 0.5);
        poseStack.mulPose(Axis.YN.rotationDegrees(rotation));
        poseStack.mulPose(Axis.XN.rotationDegrees(90));
        poseStack.scale(0.5F, 0.5F, 0.5F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, packedLight,
                packedOverlay, poseStack, buffer, board.getLevel(), (int) board.getBlockPos().asLong());
        poseStack.popPose();
    }
}
