package com.fdimo.thirdpersonmaps.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Quaternionf;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MapRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public final class ThirdPersonMapRenderer {

    private static final Identifier MAP_BACKGROUND =
            crossVersionResourceLocation("textures/map/map_background.png");
    private static final Identifier MAP_BACKGROUND_CHECKERBOARD =
            crossVersionResourceLocation("textures/map/map_background_checkerboard.png");

    // Vanilla map_background.png is drawn across [-7, 135] around the [0, 128] map canvas
    private static final float MIN = -7.0F;
    private static final float MAX = 135.0F;
    private static final float DEPTH = 4.0F; // ~1-pixel 3D thickness
    private static final float EDGE_UV = 1.0F / 64.0F;

    private ThirdPersonMapRenderer() {
    }

    private static Identifier crossVersionResourceLocation(String path) {
        return Identifier.withDefaultNamespace(path);
    }

    private static void crossVersionRotate(PoseStack poseStack, Quaternionf rotation) {
        poseStack.rotate(rotation);
    }

    public static boolean isFilledMap(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(Items.FILLED_MAP);
    }

    /**
     * Two-handed mode matches vanilla first-person: main hand holds a filled map and offhand is empty.
     */
    public static boolean isTwoHandedMap(HumanoidRenderState state) {
        if (!(state instanceof AvatarRenderState)) {
            return false;
        }
        ItemStack mainHand = state.getMainHandItemStack();
        ItemStack offHand = state.mainArm == HumanoidArm.RIGHT ? state.leftHandItemStack : state.rightHandItemStack;
        return isFilledMap(mainHand) && (offHand == null || offHand.isEmpty());
    }

    public static void renderTwoHandedMap(
            HumanoidRenderState state,
            ItemStack stack,
            HumanoidModel<?> model,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int packedLight
    ) {
        poseStack.pushPose();

        // Anchor to the player's torso so the map stays centered between both hands and follows crouching/rotation
        model.body.translateAndRotate(poseStack);

        // Position at the hands (lower end of the map), tilted away from the head for reading
        poseStack.translate(0.0F, 0.58F, -0.39F);
        crossVersionRotate(poseStack, Axis.YP.rotationDegrees(180.0F));
        crossVersionRotate(poseStack, Axis.XP.rotationDegrees(-38.0F));

        // Bigger scale for two-handed map (~0.72 blocks wide), pivoted near the bottom edge
        float scale = 0.72F / (MAX - MIN);
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-64.0F, -122.0F, -DEPTH * 0.5F);

        renderMapModel3D(stack, poseStack, submitNodeCollector, packedLight);

        poseStack.popPose();
    }

    public static void renderOneHandedMap(
            HumanoidRenderState state,
            ItemStack stack,
            HumanoidArm arm,
            HumanoidModel<?> model,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int packedLight
    ) {
        poseStack.pushPose();

        // Anchor to the holding arm
        model.translateToHand(state, arm, poseStack);

        boolean isLeft = arm == HumanoidArm.LEFT;
        float sideSign = isLeft ? 1.0F : -1.0F;
        var armPart = isLeft ? model.leftArm : model.rightArm;

        // Move to the hand tip (in model space, +Y is down the arm) and slightly forward (-Z)
        poseStack.translate(sideSign * 0.04F, 0.60F, -0.08F);
        // Undo the arm's rotations (in reverse Z-Y-X order) so the map faces the player squarely
        crossVersionRotate(poseStack, Axis.XP.rotation(-armPart.xRot));
        crossVersionRotate(poseStack, Axis.YP.rotation(-armPart.yRot));
        crossVersionRotate(poseStack, Axis.ZP.rotation(-armPart.zRot));
        // Face the player cleanly at the same reading angle as the two-handed map
        crossVersionRotate(poseStack, Axis.YP.rotationDegrees(180.0F));
        crossVersionRotate(poseStack, Axis.XP.rotationDegrees(-38.0F));

        // Smaller scale for one-handed map (~0.48 blocks wide), pivoted right at the bottom edge
        float scale = 0.48F / (MAX - MIN);
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-64.0F, -132.0F, -DEPTH * 0.5F);

        renderMapModel3D(stack, poseStack, submitNodeCollector, packedLight);

        poseStack.popPose();
    }

    private static void renderMapModel3D(
            ItemStack stack,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int packedLight
    ) {
        Level level = Minecraft.getInstance().level;
        MapId mapId = stack.get(DataComponents.MAP_ID);
        MapItemSavedData mapData = (mapId != null && level != null) ? MapItem.getSavedData(mapId, level) : null;

        Identifier backgroundTexture = mapData != null ? MAP_BACKGROUND : MAP_BACKGROUND_CHECKERBOARD;
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(backgroundTexture), (pose, consumer) -> {
            float z0 = 0.0F;
            float z1 = DEPTH;

            // Front face (facing -Z, where the map canvas is drawn)
            quad(consumer, pose, packedLight,
                    MIN, MAX, z0, 0.0F, 1.0F,
                    MAX, MAX, z0, 1.0F, 1.0F,
                    MAX, MIN, z0, 1.0F, 0.0F,
                    MIN, MIN, z0, 0.0F, 0.0F,
                    0.0F, 0.0F, -1.0F);

            // Back face (facing +Z, blank parchment back)
            quad(consumer, pose, packedLight,
                    MIN, MIN, z1, 1.0F, 0.0F,
                    MAX, MIN, z1, 0.0F, 0.0F,
                    MAX, MAX, z1, 0.0F, 1.0F,
                    MIN, MAX, z1, 1.0F, 1.0F,
                    0.0F, 0.0F, 1.0F);

            // Top edge (y = MIN, normal -Y)
            quad(consumer, pose, packedLight,
                    MIN, MIN, z0, 0.0F, 0.0F,
                    MAX, MIN, z0, 1.0F, 0.0F,
                    MAX, MIN, z1, 1.0F, EDGE_UV,
                    MIN, MIN, z1, 0.0F, EDGE_UV,
                    0.0F, -1.0F, 0.0F);

            // Bottom edge (y = MAX, normal +Y)
            quad(consumer, pose, packedLight,
                    MIN, MAX, z1, 0.0F, 1.0F - EDGE_UV,
                    MAX, MAX, z1, 1.0F, 1.0F - EDGE_UV,
                    MAX, MAX, z0, 1.0F, 1.0F,
                    MIN, MAX, z0, 0.0F, 1.0F,
                    0.0F, 1.0F, 0.0F);

            // Left edge (x = MIN, normal -X)
            quad(consumer, pose, packedLight,
                    MIN, MIN, z1, 0.0F, 0.0F,
                    MIN, MAX, z1, 0.0F, 1.0F,
                    MIN, MAX, z0, EDGE_UV, 1.0F,
                    MIN, MIN, z0, EDGE_UV, 0.0F,
                    -1.0F, 0.0F, 0.0F);

            // Right edge (x = MAX, normal +X)
            quad(consumer, pose, packedLight,
                    MAX, MIN, z0, 1.0F - EDGE_UV, 0.0F,
                    MAX, MAX, z0, 1.0F - EDGE_UV, 1.0F,
                    MAX, MAX, z1, 1.0F, 1.0F,
                    MAX, MIN, z1, 1.0F, 0.0F,
                    1.0F, 0.0F, 0.0F);
        });

        // Draw the live 128x128 map pixels & decorations on the front face
        if (mapData != null) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.0F, -0.05F);
            MapRenderer mapRenderer = Minecraft.getInstance().getMapRenderer();
            MapRenderState mapRenderState = new MapRenderState();
            mapRenderer.extractRenderState(mapId, mapData, mapRenderState);
            mapRenderer.render(mapRenderState, poseStack, submitNodeCollector, false, packedLight);
            poseStack.popPose();
        }
    }

    private static void quad(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            int packedLight,
            float x0, float y0, float z0, float u0, float v0,
            float x1, float y1, float z1, float u1, float v1,
            float x2, float y2, float z2, float u2, float v2,
            float x3, float y3, float z3, float u3, float v3,
            float nx, float ny, float nz
    ) {
        crossVersionVertex(consumer, pose, x0, y0, z0, u0, v0, packedLight, nx, ny, nz);
        crossVersionVertex(consumer, pose, x1, y1, z1, u1, v1, packedLight, nx, ny, nz);
        crossVersionVertex(consumer, pose, x2, y2, z2, u2, v2, packedLight, nx, ny, nz);
        crossVersionVertex(consumer, pose, x3, y3, z3, u3, v3, packedLight, nx, ny, nz);
    }

    private static void crossVersionVertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x, float y, float z,
            float u, float v,
            int packedLight,
            float nx, float ny, float nz
    ) {
        consumer.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(pose, nx, ny, nz);
    }
}
