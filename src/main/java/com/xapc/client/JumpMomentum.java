package com.xapc.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Дальность прыжка зависит от скорости разбега, но разогнаться прыжками нельзя. */
public final class JumpMomentum {
    private static final double KEEP = 1.0;        // какую долю разбега сохранять (меньше = короче прыжок)
    private static final double WALK_FACTOR = 2.16; // атрибут скорости -> блоков за тик при ходьбе
    private static final double MIN_AIR = 0.1;      // чуть управления при прыжке с места
    private static final double AIR_DRAG = 0.91;    // ванильное сопротивление воздуха

    private static boolean wasOnGround = true;
    private static double groundX, groundZ;        // скорость на земле в прошлом тике
    private static double limit = -1;              // потолок скорости в текущем прыжке, -1 = не в прыжке

    private JumpMomentum() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            LocalPlayer player = client.player;
            if (player == null) {
                limit = -1;
                wasOnGround = true;
                return;
            }
            if (!client.isPaused()) tick(player);
        });
    }

    private static void tick(LocalPlayer player) {
        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;

        boolean cancel = player.isSpectator() || player.isPassenger() || player.getAbilities().flying
                || player.isInWater() || player.isInLava() || player.isFallFlying() || player.onClimbable()
                || player.hurtTime > 0            // не гасим отбрасывание
                || ClientRoll.isDashing();

        if (cancel || player.onGround()) {
            limit = -1;
        } else if (wasOnGround && player.getY() - player.yo > 0.1) {
            // момент прыжка. Потолок равен обычной скорости ходьбы, выше неё не разогнаться
            double cap = player.getAttributeValue(Attributes.MOVEMENT_SPEED) * WALK_FACTOR;
            double run = Math.sqrt(groundX * groundX + groundZ * groundZ);
            double speed = Math.min(run, cap) * KEEP;
            limit = Math.max(speed, MIN_AIR);
            if (run > 1.0E-4) {
                setHorizontal(player, groundX / run * speed, groundZ / run * speed);
            }
        } else if (limit >= 0) {
            // в воздухе: убираем ванильное торможение, но скорость может только падать
            Vec3 v = player.getDeltaMovement();
            double now = Math.sqrt(v.x * v.x + v.z * v.z) / AIR_DRAG;
            if (now > 1.0E-4) {
                double speed = Math.min(now, limit);
                limit = Math.max(speed, MIN_AIR);
                double scale = speed / (now * AIR_DRAG);
                setHorizontal(player, v.x * scale, v.z * scale);
            }
        }

        wasOnGround = player.onGround();
        groundX = dx;
        groundZ = dz;
    }

    private static void setHorizontal(LocalPlayer player, double x, double z) {
        player.setDeltaMovement(x, player.getDeltaMovement().y, z);
    }
}
