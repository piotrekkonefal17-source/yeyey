package com.hollow.client;

import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;

// Text only, black outline, snaps in two under the mouse.
public final class TextButton {
    public static void draw(GuiGraphics g, AbstractWidget widget, float crack, float tilt, float size, boolean centered) {
        var font = Minecraft.getInstance().font;
        String text = widget.getMessage().getString();
        if (text.isEmpty()) return;
        float scale = Math.min(size, (widget.getWidth() - 4F) / font.width(text));
        int cut = text.length() / 2;
        String first = text.substring(0, cut), second = text.substring(cut);
        boolean flicker = widget.isHovered() && Util.getMillis() % 700 < 70;
        int color = !widget.active ? 0xFF777777 : flicker ? 0xFF999999 : 0xFFFFFFFF;
        float x = centered ? widget.getX() + widget.getWidth() / 2F : widget.getX() + font.width(text) * scale / 2;

        g.pose().pushPose();
        g.pose().translate(x, widget.getY() + widget.getHeight() / 2F, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(tilt));
        g.pose().scale(scale, scale, 1);
        int start = -font.width(text) / 2;
        piece(g, first, start, -1, crack, color);
        piece(g, second, start + font.width(first), 1, crack, color);
        g.pose().popPose();
    }

    private static void piece(GuiGraphics g, String part, int x, int dir, float crack, int color) {
        var font = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(x + font.width(part) / 2F + dir * 3 * crack, (dir < 0 ? -1 : 2) * crack, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(dir * 10 * crack));
        g.pose().translate(-font.width(part) / 2F, -4, 0);
        for (int ox = -1; ox <= 1; ox++)
            for (int oy = -1; oy <= 1; oy++)
                if (ox != 0 || oy != 0) g.drawString(font, part, ox, oy, 0xFF000000, false);
        g.drawString(font, part, 0, 0, color, false);
        g.pose().popPose();
    }
}
