package com.xapc.net;

import com.xapc.net.Package.SelectClassPacket;
import com.xapc.net.Package.*;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class NetWorking {

    private NetWorking() {}

    public static void register() {
        ShootPacket.register();
        com.xapc.combat.RollSystem.register();
        PayloadTypeRegistry.clientboundPlay().register(AmmoSyncPacket.TYPE, AmmoSyncPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(GrenadeSyncPacket.TYPE, GrenadeSyncPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(AnimTriggerPacket.TYPE, AnimTriggerPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PlayerAnimBroadcastPacket.TYPE, PlayerAnimBroadcastPacket.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ReloadSoundPacket.TYPE, ReloadSoundPacket.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(MeleeAttackPacket.TYPE, MeleeAttackPacket.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(GrenadeStartCookPacket.TYPE, GrenadeStartCookPacket.CODEC);

        PayloadTypeRegistry.serverboundPlay().register(SelectClassPacket.TYPE, SelectClassPacket.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SelectClassPacket.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    var playerClass = com.xapc.match.PlayerClass.byId(payload.classId());
                    if (playerClass != null) {
                        com.xapc.match.MatchManager.selectClass(context.player(), playerClass);
                    }
                }));

        ServerPlayNetworking.registerGlobalReceiver(MeleeAttackPacket.TYPE, MeleeAttackPacketHandler::handle);
        ServerPlayNetworking.registerGlobalReceiver(ShootPacket.TYPE, ShootPacketHandler::handle);

        ServerPlayNetworking.registerGlobalReceiver(GrenadeStartCookPacket.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                var player = context.player();
                var stack = player.getItemInHand(payload.hand());
                if (stack.getItem() instanceof com.xapc.utils.GrenadesAbstractClass grenade) {
                    com.xapc.utils.GrenadesAbstractClass.beginCook(player, stack, payload.hand(), grenade);
                }
            });
        });
    }
}