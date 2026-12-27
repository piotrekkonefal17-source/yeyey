package com.hollow.client;

import com.hollow.HollowMod;
import com.hollow.PeekerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

// A flat picture that always turns toward the camera.
public class PeekerRenderer extends EntityRenderer<PeekerEntity> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath(HollowMod.ID, "textures/entity/peeker.png");

    public PeekerRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(PeekerEntity entity) { return TEXTURE; }

    @Override
    public void render(PeekerEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        var camera = entityRenderDispatcher.camera.getPosition();
        float turn = (float) Math.atan2(camera.x - entity.getX(), camera.z - entity.getZ());
        float height = 1.3F, half = height * 134 / 297 / 2;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(turn));
        // lean the head sideways, out of the wall and into the open side
        var side = entity.openSide();
        float way = side.getStepX() * (float) Math.cos(turn) - side.getStepZ() * (float) Math.sin(turn) >= 0 ? 1 : -1;
        pose.translate(-way * 0.25F, 1.75F, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(-way * 72));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        corner(buffer, pose, -half, 0, 0, 1);
        corner(buffer, pose, half, 0, 1, 1);
        corner(buffer, pose, half, height, 1, 0);
        corner(buffer, pose, -half, height, 0, 0);
        pose.popPose();
    }

    private static void corner(VertexConsumer buffer, PoseStack pose, float x, float y, float u, float v) {
        buffer.addVertex(pose.last(), x, y, 0).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }
}
