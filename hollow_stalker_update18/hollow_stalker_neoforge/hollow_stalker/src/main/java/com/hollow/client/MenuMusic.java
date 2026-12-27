package com.hollow.client;

import com.hollow.HollowMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;

// Loops our track in every menu and silences the normal menu music.
public class MenuMusic extends AbstractSoundInstance {
    private static MenuMusic current;

    private MenuMusic() {
        super(HollowMod.MENU_MUSIC.get(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        looping = true;
        relative = true;
        attenuation = SoundInstance.Attenuation.NONE;
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null && mc.screen != null && mc.getOverlay() == null) {
                if (current == null || !mc.getSoundManager().isActive(current)) {
                    mc.getMusicManager().stopPlaying();
                    current = new MenuMusic();
                    mc.getSoundManager().play(current);
                }
            } else if (mc.level != null && current != null) {
                mc.getSoundManager().stop(current);
                current = null;
            }
        });
        NeoForge.EVENT_BUS.addListener((PlaySoundEvent event) -> {
            SoundInstance sound = event.getSound();
            if (sound != null && sound.getSource() == SoundSource.MUSIC
                    && !(sound instanceof MenuMusic)) {
                event.setSound(null);
            }
        });
    }
}
