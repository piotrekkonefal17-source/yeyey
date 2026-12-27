package com.hollow.client;

import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

public final class RedNight {
    // 0 in the day, 1 at night, with a fade at dusk and dawn
    public static float amount(Level level) {
        if (level == null || level.dimension() != Level.OVERWORLD) return 0;
        long time = level.getDayTime() % 24000;
        return Math.min(Mth.clamp((time - 12000) / 1500F, 0, 1), Mth.clamp((23500 - time) / 1000F, 0, 1));
    }
}
