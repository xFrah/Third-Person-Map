package com.fdimo.thirdpersonmaps.mixin;

import com.fdimo.thirdpersonmaps.client.ThirdPersonMapRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class MixinItemInHandLayer<S extends ArmedEntityRenderState, M extends EntityModel<S> & ArmedModel<S>>
        extends RenderLayer<S, M> {

    protected MixinItemInHandLayer(RenderLayerParent<S, M> renderer) {
        super(renderer);
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void thirdPersonMaps$renderHeldMap(
            S renderState,
            ItemStackRenderState itemState,
            ItemStack itemStack,
            HumanoidArm arm,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int packedLight,
            CallbackInfo ci
    ) {
        if (!(renderState instanceof AvatarRenderState avatarState)) {
            return;
        }
        if (!ThirdPersonMapRenderer.isFilledMap(itemStack)) {
            return;
        }
        if (!(this.getParentModel() instanceof HumanoidModel<?> humanoidModel)) {
            return;
        }

        if (ThirdPersonMapRenderer.isTwoHandedMap(avatarState)) {
            ThirdPersonMapRenderer.renderTwoHandedMap(avatarState, itemStack, humanoidModel, poseStack, submitNodeCollector, packedLight);
        } else {
            ThirdPersonMapRenderer.renderOneHandedMap(avatarState, itemStack, arm, humanoidModel, poseStack, submitNodeCollector, packedLight);
        }
        ci.cancel();
    }
}
