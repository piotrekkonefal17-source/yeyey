package com.hollow.client;

import com.hollow.HollowEntity;
import com.hollow.HollowMod;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.util.Mth;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class HollowRenderer extends HumanoidMobRenderer<HollowEntity, PlayerModel<HollowEntity>> {
    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(HollowMod.ID, "textures/entity/" + name + ".png");
    }

    public HollowRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context), 0.6F);
        addLayer(new HumanoidArmorLayer<>(this,
            new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
            new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
            context.getModelManager()));
    }

    @Override
    public ResourceLocation getTextureLocation(HollowEntity entity) { return texture("boss"); }

    @Override
    protected void scale(HollowEntity entity, PoseStack pose, float partialTick) { pose.scale(1.1F, 1.1F, 1.1F);
        if (entity.introTime() >= 0) {                     // sink onto one knee, then rise
            float t = entity.introTime() + partialTick;
            pose.translate(GifPose.get(t, 0) / 16, GifPose.get(t, 1) / 16, 0);
        }
    }

    static float ease(float t, float from, float to) {
        float k = Math.max(0, Math.min(1, (t - from) / (to - from)));
        return k * k * (3 - 2 * k);
    }

    @Override
    public void render(HollowEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        model.rightArmPose = entity.getMainHandItem().is(net.minecraft.world.item.Items.BOW)
            ? HumanoidModel.ArmPose.BOW_AND_ARROW : HumanoidModel.ArmPose.ITEM;
        model.leftArmPose = entity.isUsingItem() ? HumanoidModel.ArmPose.BLOCK : HumanoidModel.ArmPose.ITEM;
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private static class Model extends PlayerModel<HollowEntity> {
        Model(EntityRendererProvider.Context context) {
            super(context.bakeLayer(ModelLayers.PLAYER), false);
        }

        @Override
        public void setupAnim(HollowEntity e, float swing, float amount, float age, float headYaw, float headPitch) {
            head.x = head.z = body.x = body.z = 0;       // undo the cutscene positions
            rightLeg.x = -1.9F;
            leftLeg.x = 1.9F;
            super.setupAnim(e, swing, amount, age, headYaw, headPitch);
            float partial = Mth.clamp(age - e.tickCount, 0, 1);
            float breathe = Mth.sin(age * 0.08F);
            float step = swing * 0.6662F;
            head.zRot = 0;
            if (e.execTime() >= 0) {
                grab(e.execTime() + partial);
            } else if (e.introTime() >= 0) {
                armorUp(e.introTime() + partial);
            } else if (e.onClimbable()) {
                float climb = Mth.sin(age * 0.5F);
                rightArm.xRot = -2.6F + climb * 0.4F;
                leftArm.xRot = -2.6F - climb * 0.4F;
                rightLeg.xRot = -0.5F - climb * 0.4F;
                leftLeg.xRot = -0.5F + climb * 0.4F;
            } else {
                // idle, walk and run blend into each other, so there are no sudden snaps
                float move = Mth.clamp(amount * 2, 0, 1);
                float run = e.isAggressive() ? ease(amount, 0.35F, 0.75F) : 0;
                lean(0.05F + breathe * 0.02F + move * 0.1F + run * 0.25F);
                rightArm.zRot += (1 - move) * (0.08F + breathe * 0.04F) + run * 0.15F;
                leftArm.zRot -= (1 - move) * (0.08F + breathe * 0.04F) + run * 0.15F;
                rightArm.xRot = Mth.lerp(run, rightArm.xRot * 0.6F, 0.7F + Mth.cos(step) * 0.2F);
                leftArm.xRot = Mth.lerp(run, leftArm.xRot * 0.6F, 0.7F - Mth.cos(step) * 0.2F);
                head.xRot += (1 - move) * 0.2F;
                head.zRot = (1 - move) * Mth.sin(age * 0.035F) * 0.22F;
                // jump pose follows real up and down movement
                float air = ease(Math.abs((float) (e.getY() - e.yo)), 0.15F, 0.4F);
                rightArm.zRot += air * 0.6F;
                leftArm.zRot -= air * 0.6F;
                rightLeg.xRot = Mth.lerp(air, rightLeg.xRot, -0.8F);
                leftLeg.xRot = Mth.lerp(air, leftLeg.xRot, 0.35F);
                if (attackTime > 0) slash(e.slash());
            }
            hat.copyFrom(head);
            jacket.copyFrom(body);
            leftSleeve.copyFrom(leftArm);
            rightSleeve.copyFrom(rightArm);
            leftPants.copyFrom(leftLeg);
            rightPants.copyFrom(rightLeg);
        }

        private void armorUp(float t) {
            float lean = GifPose.get(t, 4), turn = GifPose.get(t, 5);
            var bodyTurn = new org.joml.Quaternionf().rotationZYX(0, turn, lean);
            var hip = new org.joml.Vector3f(0, 12 + GifPose.get(t, 2), GifPose.get(t, 3));
            var neck = bodyTurn.transform(new org.joml.Vector3f(0, -12, 0)).add(hip);
            place(body, neck, lean, turn, 0);
            place(head, neck, GifPose.get(t, 6), GifPose.get(t, 7), GifPose.get(t, 8));
            place(rightArm, bodyTurn.transform(new org.joml.Vector3f(-5, 2, 0)).add(neck),
                GifPose.get(t, 9), GifPose.get(t, 10), GifPose.get(t, 11));
            place(leftArm, bodyTurn.transform(new org.joml.Vector3f(5, 2, 0)).add(neck),
                GifPose.get(t, 12), GifPose.get(t, 13), GifPose.get(t, 14));
            var hips = new org.joml.Quaternionf().rotationY(turn);
            place(rightLeg, hips.transform(new org.joml.Vector3f(-1.9F, 0, 0)).add(hip), GifPose.get(t, 15), 0, GifPose.get(t, 16));
            place(leftLeg, hips.transform(new org.joml.Vector3f(1.9F, 0, 0)).add(hip), GifPose.get(t, 17), 0, GifPose.get(t, 18));
        }

        private static void place(net.minecraft.client.model.geom.ModelPart part, org.joml.Vector3f at, float x, float y, float z) {
            part.setPos(at.x, at.y, at.z);
            part.setRotation(x, y, z);
        }

        private void grab(float t) {
            float crouch = ease(t, 64, 72) - ease(t, 72, 82);
            float lift = ease(t, 74, 92);
            float strike = ease(t, 98, 102);
            lean(0.15F + crouch * 0.45F + strike * 0.2F);
            rightArm.xRot = Mth.lerp(strike, -0.8F + lift * 1.6F, -1.6F);
            rightArm.yRot = -0.5F * lift * (1 - strike);
            leftArm.xRot = -0.4F - lift * 1.6F + ease(t, 101, 109) * 1.8F;
            body.yRot = -0.35F * lift + 0.7F * strike;
            head.zRot = 0.35F * lift * (1 - strike);
            if (attackTime > 0 && t < 60) slash(t < 25 ? 0 : 1);
        }

        private void slash(int type) {
            float p = attackTime;
            float power = Mth.sin(p * Mth.PI);
            float wind = -2.6F + ease(p, 0.15F, 0.7F) * 2.4F;
            if (type == 1) {                 // side cut
                rightArm.xRot = Mth.lerp(power, rightArm.xRot, -1.5F);
                rightArm.yRot = Mth.lerp(power, 0, -1.2F + ease(p, 0.15F, 0.7F) * 2.0F);
                body.yRot = power * (-0.4F + p * 0.8F);
            } else {                         // overhead, one or two hands
                rightArm.xRot = Mth.lerp(power, rightArm.xRot, wind);
                if (type == 2) leftArm.xRot = Mth.lerp(power, leftArm.xRot, wind);
                body.yRot = type == 0 ? power * 0.3F : 0;
                lean(body.xRot + power * 0.2F);
            }
        }

        private void lean(float angle) {
            body.xRot = angle;
            rightLeg.z = angle * 10;
            leftLeg.z = angle * 10;
        }
    }
}
