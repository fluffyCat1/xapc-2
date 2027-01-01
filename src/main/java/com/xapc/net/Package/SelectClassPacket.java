package com.xapc.net.Package;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SelectClassPacket(String classId) implements CustomPacketPayload {
    public static final Type<SelectClassPacket> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("xapc", "select_class"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelectClassPacket> CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, SelectClassPacket::classId, SelectClassPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
