package com.hollow.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

// Keeps the normal armor design and only darkens its colors.
public class ArmorTint {
    static final int DIAMOND = 0xFF6E7878;
    static final int NETHERITE = 0xFFBCACAC;

    static void items(RegisterColorHandlersEvent.Item event) {
        event.register((stack, layer) -> layer == 0 ? DIAMOND : -1,
            Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
        event.register((stack, layer) -> layer == 0 ? NETHERITE : -1,
            Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS);
    }

    static void worn() {
        for (int i = 1; i <= 2; i++) {
            recolor("textures/models/armor/diamond_layer_" + i + ".png", DIAMOND);
            recolor("textures/models/armor/netherite_layer_" + i + ".png", NETHERITE);
        }
    }

    private static void recolor(String path, int tint) {
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation id = ResourceLocation.withDefaultNamespace(path);
        var resource = mc.getResourceManager().getResource(id);
        if (resource.isEmpty()) return;
        try (InputStream in = resource.get().open()) {
            NativeImage image = NativeImage.read(in);
            for (int x = 0; x < image.getWidth(); x++) {
                for (int y = 0; y < image.getHeight(); y++) {
                    int p = image.getPixelRGBA(x, y);   // stored as ABGR
                    int r = (p & 255) * (tint >> 16 & 255) / 255;
                    int g = (p >> 8 & 255) * (tint >> 8 & 255) / 255;
                    int b = (p >> 16 & 255) * (tint & 255) / 255;
                    image.setPixelRGBA(x, y, (p & 0xFF000000) | b << 16 | g << 8 | r);
                }
            }
            mc.getTextureManager().register(id, new DynamicTexture(image));
        } catch (Exception error) {
            com.mojang.logging.LogUtils.getLogger().warn("Could not recolor {}", id, error);
        }
    }
}
