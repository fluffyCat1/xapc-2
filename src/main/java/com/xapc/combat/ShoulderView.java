package com.xapc.combat;

import net.minecraft.world.phys.Vec3;

/** Настройки камеры из-за плеча. Используются и камерой (клиент), и выстрелами (сервер). */
public final class ShoulderView {
    public static final float DISTANCE = 3.0F; // расстояние позади игрока
    public static final float RIGHT = 0.8F;    // смещение вправо (отрицательное = левое плечо)
    public static final float UP = 0.25F;      // смещение вверх

    private ShoulderView() {}

    /** Смещение камеры в мировых координатах для заданного поворота (в градусах). */
    public static Vec3 offset(float yaw, float pitch) {
        double y = Math.toRadians(yaw);
        Vec3 right = new Vec3(-Math.cos(y), 0, -Math.sin(y));
        Vec3 up = right.cross(Vec3.directionFromRotation(pitch, yaw));
        return right.scale(RIGHT).add(up.scale(UP));
    }
}
