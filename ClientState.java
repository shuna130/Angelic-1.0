package com.angelic.client;

import com.angelic.ClientConfig;
import com.angelic.Net;
import com.angelic.Race;
import net.minecraft.nbt.CompoundTag;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Состояние клиента. Загружается только на клиенте. */
public final class ClientState {
    public static CompoundTag data = new CompoundTag();
    public static final Map<UUID, Net.Visual> VISUALS = new HashMap<>();
    public static final Map<UUID, long[]> PULSE = new HashMap<>();
    public static int announceRace = -1, announceTicks = 0, selected = 0, chargeTicks = 0, flashTicks = 0, flashColor = 0xFFFFFF;

    public static final int ROULETTE = 130, ROULETTE_RESULT = 34;
    public static int rouletteTicks = 0, rouletteRace = -1, lastTickIdx = -1;
    public static int[] deck = new int[40];
    public static long dashReady = 0;

    public static boolean rouletteActive() { return rouletteTicks > 0; }

    /** Рулетка: колода карточек, в нужной позиции лежит выпавшая раса. */
    public static void announce(int race) {
        if (!ClientConfig.ANNOUNCE.get()) return;
        java.util.Random rnd = new java.util.Random();
        int group = race / 8;
        double[] w = new double[8];
        double sum = 0;
        for (int i = 0; i < 8; i++) { w[i] = Math.pow(Race.values()[group * 8 + i].chance, 0.45); sum += w[i]; }
        for (int i = 0; i < deck.length; i++) {
            double x = rnd.nextDouble() * sum;
            int k = 0;
            while (k < 7 && x > w[k]) { x -= w[k]; k++; }
            deck[i] = group * 8 + k;
        }
        deck[ROULETTE_RESULT] = race;
        rouletteRace = race;
        rouletteTicks = ROULETTE;
        lastTickIdx = -1;
    }

    /** Раса игрока по UUID (сервер присылает расы всех игроков онлайн), -1 если неизвестно. */
    public static int raceOf(String id) {
        CompoundTag pr = data.getCompound("pr");
        return pr.contains(id) ? pr.getInt(id) : -1;
    }

    public static int race() { return data.contains("race") ? data.getInt("race") : -1; }

    public static CompoundTag progress() { return data.getCompound("races").getCompound("r" + race()); }

    public static void onCast(UUID id, int race, int kind) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.level == null) return;
        PULSE.put(id, new long[]{mc.level.getGameTime(), kind});
        if (kind == 1 && mc.player != null && mc.player.getUUID().equals(id) && ClientConfig.EFFECTS.get()) {
            flashTicks = 24;
            flashColor = Race.values()[race].color;
        }
    }

    /** 0..1: взмах крыльев после способности. */
    public static float pulseEnv(UUID id, float now) {
        long[] p = PULSE.get(id);
        if (p == null) return 0;
        float age = now - p[0], dur = p[1] == 1 ? 50 : 16;
        if (age < 0 || age > dur) return 0;
        float f = age / dur;
        return (float) Math.pow(1 - f, 1.5) * Math.min(1f, age / 2f);
    }
}
