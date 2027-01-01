package com.xapc.net.Package;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RollPacket(boolean back) implements CustomPacketPayload {
    public static final Type<RollPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("xapc", "roll"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RollPacket> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, RollPacket::back, RollPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
