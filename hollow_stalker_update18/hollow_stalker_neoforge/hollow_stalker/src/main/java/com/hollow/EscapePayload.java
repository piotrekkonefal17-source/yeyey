package com.hollow;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

// Sent once for every SPACE press while possessed.
public record EscapePayload() implements CustomPacketPayload {
    public static final Type<EscapePayload> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(HollowMod.ID, "escape"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EscapePayload> CODEC = StreamCodec.unit(new EscapePayload());

    @Override
    public Type<EscapePayload> type() { return TYPE; }
}
