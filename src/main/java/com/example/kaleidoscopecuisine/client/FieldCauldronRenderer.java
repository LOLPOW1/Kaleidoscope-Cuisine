package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.block.FieldCauldronBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;

import java.util.List;

/**
 * Отрисовка походного котла: ингредиенты плавают на поверхности воды сеткой 3x3. Под крышкой («Покрытый котёл»)
 * содержимое скрыто: крышка нарисована в самой модели блока.
 */
public class FieldCauldronRenderer implements BlockEntityRenderer<FieldCauldronBlockEntity> {
    private static final float ITEM_SCALE = 0.32F;

    @Override
    public void render(FieldCauldronBlockEntity cauldron, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        if (cauldron.hasLid()) {
            return; // крышка входит в модель «Покрытого котла» и закрывает содержимое
        }
        double surface = surfaceHeight(cauldron);
        HerbGarnish.render(cauldron, poseStack, buffer, packedLight, (float) surface + 0.01F, 0.2F, 0.8F); // рубленая зелень
        List<ItemStack> inputs = cauldron.getInputs();
        int index = 0;
        for (ItemStack stack : inputs) {
            if (stack.isEmpty()) {
                continue;
            }
            double x = 0.25 + index % 3 * 0.25;
            double z = 0.25 + index / 3 * 0.25;
            poseStack.pushPose();
            poseStack.translate(x, surface, z);
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            poseStack.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, packedLight, packedOverlay,
                    poseStack, buffer, cauldron.getLevel(), index);
            poseStack.popPose();
            index++;
        }
    }

    /** Высота воды ванильного котла: 9, 12 или 15 шестнадцатых; пустой котёл: дно. */
    private static double surfaceHeight(FieldCauldronBlockEntity cauldron) {
        var state = cauldron.getBlockState();
        int level = state.is(Blocks.WATER_CAULDRON) ? state.getValue(LayeredCauldronBlock.LEVEL) : 0;
        return level == 0 ? 0.25D : (6.0D + level * 3.0D) / 16.0D + 0.02D;
    }
}
