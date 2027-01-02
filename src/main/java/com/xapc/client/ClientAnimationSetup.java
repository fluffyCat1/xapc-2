package com.xapc.client;

import java.util.List;
import java.util.ArrayList;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.WeakHashMap;
import com.xapc.Xapc;
import com.xapc.utils.AnimatedHoldable;
import com.zigythebird.playeranim.animation.PlayerAnimResources;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.RawAnimation;
import com.zigythebird.playeranimcore.enums.PlayState;
import com.zigythebird.playeranimcore.event.MolangEvent;
import com.zigythebird.playeranimcore.molang.MolangLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

public final class ClientAnimationSetup {

    public static final Identifier BASE_LAYER_ID = Identifier.fromNamespaceAndPath("xapc", "animation");
    private static final Identifier FALLBACK_IDLE_3RD_ID = Identifier.fromNamespaceAndPath("xapc", "idle");

    private static final Map<Identifier, RawAnimation> IDLE_3RD_CACHE = new HashMap<>();
    private static final Map<String, RawAnimation> CHAINED_ANIM_CACHE = new HashMap<>();



    private ClientAnimationSetup() {}

    // длительность перехода между анимациями в тиках (20 тиков = 1 секунда)
    private static final int FADE_TICKS = 4;

    // когда пора начинать переход из действия обратно в idle
    private static final Map<PlayerAnimationController, PendingIdle> PENDING_IDLE = new WeakHashMap<>();

    private static final class PendingIdle {
        final WeakReference<Avatar> avatar;
        int ticks;

        PendingIdle(Avatar avatar, int ticks) {
            this.avatar = new WeakReference<>(avatar);
            this.ticks = ticks;
        }
    }

    public static void playWithFade(PlayerAnimationController controller, RawAnimation animation) {
        if (animation == null) return;
        PENDING_IDLE.remove(controller);
        controller.replaceAnimationWithFade(new ArmFadeModifier(FADE_TICKS, false), animation);
    }

    /** Действие, после которого руки плавно возвращаются в idle, пока действие ещё доигрывает. */
    public static void playAction(PlayerAnimationController controller, RawAnimation chain,
                                  Animation action, Avatar avatar) {
        playWithFade(controller, chain);
        int ticks = (int) action.length() - FADE_TICKS;
        if (ticks > 0) {
            PENDING_IDLE.put(controller, new PendingIdle(avatar, ticks));
        }
    }

    // пока идёт перекат, другие анимации не должны его сбивать
    private static final Map<PlayerAnimationController, RollLock> ROLL_LOCKS = new WeakHashMap<>();

    private static final class RollLock {
        final int length;
        final WeakReference<Avatar> avatar;
        int passed;
        Runnable later;      // что пришло во время переката (например, перезарядка)
        int laterAt;         // на каком тике переката пришло
        int laterLength;

        RollLock(int length, Avatar avatar) {
            this.length = length;
            this.avatar = new WeakReference<>(avatar);
        }
    }

    public static boolean isRolling(PlayerAnimationController controller) {
        return ROLL_LOCKS.containsKey(controller);
    }

    /** Перекат доигрывает до конца и держит последний кадр, idle начинается только после него. */
    public static void playRoll(PlayerAnimationController controller, Animation roll, Avatar avatar) {
        playWithFade(controller, RawAnimation.begin().then(roll, Animation.LoopType.HOLD_ON_LAST_FRAME));
        ROLL_LOCKS.put(controller, new RollLock((int) Math.ceil(roll.length()), avatar));
    }

    /** Откладывает анимацию до конца переката. Хранится только последняя. */
    public static void playAfterRoll(PlayerAnimationController controller, int lengthTicks, Runnable play) {
        RollLock lock = ROLL_LOCKS.get(controller);
        lock.later = play;
        lock.laterAt = lock.passed;
        lock.laterLength = lengthTicks;
    }

