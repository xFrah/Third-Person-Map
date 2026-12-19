package com.fdimo.thirdpersonmaps.mixin;

import com.fdimo.thirdpersonmaps.client.ThirdPersonMapRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class MixinHumanoidModel<T extends HumanoidRenderState> {

    @Shadow
    @Final
    public ModelPart rightArm;

    @Shadow
    @Final
    public ModelPart leftArm;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL")
    )
    private void thirdPersonMaps$poseMapArms(T state, CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState) || state.isUsingItem) {
            return;
        }

        if (ThirdPersonMapRenderer.isTwoHandedMap(state)) {
            this.rightArm.xRot = -0.62F;
            this.leftArm.xRot = -0.62F;
            this.rightArm.yRot = -0.12F;
            this.leftArm.yRot = 0.12F;
            this.rightArm.zRot = 0.0F;
            this.leftArm.zRot = 0.0F;
            return;
        }

        if (ThirdPersonMapRenderer.isFilledMap(state.rightHandItemStack)) {
            this.rightArm.xRot = -0.58F;
            this.rightArm.yRot = -0.10F;
        }
        if (ThirdPersonMapRenderer.isFilledMap(state.leftHandItemStack)) {
            this.leftArm.xRot = -0.58F;
            this.leftArm.yRot = 0.10F;
        }
    }
}
