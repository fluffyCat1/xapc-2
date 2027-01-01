package com.xapc.utils;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.SingletonGeoAnimatable;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.util.GeckoLibUtil;
import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import com.xapc.client.render.MeleeWeaponRenderer;
import com.xapc.combat.HitscanResult;
import com.xapc.combat.HitscanSettings;
import com.xapc.combat.HitscanSystem;
import com.xapc.net.Package.AnimTriggerPacket;
import com.xapc.net.Package.PlayerAnimBroadcastPacket;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Базовый класс для оружия ближнего боя (биты, ножи и т.д.), без стрельбы/перезарядки/патронов.
 * Поддерживает 2-хитовое комбо (attack -> attack2), если второй клик успевает попасть
 * в окно комбо (comboWindowTicks()) после первого удара.
 *
 * Атака идёт по ЛКМ: MinecraftMixin#startAttack перехватывает вэнильную атаку и шлёт
 * MeleeAttackPacket на сервер, который вызывает serverAttack(...) отсюда.
 * ПКМ (use()) для атаки больше не используется.
 */
public abstract class MeleeWeaponsAbstractClass extends Item implements GeoItem, AnimatedHoldable {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // сколько тиков ещё идёт текущая анимация удара (блокирует новую атаку)
    public static final java.util.Map<WeaponKey, Integer> attackTicksMap = new java.util.HashMap<>();
    // сколько тиков осталось до фактического нанесения урона (windup)
    public static final java.util.Map<WeaponKey, Integer> attackWindupMap = new java.util.HashMap<>();
    // true = следующий успешный удар должен сыграть attack2 (комбо-финишер)
    public static final java.util.Map<WeaponKey, Boolean> comboStateMap = new java.util.HashMap<>();
    // окно, в течение которого комбо ещё живо; когда доходит до 0 - комбо сбрасывается на attack
    public static final java.util.Map<WeaponKey, Integer> comboResetTicksMap = new java.util.HashMap<>();
    public static final java.util.Map<UUID, Integer> equipTicksMap = new java.util.HashMap<>();
    public static final java.util.Map<UUID, Boolean> hadWeaponLastTick = new java.util.HashMap<>();

    public static final RawAnimation EQUIP = RawAnimation.begin().thenPlay("equip");
    public static final RawAnimation IDLE_FPS = RawAnimation.begin().thenLoop("idle");
    public static final RawAnimation IDLE_3RD = RawAnimation.begin().thenLoop("idle_3rd");
    public static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");
    public static final RawAnimation ATTACK2 = RawAnimation.begin().thenPlay("attack2");
    public static final RawAnimation ATTACK_3RD = RawAnimation.begin().thenPlay("idle_3rd");
    public static final RawAnimation ATTACK2_3RD = RawAnimation.begin().thenPlay("idle_3rd");

    public abstract SoundEvent getSwingSound();
    public abstract SoundEvent getHitSound();

    public float getSwingVolume() { return 1.0F; }
    public float getSwingPitch()  { return 1.0F; }

    public abstract float getMeleeDamage();
    public abstract float getComboMeleeDamage(); // урон второго удара комбо, обычно выше
    public abstract HitscanSettings getHitscanSettings();
    public abstract double getKnockbackStrength();

    public abstract int equipAnimationDurationTick();
    public abstract int attackAnimationDurationTick();   // длина всей анимации attack
    public abstract int attack2AnimationDurationTick();  // длина всей анимации attack2
    public abstract int attackWindupTicks();             // когда наносится урон внутри attack
    public abstract int attack2WindupTicks();             // когда наносится урон внутри attack2
    public abstract int comboWindowTicks();               // сколько тиков ждём второй клик после attack

    public abstract Identifier getEquipAnimationId();
    public abstract Identifier getIdleAnimationId();
    public abstract Identifier getAttackAnimationId();
    public abstract Identifier getAttack2AnimationId();

