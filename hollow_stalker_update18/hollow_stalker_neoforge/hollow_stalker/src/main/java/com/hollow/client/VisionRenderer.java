package com.hollow.client;

import com.hollow.HollowMod;
import com.hollow.VisionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class VisionRenderer extends HumanoidMobRenderer<VisionEntity, PlayerModel<VisionEntity>> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(HollowMod.ID, "textures/entity/vision.png");

    public VisionRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context), 0.8F);
    }

    @Override
    public ResourceLocation getTextureLocation(VisionEntity entity) { return TEXTURE; }

    @Override
    protected void scale(VisionEntity entity, PoseStack pose, float partialTick) {
        pose.scale(1.5F, 1.5F, 1.5F);        // 3 blocks tall
    }

    private static class Model extends PlayerModel<VisionEntity> {
        Model(EntityRendererProvider.Context context) {
            super(context.bakeLayer(ModelLayers.PLAYER), false);
        }

        @Override
        public void setupAnim(VisionEntity e, float swing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, swing, amount, age, headYaw, headPitch);
            float walk = Mth.clamp(amount * 4, 0, 1);
            // idle: slow sway, head hanging to one side, sudden twitches
            float sway = Mth.sin(age * 0.05F);
            boolean twitch = age % 55 < 4;
            head.zRot = 0.45F + sway * 0.1F + (twitch ? Mth.sin(age * 4) * 0.5F : 0);
            head.xRot += 0.2F;
            rightArm.xRot = sway * 0.08F;
            leftArm.xRot = -sway * 0.08F;
            rightArm.zRot = 0.1F;
            leftArm.zRot = -0.1F;
            body.xRot = 0.08F;
            // walk: broken, stop-motion steps with arms reaching out
            float step = Mth.floor(swing * 1.6F) * 0.55F;
            rightLeg.xRot = Mth.lerp(walk, 0, Mth.sin(step) * 0.8F);
            leftLeg.xRot = Mth.lerp(walk, 0, -Mth.sin(step) * 0.35F);
            rightArm.xRot = Mth.lerp(walk, rightArm.xRot, -1.35F + Mth.sin(step) * 0.25F);
            leftArm.xRot = Mth.lerp(walk, leftArm.xRot, -0.35F - Mth.sin(step) * 0.5F);
            body.xRot = Mth.lerp(walk, body.xRot, 0.35F);
            body.zRot = walk * Mth.sin(step) * 0.08F;
            head.zRot += walk * Mth.sin(step * 2) * 0.3F;
            rightLeg.z = body.xRot * 10;
            leftLeg.z = body.xRot * 10;
            rightArm.yScale = leftArm.yScale = 1.3F;      // arms too long
            hat.copyFrom(head);
            jacket.copyFrom(body);
            leftSleeve.copyFrom(leftArm);
            rightSleeve.copyFrom(rightArm);
            leftPants.copyFrom(leftLeg);
            rightPants.copyFrom(rightLeg);
        }
    }
}
