package com.xapc.client.sound;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class AirSoundHandler {

    private static final float AIR_DELAY_SECONDS = 0.6f;
    private static final int AIR_DELAY_TICKS = Math.round(AIR_DELAY_SECONDS * 20.0f); // 6 тиков

    private static AirLoopSoundInstance current = null;
    private static int airTicks = 0;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                reset(client);
                return;
            }

            boolean onGround = client.player.onGround();

            if (onGround) {
                airTicks = 0;
                stopSound(client);
            } else {
                airTicks++;

                if (airTicks >= AIR_DELAY_TICKS && current == null) {
                    current = new AirLoopSoundInstance(client.player);
                    client.getSoundManager().play(current);
                }
            }

            // подстраховка: если инстанс сам себя остановил
            if (current != null && current.isStopped()) {
                current = null;
            }
        });
    }

    private static void stopSound(net.minecraft.client.Minecraft client) {
        if (current != null) {
            current.forceStop();
            client.getSoundManager().stop(current);
            current = null;
        }
    }

    private static void reset(net.minecraft.client.Minecraft client) {
        airTicks = 0;
        stopSound(client);
    }
}