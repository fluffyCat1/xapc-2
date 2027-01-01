package com.xapc.client.net;

import com.xapc.Xapc;
import com.xapc.client.ClientAnimationSetup;
import com.xapc.net.Package.PlayerAnimBroadcastPacket;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranimcore.animation.Animation;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

public final class PlayerAnimBroadcastHandler {

    private PlayerAnimBroadcastHandler() {}

    public static void handle(PlayerAnimBroadcastPacket packet, ClientPlayNetworking.Context context) {
        Minecraft mc = Minecraft.getInstance();
        Xapc.LOGGER.info("[grenade-anim] RECV packet id={} target={}", packet.animationId(), packet.playerUuid());
        if (mc.level == null) return;

        mc.level.players().stream()
                .filter(p -> p.getUUID().equals(packet.playerUuid()))
                .findFirst()
                .ifPresent(player -> {
                    Xapc.LOGGER.info("[grenade-anim] player found: {}", player.getGameProfile().name());
                    PlayerAnimationController controller = (PlayerAnimationController)
                            PlayerAnimationAccess.getPlayerAnimationLayer(player, ClientAnimationSetup.BASE_LAYER_ID);
                    if (controller == null) {
                        Xapc.LOGGER.warn("[grenade-anim] controller is NULL for layer {}", ClientAnimationSetup.BASE_LAYER_ID);
                        return;
                    }

                    Animation actionAnim = PlayerAnimResources.getAnimation(packet.animationId());
                    Xapc.LOGGER.info("[grenade-anim] actionAnim found={}", actionAnim != null);

                    if (actionAnim != null) {
                        ClientAnimationSetup.playAction(controller,
                                ClientAnimationSetup.getChainedWithIdle(packet.animationId(), actionAnim, player),
                                actionAnim, player);
                    } else {
                        controller.triggerAnimation(packet.animationId());
                    }
                });
    }
}