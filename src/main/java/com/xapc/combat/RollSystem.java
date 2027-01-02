package com.xapc.combat;

import com.xapc.net.Package.RollPacket;
import com.xapc.utils.WeaponsAbstractClass;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Перекат. Все времена в тиках (20 тиков = 1 секунда). */
public final class RollSystem {
    public static final int INVULNERABLE_START = 2; // через 0.1 с после начала переката
    public static final int INVULNERABLE_TICKS = 5; // длится 0.25 с (с 0.1 по 0.35 с)
    public static final int ROLL_TICKS = 21;        // длина анимации roll, около 1 с
    public static final int AFTER_TICKS = 6;        // задержка атак после переката, 0.3 с
    public static final int COOLDOWN_TICKS = 30;    // между перекатами, 1.5 с
    public static final double SPEED = 0.55;        // блоков за тик во время рывка
    public static final int DASH_TICKS = 8;          // сколько тиков длится рывок (всего около 5 блоков)

    private static final Map<UUID, Long> LAST_ROLL = new HashMap<>();

    private RollSystem() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(RollPacket.TYPE, RollPacket.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RollPacket.TYPE, (payload, context) ->
                context.server().execute(() -> roll(context.player(), payload.back())));

        // false = урон отменяется. Урон от /kill и пустоты проходит всегда
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer player
                        && ticksSinceRoll(player) >= INVULNERABLE_START
                        && ticksSinceRoll(player) < INVULNERABLE_START + INVULNERABLE_TICKS
                        && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)));
    }

    private static void roll(ServerPlayer player, boolean back) {
        if (!player.isAlive() || player.isSpectator() || player.isUsingItem()) return;
        // небольшой допуск на неравномерный пинг
        if (ticksSinceRoll(player) < COOLDOWN_TICKS - 4) return;

        LAST_ROLL.put(player.getUUID(), player.level().getGameTime());
        WeaponsAbstractClass.broadcastPlayerAnim(player, Identifier.fromNamespaceAndPath("xapc", back ? "roll_back" : "roll"));
    }

    private static long ticksSinceRoll(Player player) {
        Long start = LAST_ROLL.get(player.getUUID());
        if (start == null) return Long.MAX_VALUE;
        long passed = player.level().getGameTime() - start;
        return passed < 0 ? Long.MAX_VALUE : passed;
    }

    /** Нельзя атаковать во время переката и сразу после него. */
    public static boolean blocksAttack(Player player) {
        return ticksSinceRoll(player) < ROLL_TICKS + AFTER_TICKS;
    }
}
