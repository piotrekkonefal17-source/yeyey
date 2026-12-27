package com.hollow.client;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

// Turns on the game's built-in "Programmer Art" pack (the old textures) the first time.
public class OldLook {
    private static boolean loading = true;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getOverlay() != null) { loading = true; return; }
            if (!loading) return;
            loading = false;
            ArmorTint.worn();   // darker armor again after every resource reload
            enableOnce(mc);
            oldShadows(mc);
        });
    }

    // old flat block shading (Smooth Lighting off) with round mob shadows, set once
    private static void oldShadows(Minecraft mc) {
        var marker = FMLPaths.CONFIGDIR.get().resolve("hollow_old_shadows.done");
        if (Files.exists(marker)) return;
        try {
            Files.writeString(marker, "Change Smooth Lighting in Video Settings at any time.");
        } catch (IOException error) {
            return;
        }
        mc.options.ambientOcclusion().set(false);
        mc.options.entityShadows().set(true);
        mc.options.save();
    }

    private static void enableOnce(Minecraft mc) {
        var marker = FMLPaths.CONFIGDIR.get().resolve("hollow_old_textures.done");
        if (Files.exists(marker)) return;
        var repository = mc.getResourcePackRepository();
        var selected = new ArrayList<>(repository.getSelectedIds());
        if (!repository.isAvailable("programmer_art")) return;
        try {
            Files.writeString(marker, "Delete this file to turn the old textures on again.");
        } catch (IOException error) {
            return;
        }
        if (!selected.contains("programmer_art")) {
            selected.add("programmer_art");
            repository.setSelected(selected);
            mc.options.updateResourcePacks(repository);
        }
    }
}