    public MeleeWeaponsAbstractClass(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    public static long instanceIdFor(UUID uuid) {
        return uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits();
    }

    public static void playWeaponSound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, net.minecraft.sounds.SoundSource.PLAYERS, volume, pitch);
    }

    public static void triggerAnimForPlayer(ServerPlayer player, long instanceId, String controller, String anim) {
        ServerPlayNetworking.send(player, new AnimTriggerPacket(player.getUUID(), instanceId, controller, anim, false));
    }

    public static void broadcastAnimTrigger(ServerPlayer player, long instanceId, String controller, String anim) {
        AnimTriggerPacket packet = new AnimTriggerPacket(player.getUUID(), instanceId, controller, anim, false);
        player.level().getServer().getPlayerList().getPlayers().forEach(p -> ServerPlayNetworking.send(p, packet));
    }

    public static void broadcastPlayerAnim(ServerPlayer player, Identifier animId) {
        PlayerAnimBroadcastPacket packet = new PlayerAnimBroadcastPacket(player.getUUID(), animId);
        player.level().getServer().getPlayerList().getPlayers().forEach(p -> ServerPlayNetworking.send(p, packet));
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private final Supplier<MeleeWeaponRenderer> renderer = Suppliers.memoize(() ->
                    new MeleeWeaponRenderer(MeleeWeaponsAbstractClass.this)
            );

            @Override
            @Nullable
            public MeleeWeaponRenderer getGeoItemRenderer() {
                return this.renderer.get();
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("base_controller", 3, state -> {
                    final ItemDisplayContext context = state.getData(DataTickets.ITEM_RENDER_PERSPECTIVE);

                    if (!context.firstPerson()) {
                        return PlayState.STOP;
                    }

                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player == null) return PlayState.STOP;

                    if ((state.isCurrentAnimation(ATTACK)
                            || state.isCurrentAnimation(ATTACK2)
                            || state.isCurrentAnimation(EQUIP))
                            && !state.controller().hasAnimationFinished()) {
                        return PlayState.CONTINUE;
                    }

                    return state.setAndContinue(IDLE_FPS);
                }).receiveTriggeredAnimations()
                        .triggerableAnim("equip", EQUIP)
                        .triggerableAnim("idle", IDLE_FPS)
                        .triggerableAnim("attack", ATTACK)
                        .triggerableAnim("attack2", ATTACK2)
        );

        controllers.add(new AnimationController<>("third_person_controller", 3, state -> {
                    final ItemDisplayContext context = state.getData(DataTickets.ITEM_RENDER_PERSPECTIVE);

                    if (context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                            && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
                        return PlayState.STOP;
                    }

                    if ((state.isCurrentAnimation(ATTACK_3RD) || state.isCurrentAnimation(ATTACK2_3RD))
                            && !state.controller().hasAnimationFinished()) {
                        return PlayState.CONTINUE;
                    }

                    return state.setAndContinue(IDLE_3RD);
                }).receiveTriggeredAnimations()
                        .triggerableAnim("attack_3rd", ATTACK_3RD)
                        .triggerableAnim("attack2_3rd", ATTACK2_3RD)
        );
    }

    /**
     * Точка входа для атаки по ЛКМ. Дергается из обработчика MeleeAttackPacket на сервере.
     */
    public static void serverAttack(ServerPlayer serverPlayer, InteractionHand hand) {
        ItemStack stack = serverPlayer.getItemInHand(hand);
        if (!(stack.getItem() instanceof MeleeWeaponsAbstractClass weapon)) {
            return;
        }
        weapon.performAttack(serverPlayer, stack);
    }

    private void performAttack(ServerPlayer serverPlayer, ItemStack stack) {
        WeaponKey key = WeaponKey.of(serverPlayer, stack);

        // пока идёт текущий удар - новая атака не проходит (это НЕ окно комбо, окно проверяется отдельно)
        if (attackTicksMap.getOrDefault(key, 0) > 0) {
            return;
        }

        long animId = instanceIdFor(serverPlayer.getUUID());
        boolean doCombo = comboStateMap.getOrDefault(key, false)
                && comboResetTicksMap.getOrDefault(key, 0) > 0;

        if (doCombo) {
            triggerAnimForPlayer(serverPlayer, animId, "base_controller", "attack2");
            broadcastAnimTrigger(serverPlayer, animId, "third_person_controller", "attack2_3rd");
            broadcastPlayerAnim(serverPlayer, getAttack2AnimationId());

            attackTicksMap.put(key, attack2AnimationDurationTick());
            attackWindupMap.put(key, Math.max(1, attack2WindupTicks()));
            pendingComboHit.put(key, true);

            comboStateMap.put(key, false);
            comboResetTicksMap.put(key, 0);
        } else {
            triggerAnimForPlayer(serverPlayer, animId, "base_controller", "attack");
            broadcastAnimTrigger(serverPlayer, animId, "third_person_controller", "attack_3rd");
            broadcastPlayerAnim(serverPlayer, getAttackAnimationId());

            attackTicksMap.put(key, attackAnimationDurationTick());
            attackWindupMap.put(key, Math.max(1, attackWindupTicks()));
            pendingComboHit.put(key, false);

            comboStateMap.put(key, true);
            comboResetTicksMap.put(key, comboWindowTicks());
        }

        playWeaponSound(serverPlayer, getSwingSound(), getSwingVolume(), getSwingPitch());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        // Атака теперь идёт по ЛКМ (см. MinecraftMixin#startAttack + MeleeAttackPacket).
        // ПКМ для оружия ближнего боя сейчас ничего не делает.
        return InteractionResult.PASS;
    }

    private static void applyForcedKnockback(LivingEntity target, Entity source, double strength) {
        double dx = target.getX() - source.getX();
        double dz = target.getZ() - source.getZ();

        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 1.0E-4) {
            dx = (Math.random() - Math.random()) * 0.01D;
            dz = (Math.random() - Math.random()) * 0.01D;
            dist = Math.sqrt(dx * dx + dz * dz);
        }
        dx /= dist;
        dz /= dist;

        Vec3 currentMotion = target.getDeltaMovement();

        Vec3 newMotion = new Vec3(
                currentMotion.x / 2.0D - dx * strength,
                target.onGround() ? Math.min(0.4D, currentMotion.y / 2.0D + strength) : currentMotion.y,
                currentMotion.z / 2.0D - dz * strength
        );

        target.setDeltaMovement(newMotion);

        if (target instanceof ServerPlayer hitPlayer) {
            hitPlayer.connection.send(
                    new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(hitPlayer)
            );
        }
    }

    private void performMeleeHit(ServerPlayer player, boolean isCombo) {
        List<HitscanResult> hits = HitscanSystem.trace(player, getHitscanSettings());
        for (HitscanResult hit : hits) {
            if (hit.hitSomething() && hit.hitEntity() != null) {
                var target = hit.hitEntity();
                float damage = isCombo ? getComboMeleeDamage() : getMeleeDamage();
                target.hurt(player.damageSources().playerAttack(player), damage);

                playWeaponSound(player, getHitSound(), 1.0F, 1.0F);

                if (target instanceof LivingEntity livingTarget && livingTarget.isAlive()) {
                    applyForcedKnockback(livingTarget, player, -getKnockbackStrength());
                }
                break;
            }
        }
    }

    /** Сброс патронов и кулдаунов игрока (новый матч, возрождение, выход). */
    public static void resetState(java.util.UUID uuid) {
        attackTicksMap.keySet().removeIf(k -> k.player().equals(uuid));
        attackWindupMap.keySet().removeIf(k -> k.player().equals(uuid));
        comboStateMap.keySet().removeIf(k -> k.player().equals(uuid));
        comboResetTicksMap.keySet().removeIf(k -> k.player().equals(uuid));
        pendingComboHit.keySet().removeIf(k -> k.player().equals(uuid));
        equipTicksMap.remove(uuid);
        hadWeaponLastTick.remove(uuid);
    }

    @Override
    public void inventoryTick(ItemStack itemStack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (!level.isClientSide() && owner instanceof ServerPlayer player) {
            UUID uuid = player.getUUID();
            WeaponKey key = WeaponKey.of(player, itemStack);
            long animId = instanceIdFor(uuid);
            ItemOwnerUtil.tagOwner(itemStack, uuid);

            if (slot == EquipmentSlot.MAINHAND) {
                int attackTicks = attackTicksMap.getOrDefault(key, 0);
                if (attackTicks > 0) {
                    attackTicksMap.put(key, attackTicks - 1);
                }

                int windup = attackWindupMap.getOrDefault(key, 0);
                if (windup > 0) {
                    windup--;
                    if (windup == 0) {
                        performMeleeHit(player, pendingComboHit.getOrDefault(key, false));
                        pendingComboHit.remove(key);
                    }
                    attackWindupMap.put(key, windup);
                }

                int comboReset = comboResetTicksMap.getOrDefault(key, 0);
                if (comboReset > 0) {
                    comboReset--;
                    comboResetTicksMap.put(key, comboReset);
                    if (comboReset == 0) {
                        comboStateMap.put(key, false);
                    }
                }

                boolean hadWeapon = hadWeaponLastTick.getOrDefault(uuid, false);
                if (!hadWeapon) {
                    triggerAnimForPlayer(player, animId, "base_controller", "equip");
                    broadcastPlayerAnim(player, getEquipAnimationId());
                    equipTicksMap.put(uuid, equipAnimationDurationTick());

                    comboStateMap.put(key, false);
                    comboResetTicksMap.put(key, 0);
                }

                int equipTicks = equipTicksMap.getOrDefault(uuid, 0);
                if (equipTicks > 0) {
                    equipTicksMap.put(uuid, equipTicks - 1);
                }

                hadWeaponLastTick.put(uuid, true);
            } else {
                if (attackTicksMap.getOrDefault(key, 0) > 0) attackTicksMap.put(key, 0);
                if (attackWindupMap.getOrDefault(key, 0) > 0) attackWindupMap.put(key, 0);
                comboStateMap.put(key, false);
                comboResetTicksMap.put(key, 0);
                pendingComboHit.remove(key);
                hadWeaponLastTick.put(uuid, false);
            }
        }
        super.inventoryTick(itemStack, level, owner, slot);
    }

    // отдельная карта: помечаем при старте удара, был ли это attack2, чтобы к моменту windup
    // (когда attackTicksMap уже мог измениться от нового клика) точно знать, какой урон наносить
    private static final java.util.Map<WeaponKey, Boolean> pendingComboHit = new java.util.HashMap<>();

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public boolean isPerspectiveAware() {
        return true;
    }
}