package com.xapc.client;

import com.xapc.client.animations.GenericAnimations;
import com.xapc.client.hud.AmmoHudElement;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public final class ClientTickHandler {

    private static boolean hudRegistered = false;

    private ClientTickHandler() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientShootCooldown.tick(); // добавить эту строку
            ClientGrenadeCooldown.tick();
            ClientEquipLock.tick();

            // всегда камера из-за плеча, F5 не переключает вид
            if (client.player != null && client.options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
                client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }

            if (client.level != null) {
                for (Player player : client.level.players()) {
                    GenericAnimations.clientPlayerTick(player);
                }
            }

            if (!hudRegistered && client.player != null) {
                HudElementRegistry.addLast(
                        Identifier.fromNamespaceAndPath("xapc", "ammo_hud"),
                        new AmmoHudElement()
                );
                hudRegistered = true;
            }
        });
    }
}