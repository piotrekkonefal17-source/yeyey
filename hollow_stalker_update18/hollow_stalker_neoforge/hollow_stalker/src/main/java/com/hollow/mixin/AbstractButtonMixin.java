package com.hollow.mixin;

import com.hollow.client.TextButton;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Gives the game's own buttons (Play, Settings and so on) the same style.
@Mixin(AbstractButton.class)
public abstract class AbstractButtonMixin {
    @Unique private float hollow$crack;
    @Unique private long hollow$last;

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void hollow$textOnly(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
        AbstractButton button = (AbstractButton) (Object) this;
        long now = Util.getMillis();
        float step = Math.min(1, (now - hollow$last) / 120F);
        hollow$last = now;
        hollow$crack = button.isHovered() && button.active ? Math.min(1, hollow$crack + step) : Math.max(0, hollow$crack - step);
        TextButton.draw(g, button, hollow$crack, -3, 1, true);
        info.cancel();
    }
}
