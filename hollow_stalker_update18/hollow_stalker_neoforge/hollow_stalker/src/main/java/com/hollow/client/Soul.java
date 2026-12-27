package com.hollow.client;

import com.hollow.EscapePayload;
import com.hollow.HollowMod;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

// The soul leaves the body: a locked floating camera, no controls, only SPACE.
public class Soul {
    private static Marker camera;
    private static float angle;

    private static boolean possessed() {
        var player = Minecraft.getInstance().player;
        return player != null && player.isAlive() && player.hasEffect(HollowMod.POSSESSED);
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> tick());
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent event) -> {
            if (!possessed()) return;
            var input = event.getInput();
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.jumping = false;
            input.shiftKeyDown = false;
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered event) -> {
            if (possessed()) {
                event.setSwingHand(false);
                event.setCanceled(true);
            }
        });
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (!possessed()) {
            if (camera != null) {
                camera = null;
                if (mc.player != null) mc.setCameraEntity(mc.player);
            }
            return;
        }
        var body = mc.player;
        if (camera == null) {
            camera = new Marker(EntityType.MARKER, mc.level);
            angle = body.getYRot();
            camera.setPos(body.getX(), body.getEyeY(), body.getZ());
            while (mc.options.keyJump.consumeClick()) {}
        }
        while (mc.options.keyJump.consumeClick()) PacketDistributor.sendToServer(new EscapePayload());

        angle += 0.6F;                               // drift slowly around the body
        double rad = Math.toRadians(angle);
        double x = body.getX() + Math.sin(rad) * 4, y = body.getY() + 3.6, z = body.getZ() - Math.cos(rad) * 4;
        camera.setOldPosAndRot();
        camera.setPos(camera.getX() + (x - camera.getX()) * 0.2, camera.getY() + (y - camera.getY()) * 0.2,
            camera.getZ() + (z - camera.getZ()) * 0.2);
        double dx = body.getX() - camera.getX(), dz = body.getZ() - camera.getZ();
        double dy = body.getY() + 1 - camera.getY();
        camera.setYRot((float) Math.toDegrees(Math.atan2(dz, dx)) - 90);
        camera.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        if (mc.getCameraEntity() != camera) mc.setCameraEntity(camera);
    }
}
