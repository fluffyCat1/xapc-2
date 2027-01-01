package com.xapc.match;

import com.xapc.utils.GrenadesAbstractClass;
import com.xapc.utils.MeleeWeaponsAbstractClass;
import com.xapc.utils.WeaponsAbstractClass;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

/** Командный бой: кто первый набрал нужное число убийств. Всё состояние живёт на сервере. */
public final class MatchManager {

    public enum Side {
        RED("red", "xapc_red", "Красные", ChatFormatting.RED),
        BLUE("blue", "xapc_blue", "Синие", ChatFormatting.BLUE);

        final String id;
        final String teamName;
        final String title;
        final ChatFormatting color;

        Side(String id, String teamName, String title, ChatFormatting color) {
            this.id = id;
            this.teamName = teamName;
            this.title = title;
            this.color = color;
        }
    }

    private static final Map<UUID, Side> sides = new HashMap<>();
    private static final Map<UUID, PlayerClass> classes = new HashMap<>();
    private static final Properties spawns = new Properties();

    private static boolean running = false;
    private static int killLimit = 20;
    private static int redScore = 0;
    private static int blueScore = 0;
    private static int hudTimer = 0;

    private MatchManager() {}

    // ================= точки спавна =================

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("xapc_spawns.properties");
    }

    public static void loadSpawns() {
        spawns.clear();
        if (!Files.exists(file())) return;
        try (Reader reader = Files.newBufferedReader(file())) {
            spawns.load(reader);
        } catch (IOException e) {
            com.xapc.Xapc.LOGGER.error("Не удалось прочитать точки спавна", e);
        }
    }

    /** @return false, если точку не удалось сохранить на диск. */
    public static boolean setSpawn(String name, ServerPlayer player) {
        spawns.setProperty(name, player.getX() + " " + player.getY() + " " + player.getZ()
                + " " + player.getYRot() + " " + player.getXRot());
        try (Writer writer = Files.newBufferedWriter(file())) {
            spawns.store(writer, "xapc spawns (overworld)");
            return true;
        } catch (IOException e) {
            com.xapc.Xapc.LOGGER.error("Не удалось сохранить точки спавна", e);
            return false;
        }
    }

    private static void teleport(MinecraftServer server, ServerPlayer player, String spawnName) {
        String value = spawns.getProperty(spawnName);
        if (value == null) return;
        String[] p = value.split(" ");
        player.teleportTo(server.overworld(),
                Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]),
                Set.of(), Float.parseFloat(p[3]), Float.parseFloat(p[4]), true);
    }

    // ================= матч =================

    public static boolean isRunning() {
        return running;
    }

    /** @return текст ошибки или null, если матч начался. */
    public static String start(MinecraftServer server, int limit) {
        if (running) return "Матч уже идёт";
        if (!spawns.containsKey("red") || !spawns.containsKey("blue")) {
            return "Сначала поставьте точки: /xapc setspawn red и /xapc setspawn blue";
        }

        sides.clear();
        redScore = 0;
        blueScore = 0;
        killLimit = limit;
        running = true;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isSpectator()) join(server, player);
        }
        broadcast(server, Component.literal("Матч начался! Играем до " + limit + " убийств. V — выбор класса"));
        return null;
    }

    public static void join(MinecraftServer server, ServerPlayer player) {
        if (!running || sides.containsKey(player.getUUID())) return;

        long red = sides.values().stream().filter(s -> s == Side.RED).count();
        Side side = red <= sides.size() - red ? Side.RED : Side.BLUE;
        sides.put(player.getUUID(), side);

        Scoreboard board = server.getScoreboard();
        board.addPlayerToTeam(player.getScoreboardName(), team(board, side));

        spawn(server, player);
        player.sendSystemMessage(Component.literal("Ваша команда: " + side.title).withStyle(side.color));
    }

    private static PlayerTeam team(Scoreboard board, Side side) {
        PlayerTeam team = board.getPlayerTeam(side.teamName);
        if (team == null) team = board.addPlayerTeam(side.teamName);
        team.setAllowFriendlyFire(false);
        team.setColor(side.color);
        return team;
    }

    private static void spawn(MinecraftServer server, ServerPlayer player) {
        Side side = sides.get(player.getUUID());
        if (side == null) return;
        teleport(server, player, side.id);
        giveKit(player);
        player.setHealth(player.getMaxHealth());
    }

    /** Очищает инвентарь, сбрасывает патроны/кулдауны и выдаёт набор класса. */
    private static void giveKit(ServerPlayer player) {
        clearKit(player);
        PlayerClass playerClass = classes.getOrDefault(player.getUUID(), PlayerClass.ASSAULT);
        for (Item item : playerClass.kit()) {
            player.getInventory().add(new ItemStack(item));
        }
    }

    private static void clearKit(ServerPlayer player) {
        player.getInventory().clearContent();
        resetWeaponState(player.getUUID());
    }

    private static void resetWeaponState(UUID uuid) {
        WeaponsAbstractClass.resetState(uuid);
        MeleeWeaponsAbstractClass.resetState(uuid);
        GrenadesAbstractClass.resetState(uuid);
    }

    public static void selectClass(ServerPlayer player, PlayerClass playerClass) {
        classes.put(player.getUUID(), playerClass);
        // во время матча класс меняется только после смерти, чтобы нельзя было пополнять патроны
        String when = running && sides.containsKey(player.getUUID()) ? " (со следующего возрождения)" : "";
        player.sendSystemMessage(Component.literal("Класс: " + playerClass.title + when));
    }

    public static void onDeath(MinecraftServer server, ServerPlayer victim, ServerPlayer killer) {
        if (!running || killer == null || killer == victim) return;
        Side victimSide = sides.get(victim.getUUID());
        Side killerSide = sides.get(killer.getUUID());
        if (victimSide == null || killerSide == null || victimSide == killerSide) return;

        if (killerSide == Side.RED) redScore++;
        else blueScore++;

        if (redScore >= killLimit || blueScore >= killLimit) {
            broadcast(server, Component.literal("Победили " + killerSide.title + "! " + score())
                    .withStyle(killerSide.color));
            stop(server);
        }
    }

    public static void onRespawn(MinecraftServer server, ServerPlayer player) {
        if (running) spawn(server, player);
    }

    public static void onDisconnect(MinecraftServer server, ServerPlayer player) {
        if (sides.remove(player.getUUID()) != null) {
            clearKit(player);
            leaveTeam(server, player);
        } else {
            resetWeaponState(player.getUUID());
        }
    }

    private static void leaveTeam(MinecraftServer server, ServerPlayer player) {
        Scoreboard board = server.getScoreboard();
        PlayerTeam team = board.getPlayersTeam(player.getScoreboardName());
        if (team != null && team.getName().startsWith("xapc_")) {
            board.removePlayerFromTeam(player.getScoreboardName(), team);
        }
    }

    public static void stop(MinecraftServer server) {
        if (!running) return;
        running = false;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (sides.containsKey(player.getUUID())) {
                clearKit(player);
                leaveTeam(server, player);
                if (player.isAlive()) teleport(server, player, "lobby");
            }
        }
        sides.clear();
    }

    public static String score() {
        return "Красные " + redScore + " : " + blueScore + " Синие (до " + killLimit + ")";
    }

    public static void tick(MinecraftServer server) {
        if (!running || ++hudTimer < 20) return;
        hudTimer = 0;
        Component text = Component.literal(score());
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendOverlayMessage(text);
        }
    }

    /** При остановке сервера / выходе из мира. */
    public static void shutdown() {
        running = false;
        sides.clear();
        classes.clear();
    }

    private static void broadcast(MinecraftServer server, Component text) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.sendSystemMessage(text);
        }
    }
}
