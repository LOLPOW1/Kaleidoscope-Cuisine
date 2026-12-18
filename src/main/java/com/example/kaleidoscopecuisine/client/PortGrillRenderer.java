package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.block.PortGrillBlock;
import com.example.kaleidoscopecuisine.block.PortGrillBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Жидкое тесто и готовые вафли на решётке открытого Порт-Гриля: два места, левое и правое, плоско на поверхности. Поворот
 * по FACING совпадает с поворотом модели блока. Под закрытой крышкой содержимое скрыто.
 */
public class PortGrillRenderer implements BlockEntityRenderer<PortGrillBlockEntity> {
    private static final float ITEM_SCALE = 0.34F;
    /** Высота поверхности решётки в блоке (1.2 пикселя модели) плюс небольшой зазор. */
    private static final double SURFACE = 0.09D;
    private static final double[] SPOT_X = {0.375D, 0.625D}; // левая и правая половины решётки (x 3..13)
    private static final double SPOT_Z = 0.375D; // середина открытой решётки (z 3..9)

    @Override
    public void render(PortGrillBlockEntity grill, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        if (!grill.getBlockState().getValue(PortGrillBlock.OPEN)) {
            return;
        }
        Direction facing = grill.getBlockState().getValue(PortGrillBlock.FACING);
        float modelRotation = (facing.toYRot() + 180.0F) % 360.0F; // как y в blockstate
        for (int i = 0; i < PortGrillBlockEntity.SPOTS; i++) {
            ItemStack stack = grill.getSpot(i);
            if (stack.isEmpty()) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(0.5D, 0.0D, 0.5D);
            poseStack.mulPose(Axis.YP.rotationDegrees(-modelRotation));
            poseStack.translate(SPOT_X[i] - 0.5D, SURFACE, SPOT_Z - 0.5D);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, packedLight, packedOverlay,
                    poseStack, buffer, grill.getLevel(), i);
            poseStack.popPose();
        }
    }
}
