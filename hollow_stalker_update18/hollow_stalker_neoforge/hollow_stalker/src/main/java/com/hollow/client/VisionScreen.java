package com.hollow.client;

import com.hollow.HollowMod;
import com.hollow.PeekerEntity;
import com.hollow.VisionEntity;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

// Black screen, then a dark red world, plus the quiet looping sound.
public class VisionScreen {
    private static Loop loop;

    private static boolean present() {
        var level = Minecraft.getInstance().level;
        if (level == null) return false;
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof PeekerEntity || entity instanceof VisionEntity) return true;
        }
        return false;
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> {
            var sounds = Minecraft.getInstance().getSoundManager();
            if (present() && (loop == null || !sounds.isActive(loop))) {
                loop = new Loop();
                sounds.play(loop);
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Pre event) -> {
            var player = Minecraft.getInstance().player;
            var effect = player == null ? null : player.getEffect(HollowMod.VISION);
            if (effect == null) return;
            GuiGraphics g = event.getGuiGraphics();
            int left = effect.getDuration(), passed = 380 - left;
            // multiply the whole picture by dark red, fading back to normal in the last second
            float back = Mth.clamp((20 - left) / 20F, 0, 1);
            multiply(g, Mth.lerp(back, 0.72F, 1), Mth.lerp(back, 0.07F, 1), Mth.lerp(back, 0.07F, 1));
            float black = passed < 110 ? 1 : Mth.clamp((125 - passed) / 15F, 0, 1);
            if (black > 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (black * 255) << 24);
        });
    }

    private static void multiply(GuiGraphics g, float red, float green, float blue) {
        g.flush();
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f matrix = g.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float w = g.guiWidth(), h = g.guiHeight();
        int r = (int) (red * 255), gr = (int) (green * 255), b = (int) (blue * 255);
        buffer.addVertex(matrix, 0, 0, 0).setColor(r, gr, b, 255);
        buffer.addVertex(matrix, 0, h, 0).setColor(r, gr, b, 255);
        buffer.addVertex(matrix, w, h, 0).setColor(r, gr, b, 255);
        buffer.addVertex(matrix, w, 0, 0).setColor(r, gr, b, 255);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    private static class Loop extends AbstractTickableSoundInstance {
        Loop() {
            super(HollowMod.VISION_IDLE.get(), SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
            looping = true;
            relative = true;
            attenuation = SoundInstance.Attenuation.NONE;
            volume = 0.25F;                       // quiet
        }

        @Override
        public void tick() {
            if (!present()) stop();
        }
    }
}
