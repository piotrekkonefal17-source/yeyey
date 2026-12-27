package com.hollow.client;

import com.hollow.HollowEntity;
import com.hollow.HollowMod;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(modid = HollowMod.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class HollowClient {
    private static Music music;
    private static CameraType oldCamera;

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(HollowMod.STALKER.get(), HollowRenderer::new);
        e.registerEntityRenderer(HollowMod.MIMIC.get(), MimicRenderer::new);
        e.registerEntityRenderer(HollowMod.PEEKER.get(), PeekerRenderer::new);
        e.registerEntityRenderer(HollowMod.VISION_NPC.get(), VisionRenderer::new);
        e.registerEntityRenderer(HollowMod.HUNTER.get(), HunterRenderer::new);
    }

    @SubscribeEvent
    static void itemColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item e) {
        ArmorTint.items(e);
    }

    @SubscribeEvent
    static void particles(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(net.minecraft.core.particles.ParticleTypes.DAMAGE_INDICATOR,
            sprites -> (type, level, x, y, z, dx, dy, dz) -> null);
    }

    @SubscribeEvent
    static void setup(FMLClientSetupEvent e) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> tick());
        MenuMusic.register();
        ScreenFreeze.register();
        VisionScreen.register();
        Soul.register();
        HunterSound.register();
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFogColor fog) -> {
            float night = RedNight.amount(Minecraft.getInstance().level);
            fog.setRed(net.minecraft.util.Mth.lerp(night, fog.getRed(), 0.16F));
            fog.setGreen(net.minecraft.util.Mth.lerp(night, fog.getGreen(), 0.0F));
            fog.setBlue(net.minecraft.util.Mth.lerp(night, fog.getBlue(), 0.0F));
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog fog) -> {
            float night = RedNight.amount(Minecraft.getInstance().level);
            if (night <= 0 || fog.getType() != net.minecraft.world.level.material.FogType.NONE) return;
            fog.setNearPlaneDistance(net.minecraft.util.Mth.lerp(night, fog.getNearPlaneDistance(), 4));
            fog.setFarPlaneDistance(net.minecraft.util.Mth.lerp(night, fog.getFarPlaneDistance(), 56));
            fog.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLivingEvent.Pre<?, ?> draw) -> {
            draw.getEntity().hurtTime = 0;
        });
        OldLook.register();
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening open) -> {
            if (open.getNewScreen() instanceof TitleScreen) { ArmorTint.worn(); open.setNewScreen(new CraftMineScreen()); }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov fov) -> {
            if (tricked()) fov.setFOV(30);
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles view) -> {
            if (tricked()) view.setRoll(view.getRoll() + 180);
        });
    }

    private static boolean tricked() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.hasEffect(HollowMod.TRICK);
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) { music = null; return; }
        HollowEntity boss = null;
        boolean grabbed = false;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof HollowEntity h) || !h.isAlive()) continue;
            if (h.victimId() == mc.player.getId()) grabbed = true;
            if (h.phase() == 2 && h.distanceTo(mc.player) < 48) boss = h;
        }
        if (boss != null && (music == null || music.isStopped() || !mc.getSoundManager().isActive(music))) {
            music = new Music(boss);
            mc.getSoundManager().play(music);
        }
        // side view while being finished off
        if (grabbed && oldCamera == null) {
            oldCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!grabbed && oldCamera != null) {
            mc.options.setCameraType(oldCamera);
            oldCamera = null;
        }
    }

    private static class Music extends AbstractTickableSoundInstance {
        private final HollowEntity boss;

        Music(HollowEntity boss) {
            super(HollowMod.MUSIC.get(), SoundSource.RECORDS, RandomSource.create());
            this.boss = boss;
            this.looping = true;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (!boss.isAlive() || boss.isRemoved() || mc.player == null || boss.distanceTo(mc.player) > 64) stop();
        }
    }
}