    private static void tickRollLocks() {
        List<Runnable> ready = new ArrayList<>();
        Iterator<Map.Entry<PlayerAnimationController, RollLock>> it = ROLL_LOCKS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<PlayerAnimationController, RollLock> entry = it.next();
            RollLock lock = entry.getValue();
            if (++lock.passed < lock.length) continue;

            it.remove();
            // проигрываем отложенное, только если действие ещё не успело закончиться
            if (lock.later != null && lock.laterLength > lock.passed - lock.laterAt) {
                ready.add(lock.later);
                continue;
            }
            Avatar avatar = lock.avatar.get();
            if (avatar != null) {
                PlayerAnimationController controller = entry.getKey();
                ready.add(() -> playWithFade(controller, getIdle3rdAnimation(avatar)));
            }
        }
        ready.forEach(Runnable::run);
    }

    private static void registerIdleReturn() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.isPaused()) return;
            tickRollLocks();
            Iterator<Map.Entry<PlayerAnimationController, PendingIdle>> it = PENDING_IDLE.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<PlayerAnimationController, PendingIdle> entry = it.next();
                PendingIdle pending = entry.getValue();
                if (--pending.ticks > 0) continue;

                it.remove();
                Avatar avatar = pending.avatar.get();
                if (avatar == null || !entry.getKey().isActive()) continue;
                RawAnimation idle = getIdle3rdAnimation(avatar);
                if (idle != null) {
                    entry.getKey().replaceAnimationWithFade(new ArmFadeModifier(FADE_TICKS, true), idle);
                }
            }
        });
    }

    public static boolean isIdle(RawAnimation animation) {
        return animation != null && IDLE_3RD_CACHE.containsValue(animation);
    }

    public static void register() {
        registerAnimationLayer();
        registerMolangQueries();
        registerIdleReturn();
    }

    private static void registerAnimationLayer() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(BASE_LAYER_ID, 1100,
                player -> new PlayerAnimationController(player,
                        // idle запускает только GenericAnimations, иначе он стартует раньше equip
                        (controller, state, animSetter) -> PlayState.STOP
                )
        );
    }

    private static void registerMolangQueries() {
        MolangEvent.MOLANG_EVENT.register((controller, engine, queryBinding) -> {
            if (controller instanceof PlayerAnimationController playerController) {
                MolangLoader.setDoubleQuery(queryBinding, "aim_pitch", ctrl -> {
                    Avatar avatar = playerController.getAvatar();
                    return avatar.getViewXRot(1.0F);
                });
            }
        });
    }

    private static Identifier resolveIdleId(Avatar avatar) {
        ItemStack stack = avatar.getItemBySlot(EquipmentSlot.MAINHAND);
        Identifier resolved = FALLBACK_IDLE_3RD_ID;
        if (stack.getItem() instanceof AnimatedHoldable holdable) {
            Identifier custom = holdable.getIdleAnimationId();
            if (custom != null) resolved = custom;
        }
        return resolved;
    }

    public static RawAnimation getChainedWithIdle(Identifier actionId, Animation actionAnim, Avatar avatar) {
        Identifier idleId = resolveIdleId(avatar);
        String cacheKey = actionId + "|" + idleId;

        return CHAINED_ANIM_CACHE.computeIfAbsent(cacheKey, key -> {
            RawAnimation chain = RawAnimation.begin().then(actionAnim, Animation.LoopType.PLAY_ONCE);
            Animation idleAnim = PlayerAnimResources.getAnimation(idleId);
            if (idleAnim != null) {
                chain = chain.thenLoop(idleAnim);
            }
            return chain;
        });
    }

    public static RawAnimation getIdle3rdAnimation(Avatar avatar) {
        Identifier idleId = resolveIdleId(avatar);
        return IDLE_3RD_CACHE.computeIfAbsent(idleId, id ->
                PlayerAnimResources.hasAnimation(id)
                        ? RawAnimation.begin().then(PlayerAnimResources.getAnimation(id), Animation.LoopType.LOOP)
                        : null
        );
    }

    public static RawAnimation getChainedWithIdle(Identifier actionId, Animation actionAnim) {
        return CHAINED_ANIM_CACHE.computeIfAbsent(String.valueOf(actionId), id -> {
            RawAnimation chain = RawAnimation.begin().then(actionAnim, Animation.LoopType.PLAY_ONCE);
            Animation idleAnim = PlayerAnimResources.getAnimation(FALLBACK_IDLE_3RD_ID);
            if (idleAnim != null) {
                chain = chain.thenLoop(idleAnim);
            }
            return chain;
        });
    }
}