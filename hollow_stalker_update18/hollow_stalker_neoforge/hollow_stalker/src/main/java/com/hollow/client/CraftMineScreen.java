package com.hollow.client;

import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;

public class CraftMineScreen extends Screen {
    private static final long START = Util.getMillis();
    private static final String[] MORSE = {"- .... . / ... -.- -.-- / .. ...", ".-. . -.. .-.-.- / - .... .", ".-- --- .-. .-.. -.. / .. ... / --. .-. . . -. .-.-.-"};

    public CraftMineScreen() { super(Component.literal("CraftMine")); }

    @Override
    protected void init() {
        int y = height / 2 - 30;
        add("Play", y, () -> minecraft.setScreen(new SelectWorldScreen(this)));
        add("Settings", y + 40, () -> minecraft.setScreen(new CraftOptionsScreen(this)));
        add("Multiplayer", y + 80, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
    }

    private void add(String label, int y, Runnable action) {
        addRenderableWidget(new BreakingButton(18, y, label, action));
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float time = (Util.getMillis() - START) / 1000F;
        g.fillGradient(0, 0, width, height, 0xFF5B9CF5, 0xFFD6ECFF);
        int sx = width - 70, sy = 34;                     // the sun, with a soft glow
        for (int r = 34; r > 14; r -= 4) g.fill(sx - r, sy - r, sx + r, sy + r, 0x18FFE680);
        g.fill(sx - 14, sy - 14, sx + 14, sy + 14, 0xFFFFE23A);
        g.fill(sx - 9, sy - 9, sx + 9, sy + 9, 0xFFFFF7B0);
        MenuWorld.render(g, time, false);
    }

    private void effects(GuiGraphics g, float time, float dark) {
        for (int i = 0; i < 70; i++) {         // rising embers
            int x = (int) ((i * 97 + Math.sin(time + i) * 14) % width);
            int y = height - (int) ((time * (12 + i % 7 * 5) + i * 53) % height);
            int alpha = (int) (dark * 220 * y / height);
            g.fill(x, y, x + 2, y + 2, alpha << 24 | (i % 3 == 0 ? 0xFF7A20 : 0xC01010));
        }
        float flash = time % 9;                // lightning every 9 seconds
        if (dark > 0.5F && flash < 0.25F) {
            g.fill(0, 0, width, height, (int) ((0.25F - flash) * 500) << 24 | 0xFFFFFF);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        float time = (Util.getMillis() - START) / 1000F;
        g.pose().pushPose();
        int glitch = time % 4 < 0.15F ? (int) (Math.sin(time * 90) * 4) : 0;
        g.pose().translate(width / 2F + glitch, height / 2F - 68 + (float) Math.sin(time * 1.6) * 3, 0);
        g.pose().scale(5, 5, 1);
        if (glitch != 0) g.drawCenteredString(font, "CraftMine", -glitch / 2, 0, 0xFFB00000);
        g.drawCenteredString(font, "CraftMine", 1, 1, 0xFF000000);
        g.drawCenteredString(font, "CraftMine", 0, 0, 0xFFD8D8D8);
        g.pose().popPose();

        float pulse = 0.75F + 0.05F * (float) Math.sin(Util.getMillis() / 150.0);
        g.pose().pushPose();
        g.pose().translate(width / 2F + 90, height / 2F - 36, 100);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-12));
        g.pose().scale(pulse, pulse, 1);
        for (int i = 0; i < MORSE.length; i++) g.drawCenteredString(font, MORSE[i], 0, i * 10 - 10, 0xFFFFFF00);
        g.pose().popPose();
    }

    private static class BreakingButton extends AbstractButton {
        private final Runnable action;
        private float crack;
        private final long born = Util.getMillis();
        private long last = Util.getMillis();

        BreakingButton(int x, int y, String label, Runnable action) {
            super(x, y, 140, 24, Component.literal(label));
            this.action = action;
        }

        @Override
        public void onPress() { action.run(); }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            long now = Util.getMillis();
            float step = Math.min(1, (now - last) / 120F);
            last = now;
            crack = isHovered() ? Math.min(1, crack + step) : Math.max(0, crack - step);
            float in = Math.max(0, Math.min(1, (now - born - (getY() % 120) * 4) / 500F));
            g.pose().pushPose();
            g.pose().translate(-(1 - in) * (1 - in) * 200 + (isHovered() ? 6 : 0), 0, 0);
            TextButton.draw(g, this, crack, -8, 2, false);
            g.pose().popPose();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
