package com.angelic;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class Commands {
    /** кому -> (от кого -> время истечения) */
    private static final Map<UUID, Map<UUID, Long>> REQ = new HashMap<>();
    private static final List<String> NAMES = List.of("angel", "guardian", "cherub", "death", "fallen", "seraph", "archangel", "throne",
            "demon", "shadow", "flame", "soul", "abyss", "blood", "ancient", "hell",
            "zombie", "skeleton", "ghost", "ghoul", "lich", "knight", "oldundead", "king",
            "wind", "plant", "water", "earth", "fire", "lightning", "ice", "crystal");
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private static void say(ServerPlayer p, String key, Object... args) {
        p.sendSystemMessage(Component.translatable(key, args));
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(literal("angel")
                .then(literal("ally")
                        .then(literal("add").then(argument("player", EntityArgument.player()).executes(c -> add(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player")))))
                        .then(literal("accept").then(argument("player", EntityArgument.player()).executes(c -> answer(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player"), true))))
                        .then(literal("deny").then(argument("player", EntityArgument.player()).executes(c -> answer(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player"), false))))
                        .then(literal("remove").then(argument("name", StringArgumentType.word()).executes(c -> remove(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name")))))
                        .then(literal("list").executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            CompoundTag a = PlayerData.root(p).getCompound("allies");
                            say(p, "msg.angelic.allies", String.join(", ", a.getAllKeys().stream().map(a::getString).toList()));
                            return 1;
                        }))
                        .then(literal("clear").executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            CompoundTag a = PlayerData.root(p).getCompound("allies");
                            for (String id : new ArrayList<>(a.getAllKeys())) remove(p, a.getString(id));
                            return 1;
                        })))
                .then(literal("exchange").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); PlayerData.exchange(p); Net.sync(p); return 1; }))
                .then(literal("reset")
                        .executes(c -> { say(c.getSource().getPlayerOrException(), "msg.angelic.reset_confirm"); return 1; })
                        .then(literal("confirm").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); PlayerData.reset(p); Net.sync(p); return 1; })))
                .then(literal("points").requires(s -> s.hasPermission(2))
                        .then(literal("add").then(argument("player", EntityArgument.player()).then(argument("amount", IntegerArgumentType.integer(1, 10000)).executes(c -> {
                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                            CompoundTag r = PlayerData.root(p);
                            r.putInt("points", r.getInt("points") + IntegerArgumentType.getInteger(c, "amount"));
                            Net.sync(p);
                            return 1;
                        })))))
                .then(literal("race").requires(s -> s.hasPermission(2) || s.getServer().isSingleplayer())
                        .then(literal("set").then(argument("race", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(NAMES, b))
                                .executes(c -> setRace(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "race")))
                                .then(argument("player", EntityArgument.player())
                                        .executes(c -> setRace(EntityArgument.getPlayer(c, "player"), StringArgumentType.getString(c, "race"))))))
                        .then(literal("remove")
                                .executes(c -> { ServerEvents.setRace(c.getSource().getPlayerOrException(), -1); return 1; })
                                .then(argument("player", EntityArgument.player()).executes(c -> { ServerEvents.setRace(EntityArgument.getPlayer(c, "player"), -1); return 1; })))));
    }

    /** Раса по имени (angel..throne) или по номеру 1..8 из таблицы. */
    private static int setRace(ServerPlayer p, String arg) {
        int id = NAMES.indexOf(arg.toLowerCase(Locale.ROOT));
        if (id < 0) {
            try { id = Integer.parseInt(arg) - 1; } catch (NumberFormatException ignored) { id = -1; }
        }
        if (id < 0 || id > 31) { p.sendSystemMessage(Component.literal("Раса: 1-32 или " + String.join(", ", NAMES))); return 0; }
        ServerEvents.setRace(p, id);
        Net.announce(p, id);
        return 1;
    }

    public static List<String> incoming(ServerPlayer p) {
        List<String> out = new ArrayList<>();
        Map<UUID, Long> m = REQ.get(p.getUUID());
        if (m == null) return out;
        long now = System.currentTimeMillis();
        m.entrySet().removeIf(e -> e.getValue() < now);
        for (UUID from : m.keySet()) {
            ServerPlayer s = p.server.getPlayerList().getPlayer(from);
            if (s != null) out.add(s.getGameProfile().getName());
        }
        return out;
    }

    private static int add(ServerPlayer from, ServerPlayer to) throws CommandSyntaxException {
        if (from == to) { say(from, "msg.angelic.self"); return 0; }
        long now = System.currentTimeMillis();
        if (now - LAST.getOrDefault(from.getUUID(), 0L) < 10_000) { say(from, "msg.angelic.wait"); return 0; }
        LAST.put(from.getUUID(), now);
        REQ.computeIfAbsent(to.getUUID(), k -> new HashMap<>()).put(from.getUUID(), now + 120_000);
        say(from, "msg.angelic.sent", to.getGameProfile().getName());
        say(to, "msg.angelic.request", from.getGameProfile().getName());
        Net.sync(to);
        return 1;
    }

    private static int answer(ServerPlayer me, ServerPlayer from, boolean yes) {
        Map<UUID, Long> m = REQ.get(me.getUUID());
        Long until = m == null ? null : m.remove(from.getUUID());
        if (until == null || until < System.currentTimeMillis()) { say(me, "msg.angelic.no_request"); return 0; }
        if (yes) {
            put(me, from);
            put(from, me);
            say(from, "msg.angelic.accepted", me.getGameProfile().getName());
        }
        say(me, yes ? "msg.angelic.accepted" : "msg.angelic.denied", from.getGameProfile().getName());
        Net.sync(me);
        return 1;
    }

    private static void put(ServerPlayer a, ServerPlayer b) {
        CompoundTag root = PlayerData.root(a);
        CompoundTag allies = root.getCompound("allies");
        allies.putString(b.getUUID().toString(), b.getGameProfile().getName());
        root.put("allies", allies);
        Net.sync(a);
    }

    private static int remove(ServerPlayer me, String name) {
        CompoundTag mine = PlayerData.root(me).getCompound("allies");
        for (String id : new ArrayList<>(mine.getAllKeys())) {
            if (!mine.getString(id).equalsIgnoreCase(name)) continue;
            mine.remove(id);
            ServerPlayer other = me.server.getPlayerList().getPlayer(UUID.fromString(id));
            if (other != null) {
                PlayerData.root(other).getCompound("allies").remove(me.getUUID().toString());
                Net.sync(other);
            }
            Net.sync(me);
            say(me, "msg.angelic.removed", name);
            return 1;
        }
        return 0;
    }
}
