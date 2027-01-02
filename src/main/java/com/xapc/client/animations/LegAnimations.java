package com.xapc.client.animations;

import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.SpeedModifier;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.enums.PlayState;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

/** Нижний слой: ходьба и прыжки, общие для всего оружия. */
public final class LegAnimations {
    private static final Identifier LAYER_ID = Identifier.fromNamespaceAndPath("xapc", "legs");
    private static final String[] JUMPS = {"jump", "jump2", "jump3"};
    private static final int FADE_TICKS = 4;
    private static final double NORMAL_SPEED = 0.216; // блоков за тик, при ней walk играет как в Blockbench

    private static final Map<AbstractClientPlayer, State> STATES = new WeakHashMap<>();

    private static final class State {
        String current;   // что сейчас играет на слое, null = ничего
        int airTicks;
        int stopTicks;    // сколько тиков осталось до конца затухания
        SpeedModifier speed;
        float walkSpeed = 1.0F;
    }

    private LegAnimations() {}

    public static void register() {
        // приоритет ниже, чем у слоя оружия (1100): руки и корпус оружия главнее
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(LAYER_ID, 900,
                player -> new PlayerAnimationController(player,
                        (controller, state, animSetter) -> PlayState.STOP));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null || client.isPaused()) return;
            for (AbstractClientPlayer player : client.level.players()) {
                tick(player);
            }
        });
    }

    private static void tick(AbstractClientPlayer player) {
        if (!(PlayerAnimationAccess.getPlayerAnimationLayer(player, LAYER_ID)
                instanceof PlayerAnimationController controller)) return;
        State state = STATES.computeIfAbsent(player, p -> new State());

        boolean special = player.isSpectator() || player.isPassenger() || player.isInWater()
                || player.isFallFlying() || player.isSleeping() || player.getAbilities().flying;
        state.airTicks = (special || player.onGround()) ? 0 : state.airTicks + 1;

        double dx = player.getX() - player.xo;
        double dz = player.getZ() - player.zo;
        boolean rising = player.getY() - player.yo > 0.1;

        if (special) {
            stop(controller, state);
        } else if (state.airTicks > 0) {
            boolean jumping = state.current != null && state.current.startsWith("jump");
            // при прыжке сразу, при падении с края чуть позже, чтобы не дёргалось на ступеньках
            if (!jumping && (rising || state.airTicks >= 5)) {
                String jump = JUMPS[ThreadLocalRandom.current().nextInt(JUMPS.length)];
                play(controller, state, jump, Animation.LoopType.HOLD_ON_LAST_FRAME);
            }
        } else if (dx * dx + dz * dz > 0.0025) {
            // идём ли мы против направления взгляда
            double yaw = Math.toRadians(player.getYRot());
            double forward = (-Math.sin(yaw) * dx + Math.cos(yaw) * dz) / Math.sqrt(dx * dx + dz * dz);
            String walk = forward < -0.3 ? "walk_back" : "walk";
            if (!walk.equals(state.current)) {
                play(controller, state, walk, Animation.LoopType.LOOP);
            }
            // скорость анимации плавно следует за скоростью игрока
            float target = (float) Math.max(0.4, Math.min(2.5, Math.sqrt(dx * dx + dz * dz) / NORMAL_SPEED));
            state.walkSpeed += (target - state.walkSpeed) * 0.3F;
            if (state.speed != null) state.speed.speed = state.walkSpeed;
        } else {
            stop(controller, state);
        }

        if (state.stopTicks > 0 && --state.stopTicks == 0) {
            controller.stop();
            controller.removeAllModifiers();
        }
    }

    private static void play(PlayerAnimationController controller, State state,
                             String name, Animation.LoopType loop) {
        Identifier id = Identifier.fromNamespaceAndPath("xapc", name);
        if (!PlayerAnimResources.hasAnimation(id)) return;

        state.current = name;
        state.stopTicks = 0;
        controller.removeAllModifiers();
        controller.replaceAnimationWithFade(
                AbstractFadeModifier.standardFadeIn(FADE_TICKS, EasingType.EASE_IN_OUT_SINE),
                RawAnimation.begin().then(PlayerAnimResources.getAnimation(id), loop));

        // модификатор скорости должен стоять первым в цепочке
        state.speed = new SpeedModifier(name.startsWith("walk") ? state.walkSpeed : 1.0F);
        controller.addModifier(state.speed, 0);
    }

    private static void stop(PlayerAnimationController controller, State state) {
        if (state.current == null) return;
        state.current = null;
        state.stopTicks = FADE_TICKS;
        controller.addModifierLast(
                AbstractFadeModifier.standardFadeOut(FADE_TICKS + 1, EasingType.EASE_IN_OUT_SINE));
    }
}
