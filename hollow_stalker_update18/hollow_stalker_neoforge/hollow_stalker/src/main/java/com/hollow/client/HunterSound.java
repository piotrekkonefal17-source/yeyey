package com.hollow.client;

import com.hollow.HollowMod;
import com.hollow.HunterEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

// Quiet when he is far, loud when he is close.
public class HunterSound extends AbstractTickableSoundInstance {
    private static HunterSound current;

    private HunterSound() {
        super(HollowMod.HUNTER_SOUND.get(), SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
        looping = true;
        relative = true;
        attenuation = SoundInstance.Attenuation.NONE;
        volume = 0.05F;
    }

    private static float nearest() {
        var mc = Minecraft.getInstance();
        float best = -1;
        if (mc.level == null || mc.player == null) return best;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof HunterEntity h && h.isAlive() && !h.dying()) {
                float d = h.distanceTo(mc.player);
                if (best < 0 || d < best) best = d;
            }
        }
        return best;
    }

    @Override
    public void tick() {
        float distance = nearest();
        if (distance < 0 || distance > 48) { stop(); return; }
        float close = Mth.clamp((30 - distance) / 26F, 0, 1);
        volume = 0.05F + 0.95F * close * close;
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            var sounds = Minecraft.getInstance().getSoundManager();
            float distance = nearest();
            if (distance >= 0 && distance <= 48 && (current == null || !sounds.isActive(current))) {
                current = new HunterSound();
                sounds.play(current);
            }
        });
    }
}
