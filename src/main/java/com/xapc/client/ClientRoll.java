package com.xapc.client;

import com.xapc.combat.RollSystem;
import com.xapc.mixin.client.KeyMappingAccessor;
import com.xapc.net.Package.RollPacket;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class ClientRoll {
    private static int cooldown = 0;
    private static int dashTicks = 0;
    private static Vec3 dashVelocity = Vec3.ZERO;
    private static boolean wasDown = false;

    private ClientRoll() {}

    public static boolean isDashing() {
        return dashTicks > 0;
    }

    public static boolean blocksAttack() {
        return cooldown > RollSystem.COOLDOWN_TICKS - RollSystem.ROLL_TICKS - RollSystem.AFTER_TICKS;
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (cooldown > 0) cooldown--;

            // держим скорость несколько тиков, иначе трение о землю сразу гасит рывок
            if (client.player == null) {
                dashTicks = 0;
            } else if (dashTicks > 0 && !client.isPaused()) {
                dashTicks--;
                client.player.setDeltaMovement(dashVelocity.x, client.player.getDeltaMovement().y, dashVelocity.z);
            }
            // перекат срабатывает в момент нажатия, а не пока клавиша удерживается
            boolean down = ((KeyMappingAccessor) client.options.keyShift).xapc$isPhysicallyDown();
            if (down && !wasDown) {
                tryRoll(client);
            }
            wasDown = down;
        });
    }

    private static void tryRoll(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.screen != null || cooldown > 0) return;
        if (!player.onGround() || player.isSpectator() || player.isUsingItem() || player.isPassenger()
                || player.getAbilities().flying) return;

        // направление по нажатым WASD, без них перекат вперёд
        int forward = (client.options.keyUp.isDown() ? 1 : 0) - (client.options.keyDown.isDown() ? 1 : 0);
        int side = (client.options.keyRight.isDown() ? 1 : 0) - (client.options.keyLeft.isDown() ? 1 : 0);
        if (forward == 0 && side == 0) forward = 1;

        double yaw = Math.toRadians(player.getYRot());
        Vec3 look = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 dir = look.scale(forward).add(right.scale(side)).normalize().scale(RollSystem.SPEED);

        player.setDeltaMovement(dir.x, player.getDeltaMovement().y, dir.z);
        dashVelocity = dir;
        dashTicks = RollSystem.DASH_TICKS - 1;
        cooldown = RollSystem.COOLDOWN_TICKS;
        ClientPlayNetworking.send(new RollPacket(forward < 0));
    }
}
