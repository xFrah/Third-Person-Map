package com.fdimo.thirdpersonmaps.mixin;

import com.fdimo.thirdpersonmaps.client.ThirdPersonMapRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class MixinItemInHandLayer<T extends LivingEntity, M extends EntityModel<T> & ArmedModel>
        extends RenderLayer<T, M> {

    protected MixinItemInHandLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void thirdPersonMaps$renderHeldMap(
            LivingEntity livingEntity,
            ItemStack itemStack,
            ItemDisplayContext displayContext,
            HumanoidArm arm,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            CallbackInfo ci
    ) {
        if (!(livingEntity instanceof Player)) {
            return;
        }
        if (!ThirdPersonMapRenderer.isFilledMap(itemStack)) {
            return;
        }
        if (!(this.getParentModel() instanceof HumanoidModel<?> humanoidModel)) {
            return;
        }

        if (ThirdPersonMapRenderer.isTwoHandedMap(livingEntity)) {
            ThirdPersonMapRenderer.renderTwoHandedMap(livingEntity, itemStack, humanoidModel, poseStack, buffer, packedLight);
        } else {
            ThirdPersonMapRenderer.renderOneHandedMap(livingEntity, itemStack, arm, humanoidModel, poseStack, buffer, packedLight);
        }
        ci.cancel();
    }
}

