package com.example.kaleidoscopecuisine.mixin.client;

import com.example.kaleidoscopecuisine.client.SeasoningAnimation;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Третье лицо: пока идёт анимация приправления (SeasoningAnimation), рука игрока с бутылкой, Спецмолом или зеленью
 * поднимается, а предмет в ней слегка трясётся. Рукава PlayerModel копируют позу рук уже после этого вызова.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void kcuisine$seasoningPose(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                        float netHeadYaw, float headPitch, CallbackInfo ci) {
        SeasoningAnimation.Active active = SeasoningAnimation.active(entity.getId());
        if (active == null) {
            return;
        }
        float partial = ageInTicks - (float) Math.floor(ageInTicks);
        float progress = SeasoningAnimation.progress(entity.getId(), partial);
        if (progress < 0.0F) {
            return;
        }
        HumanoidArm arm = active.mainHand() ? entity.getMainArm() : entity.getMainArm().getOpposite();
        ModelPart part = arm == HumanoidArm.RIGHT ? this.rightArm : this.leftArm;
        float up = SeasoningAnimation.envelope(progress);
        float shake = SeasoningAnimation.shake(progress);
        part.xRot = part.xRot * (1.0F - up) + (-2.1F + shake * 0.18F) * up; // рука вверх: бутылка наклонена горлышком вверх
        part.zRot += (arm == HumanoidArm.RIGHT ? -1.0F : 1.0F) * (0.15F * up + shake * 0.22F);
    }
}
