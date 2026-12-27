package com.hollow.mixin;

import com.hollow.client.RedNight;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Dark red sky at night.
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void hollow$redSky(Vec3 position, float partialTick, CallbackInfoReturnable<Vec3> info) {
        float night = RedNight.amount((ClientLevel) (Object) this);
        if (night > 0) info.setReturnValue(info.getReturnValue().lerp(new Vec3(0.22, 0.0, 0.0), night));
    }
}
