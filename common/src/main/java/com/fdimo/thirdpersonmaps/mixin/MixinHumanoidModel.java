package com.fdimo.thirdpersonmaps.mixin;

import com.fdimo.thirdpersonmaps.client.ThirdPersonMapRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class MixinHumanoidModel<T extends LivingEntity> {

    @Shadow
    @Final
    public ModelPart rightArm;

    @Shadow
    @Final
    public ModelPart leftArm;

    @Inject(
            method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
            at = @At("TAIL")
    )
    private void thirdPersonMaps$poseMapArms(
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYaw,
            float headPitch,
            CallbackInfo ci
    ) {
        if (!(entity instanceof Player) || entity.isUsingItem()) {
            return;
        }

        if (ThirdPersonMapRenderer.isTwoHandedMap(entity)) {
            this.rightArm.xRot = -0.62F;
            this.leftArm.xRot = -0.62F;
            this.rightArm.yRot = -0.12F;
            this.leftArm.yRot = 0.12F;
            this.rightArm.zRot = 0.0F;
            this.leftArm.zRot = 0.0F;
            return;
        }

        boolean rightIsMain = entity.getMainArm() == HumanoidArm.RIGHT;
        ItemStack rightStack = rightIsMain ? entity.getMainHandItem() : entity.getOffhandItem();
        ItemStack leftStack = rightIsMain ? entity.getOffhandItem() : entity.getMainHandItem();

        if (ThirdPersonMapRenderer.isFilledMap(rightStack)) {
            this.rightArm.xRot = -0.58F;
            this.rightArm.yRot = -0.10F;
        }
        if (ThirdPersonMapRenderer.isFilledMap(leftStack)) {
            this.leftArm.xRot = -0.58F;
            this.leftArm.yRot = 0.10F;
        }
    }
}

