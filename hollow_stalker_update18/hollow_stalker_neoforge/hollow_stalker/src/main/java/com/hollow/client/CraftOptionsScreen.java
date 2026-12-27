package com.hollow.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;

public class CraftOptionsScreen extends OptionsScreen {
    public CraftOptionsScreen(Screen last) {
        super(last, Minecraft.getInstance().options);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fillGradient(0, 0, width, height, 0xFF120000, 0xFF4A0D05);
        MenuWorld.render(g, Util.getMillis() / 1000F % 3600, true);
        g.fill(0, 0, width, height, 0x66000000);
    }
}
