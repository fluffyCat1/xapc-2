package com.xapc.net.Package;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RollPacket() implements CustomPacketPayload {
    public static final Type<RollPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("xapc", "roll"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RollPacket> CODEC =
            StreamCodec.unit(new RollPacket());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
