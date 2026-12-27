package com.hollow.client;

import com.hollow.HollowMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

// A fake freeze with a glitch: the held picture, an inverted red one and black. The game keeps running safely.
public class ScreenFreeze {
    private static final ResourceLocation NORMAL = ResourceLocation.fromNamespaceAndPath(HollowMod.ID, "frozen");
    private static final ResourceLocation RED = ResourceLocation.fromNamespaceAndPath(HollowMod.ID, "frozen_red");
    private static int width, height;
    private static boolean frozen;
    private static long start;
    private static SoundInstance sound;

    private static boolean active() {
        var player = Minecraft.getInstance().player;
        return player != null && player.hasEffect(HollowMod.FREEZE);
    }

    private static void capture(Minecraft mc, GuiGraphics g) {
        NativeImage picture = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        width = picture.getWidth();
        height = picture.getHeight();
        NativeImage red = new NativeImage(width, height, false);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                red.setPixelRGBA(x, y, 0xFF000000 | (255 - light(picture.getPixelRGBA(x, y))));   // ABGR
            }
        }
        mc.getTextureManager().register(NORMAL, new DynamicTexture(picture));
        mc.getTextureManager().register(RED, new DynamicTexture(red));
        sound = SimpleSoundInstance.forUI(HollowMod.GLITCH.get(), 1.0F, 1.0F);
        mc.getSoundManager().play(sound);
        start = mc.level.getGameTime();
        frozen = true;
    }

    private static int light(int abgr) {
        return ((abgr & 255) * 3 + (abgr >> 8 & 255) * 6 + (abgr >> 16 & 255)) / 10;
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Pre event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!active()) {
                if (frozen && sound != null) mc.getSoundManager().stop(sound);
                frozen = false;
                return;
            }
            var g = event.getGuiGraphics();
            if (!frozen) capture(mc, g);
            // original, inverted red, black, then repeat (a quarter of a second each)
            int step = (int) Math.floorMod((mc.level.getGameTime() - start) / 5, 3L);
            // the game's "Hide Lightning Flashes" option holds the red picture instead
            if (mc.options.hideLightningFlash().get()) step = 1;
            if (step == 2) g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xFF000000);
            else g.blit(step == 1 ? RED : NORMAL, 0, 0, g.guiWidth(), g.guiHeight(), 0, 0, width, height, width, height);
            event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent event) -> {
            if (!active()) return;
            var input = event.getInput();
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.jumping = false;
            input.shiftKeyDown = false;
        });
    }
}
