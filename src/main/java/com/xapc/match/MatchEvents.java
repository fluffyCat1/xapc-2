package com.xapc.match;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.mojang.brigadier.exceptions.CommandSyntaxException;

public final class MatchEvents {

    private MatchEvents() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> MatchManager.loadSpawns());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            MatchManager.stop(server);
            MatchManager.shutdown();
        });
        ServerTickEvents.END_SERVER_TICK.register(MatchManager::tick);

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer victim) {
                ServerPlayer killer = source.getEntity() instanceof ServerPlayer p ? p : null;
                MatchManager.onDeath(victim.level().getServer(), victim, killer);
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                MatchManager.onRespawn(newPlayer.level().getServer(), newPlayer));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                MatchManager.onDisconnect(server, handler.getPlayer()));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            var root = Commands.literal("xapc");

            var setspawn = Commands.literal("setspawn")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
            for (String name : new String[]{"red", "blue", "lobby"}) {
                setspawn.then(Commands.literal(name).executes(ctx -> setSpawn(ctx.getSource(), name)));
            }
            root.then(setspawn);

            root.then(Commands.literal("start")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .executes(ctx -> start(ctx.getSource(), 20))
                    .then(Commands.argument("kills", IntegerArgumentType.integer(1, 500))
                            .executes(ctx -> start(ctx.getSource(),
                                    IntegerArgumentType.getInteger(ctx, "kills")))));

            root.then(Commands.literal("stop")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .executes(ctx -> {
                        MatchManager.stop(ctx.getSource().getServer());
                        return reply(ctx.getSource(), "Матч остановлен");
                    }));

            root.then(Commands.literal("join").executes(ctx -> {
                if (!MatchManager.isRunning()) return reply(ctx.getSource(), "Сейчас матч не идёт");
                MatchManager.join(ctx.getSource().getServer(), ctx.getSource().getPlayerOrException());
                return 1;
            }));

            root.then(Commands.literal("score").executes(ctx -> reply(ctx.getSource(), MatchManager.score())));

            var classNode = Commands.literal("class");
            for (PlayerClass playerClass : PlayerClass.values()) {
                classNode.then(Commands.literal(playerClass.id).executes(ctx -> {
                    MatchManager.selectClass(ctx.getSource().getPlayerOrException(), playerClass);
                    return 1;
                }));
            }
            root.then(classNode);

            dispatcher.register(root);
        });
    }

    private static int setSpawn(CommandSourceStack source, String name) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (player.level() != source.getServer().overworld()) {
            return reply(source, "Пока точки можно ставить только в обычном мире");
        }
        return reply(source, MatchManager.setSpawn(name, player)
                ? "Точка " + name + " сохранена"
                : "Точка поставлена, но не записалась на диск (см. лог)");
    }

    private static int start(CommandSourceStack source, int kills) {
        String error = MatchManager.start(source.getServer(), kills);
        return error == null ? 1 : reply(source, error);
    }

    private static int reply(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }
}
