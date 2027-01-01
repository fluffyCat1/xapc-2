package com.xapc.client;

import com.xapc.mixin.client.GameRendererInvokerMixin;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class SpeedBlurHandler {

    private static final int LEVELS = 8;
    private static final double THRESHOLD = 0.33;
    private static final float FADE_SECONDS = 0.4f;
    private static final float STEP_PER_TICK = 1.0f / (FADE_SECONDS * 20.0f); // 20 тиков/сек

    private static final Identifier[] LEVEL_IDS = new Identifier[LEVELS + 1];
    static {
        for (int i = 1; i <= LEVELS; i++) {
            LEVEL_IDS[i] = Identifier.fromNamespaceAndPath("xapc", "speed_blur_" + i);
        }
    }

    private static float intensity = 0f; // 0..1

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            Vec3 v = client.player.getDeltaMovement();
            // теперь учитываем полный вектор скорости, включая вертикальную составляющую
            double speed = Math.sqrt(v.x * v.x + v.y * v.y + v.z * v.z);
            boolean shouldGrow = speed > THRESHOLD;

            intensity += shouldGrow ? STEP_PER_TICK : -STEP_PER_TICK;
            intensity = Math.max(0f, Math.min(1f, intensity));

            int level = Math.round(intensity * LEVELS);

            GameRenderer gr = client.gameRenderer;
            if (level == 0) {
                gr.clearPostEffect();
            } else {
                ((GameRendererInvokerMixin) (Object) gr).xapc$setPostEffect(LEVEL_IDS[level]);
            }
        });
    }
}