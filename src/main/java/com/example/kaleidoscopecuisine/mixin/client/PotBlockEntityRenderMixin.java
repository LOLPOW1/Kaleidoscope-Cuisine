package com.example.kaleidoscopecuisine.mixin.client;

import com.example.kaleidoscopecuisine.client.HerbGarnish;
import com.example.kaleidoscopecuisine.client.IngredientColors;
import com.example.kaleidoscopecuisine.cook.LiquidEntry;
import com.example.kaleidoscopecuisine.cook.LiquidKind;
import com.example.kaleidoscopecuisine.util.PotData;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.List;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.client.render.block.PotBlockEntityRender;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Жидкость в воке Kaleidoscope: ванильная текстура воды (minecraft:block/water_still) с анимацией и плавным
 * «течением» окна UV, окрашенная средним цветом смешанных жидкостей. Высота растёт с числом слоёв,
 * а продукты поднимаются вместе с ней и рисуются над поверхностью.
 */
@Mixin(PotBlockEntityRender.class)
public abstract class PotBlockEntityRenderMixin {
    @Unique private static final ResourceLocation WATER_STILL = ResourceLocation.withDefaultNamespace("block/water_still");

    /** Слой жидкости поднимает продукты над собой: так они всегда видны сразу после добавления. */
    @Unique private static final float LAYER_HEIGHT = 0.025F;
    /** Слой жира ниже водяного: жир плотнее, поэтому пять слоёв лежат невысоко. */
    @Unique private static final float FAT_LAYER_HEIGHT = 0.015F;

    /** Суммарная высота всех слоёв (жир — тоньше). */
    @Unique
    private static float totalHeight(List<LiquidEntry> liquids) {
        float height = 0.0F;
        for (LiquidEntry entry : liquids) {
            height += entry.isFat() ? FAT_LAYER_HEIGHT : LAYER_HEIGHT;
        }
        return height;
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void kcuisine$liftIngredients(PotBlockEntity pot, float partialTick, PoseStack poseStack,
                                          MultiBufferSource buffer, int packedLight, int packedOverlay, CallbackInfo ci) {
        poseStack.pushPose();
        if (pot instanceof PotData data) {
            poseStack.translate(0.0, totalHeight(data.kcuisine$getLiquids()), 0.0);
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void kcuisine$renderLiquid(PotBlockEntity pot, float partialTick, PoseStack poseStack,
                                       MultiBufferSource buffer, int packedLight, int packedOverlay, CallbackInfo ci) {
        poseStack.popPose(); // пара к pushPose из kcuisine$liftIngredients
        if (!(pot instanceof PotData data)) {
            return;
        }
        if (data.kcuisine$hasLid()) {
            return; // под крышкой «Покрытого вока» поверхность жидкости не видна (крышка входит в модель блока)
        }
        // рубленая зелень: крапинки по верхней поверхности блюда (над жидкостью, на высоте продуктов)
        HerbGarnish.render(pot, poseStack, buffer, packedLight, 0.115F + totalHeight(data.kcuisine$getLiquids()), 0.26F, 0.74F);
        List<LiquidEntry> liquids = data.kcuisine$getLiquids();
        if (liquids.isEmpty()) {
            return;
        }
        int[] colors = new int[liquids.size()];
        for (int i = 0; i < colors.length; i++) {
            // цвет 0 = не задан данными: единый конвейер (JSON ingredient_modifiers -> самый яркий цвет текстуры)
            colors[i] = IngredientColors.liquidLayer(liquids.get(i));
        }
        // смешанный цвет всех слоёв
        long r = 0, g = 0, b = 0;
        for (int color : colors) {
            r += (color >> 16) & 0xFF;
            g += (color >> 8) & 0xFF;
            b += color & 0xFF;
        }
        int red = (int) (r / colors.length);
        int green = (int) (g / colors.length);
        int blue = (int) (b / colors.length);

        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(WATER_STILL);
        long gameTime = pot.getLevel() == null ? 0L : pot.getLevel().getGameTime();
        float time = (gameTime + partialTick) * 0.03F;
        // окно 70% спрайта плавно ездит внутри спрайта: «течение» без заступа на соседние текстуры атласа
        float offsetU = 0.15F + 0.15F * Mth.sin(time);
        float offsetV = 0.15F + 0.15F * Mth.cos(time * 0.8F);
        float u0 = Mth.lerp(offsetU, sprite.getU0(), sprite.getU1());
        float u1 = Mth.lerp(offsetU + 0.7F, sprite.getU0(), sprite.getU1());
        float v0 = Mth.lerp(offsetV, sprite.getV0(), sprite.getV1());
        float v1 = Mth.lerp(offsetV + 0.7F, sprite.getV0(), sprite.getV1());

        // поверхность на 0.01 ниже самого нижнего продукта (продукты начинаются с 0.1 + высота слоёв)
        float y = 0.09F + totalHeight(liquids);
        // жир плотнее воды: если его слоёв половина и больше, поверхность почти непрозрачна
        long fatLayers = liquids.stream().filter(LiquidEntry::isFat).count();
        int alpha = fatLayers * 2 >= liquids.size() ? 245 : 215;
        float min = 0.2F;
        float max = 0.8F;
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        vertex(consumer, matrix, pose, min, y, min, u0, v0, red, green, blue, alpha, packedLight);
        vertex(consumer, matrix, pose, min, y, max, u0, v1, red, green, blue, alpha, packedLight);
        vertex(consumer, matrix, pose, max, y, max, u1, v1, red, green, blue, alpha, packedLight);
        vertex(consumer, matrix, pose, max, y, min, u1, v0, red, green, blue, alpha, packedLight);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, PoseStack.Pose pose,
                               float x, float y, float z, float u, float v, int r, int g, int b, int a, int light) {
        consumer.addVertex(matrix, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
