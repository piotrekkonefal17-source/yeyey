package com.hollow.client;

import com.hollow.HollowMod;
import com.hollow.HunterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class HunterRenderer extends HumanoidMobRenderer<HunterEntity, PlayerModel<HunterEntity>> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(HollowMod.ID, "textures/entity/hunter.png");

    public HunterRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(HunterEntity entity) { return TEXTURE; }

    @Override
    protected void setupRotations(HunterEntity e, PoseStack pose, float age, float bodyYaw, float partialTick, float scale) {
        super.setupRotations(e, pose, age, bodyYaw, partialTick, scale);
        if (e.dying()) {                                   // falls flat on his back
            float fall = Mth.clamp((e.tickCount + partialTick) / 25F, 0, 1);
            pose.mulPose(Axis.XP.rotationDegrees(-90 * fall * fall));
        }
    }

    // a dead body that still walks
    private static class Model extends PlayerModel<HunterEntity> {
        Model(EntityRendererProvider.Context context) {
            super(context.bakeLayer(ModelLayers.PLAYER), false);
        }

        @Override
        public void setupAnim(HunterEntity e, float swing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, swing, amount, age, headYaw, headPitch);
            float walk = Mth.clamp(amount * 3, 0, 1);
            float step = swing * 0.55F;
            float limp = Math.max(0, Mth.sin(step));
            head.xRot = 0.55F;                              // neck gives no support
            head.yRot = Mth.sin(age * 0.03F) * 0.25F;
            head.zRot = 0.75F + walk * Mth.sin(step) * 0.3F + (age % 90 < 4 ? Mth.sin(age * 5) * 0.4F : 0);
            body.xRot = 0.25F + walk * limp * 0.2F;
            body.zRot = walk * Mth.sin(step) * 0.14F + Mth.sin(age * 0.04F) * 0.04F;
            rightLeg.xRot = Mth.sin(step) * 0.9F * walk;    // one good leg
            leftLeg.xRot = -limp * 0.25F * walk;            // one dragged behind
            leftLeg.zRot = -0.14F;
            rightLeg.z = body.xRot * 10;
            leftLeg.z = body.xRot * 10 + walk * 1.5F;
            rightArm.visible = false;                       // only the left arm, cut short
            rightSleeve.visible = false;
            leftArm.yScale = 0.5F;
            leftArm.xRot = Mth.sin(age * 0.07F) * 0.15F - walk * 0.4F;
            leftArm.zRot = -0.2F - walk * limp * 0.4F;
            hat.copyFrom(head);
            jacket.copyFrom(body);
            leftSleeve.copyFrom(leftArm);
            leftPants.copyFrom(leftLeg);
            rightPants.copyFrom(rightLeg);
        }
    }
}
