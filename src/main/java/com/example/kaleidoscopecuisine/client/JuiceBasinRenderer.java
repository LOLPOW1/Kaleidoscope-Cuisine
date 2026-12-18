package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.block.JuiceBasinBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Целые ингредиенты и мясо лежат в тазу рядом, плоско (до раздавливания и выпаривания воды). */
public class JuiceBasinRenderer implements BlockEntityRenderer<JuiceBasinBlockEntity> {
    private static final float ITEM_SCALE = 0.3F;
    /** Пол таза на 2 пикселя; мясо плавает на воде, ингредиенты лежат на полу, поэтому берём среднее. */
    private static final double FLOOR = 0.16D;
    private static final double[] X = {0.3D, 0.5D, 0.7D};

    @Override
    public void render(JuiceBasinBlockEntity basin, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        List<ItemStack> items = new java.util.ArrayList<>(basin.getIngredients());
        items.addAll(basin.getMeats());
        items.addAll(basin.getInfusion()); // ингредиенты настоя тоже видны на дне таза
        for (int i = 0; i < items.size(); i++) {
            poseStack.pushPose();
            poseStack.translate(X[i], FLOOR, 0.5D);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            Minecraft.getInstance().getItemRenderer().renderStatic(items.get(i), ItemDisplayContext.FIXED, packedLight,
                    packedOverlay, poseStack, buffer, basin.getLevel(), i);
            poseStack.popPose();
        }
    }
}
