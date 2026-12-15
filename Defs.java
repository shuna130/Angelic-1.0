package com.angelic;

import static com.angelic.D.T.*;

/** Таблицы способностей UNDEAD (расы 16-23) и SPIRITUAL (24-31). Перезарядки лежат в Abilities.COOLDOWN. */
final class Defs {
    private static final D[][] ALL = new D[16][];

    static {
        // ---------- UNDEAD ----------
        ALL[0] = new D[]{D.of(MELEE, 4).range(4.5), D.of(WAVE, 2).dist(3).rad(3).poison(60), D.of(MELEE, 4).range(4.5).poison(40), D.of(TARGET, 0).hold(30).range(16),
                D.of(AREA, 6).rad(3).poison(40), D.of(TARGET, 2).hold(40).range(14), D.of(SUMMON, 0).sum(3, 0, 240)};
        ALL[1] = new D[]{D.of(SHOT, 4).rad(1.6), D.of(MELEE, 6).range(5), D.of(TARGET, 0).hold(30).range(16), D.of(SHIELD, 0).factor(0.5f, 60).front(),
                D.of(SHOT, 1).count(5).rad(1.2), D.of(BLINK, 0).dist(4), D.of(RAIN, 1.6f).count(10).rad(3.2)};
        ALL[2] = new D[]{D.of(SHOT, 4).rad(1.6), D.of(INVIS, 0).ticks(40), D.of(DASH, 2).dist(5), D.of(AREA, 2).rad(3).slow(40),
                D.of(PULL, 0).pull(0.8).range(12), D.of(SHIELD, 0).absorb(6, 40).noAtk(), D.of(ZONE_SELF, 1.75f).rad(6).count(8).step(20)};
        ALL[3] = new D[]{D.of(MELEE, 4), D.of(DASH, 4).dist(5), D.of(MELEE, 4).selfHeal(1), D.of(AREA, 0).rad(5).knock(1.4).slow(30),
                D.of(MELEE, 6), D.of(BUFF, 0).speed(80).first(2), D.of(BUFF, 0).reap(0, 6, 1, 160)};
        ALL[4] = new D[]{D.of(SHOT, 6).rad(1.8), D.of(TARGET, 0).weak(60).range(16), D.of(AREA_AIM, 6).rad(2.5), D.of(TARGET, 4).slow(40).range(16),
                D.of(SUMMON, 0).sum(0, 1, 200), D.of(TARGET, 4).selfHeal(2).range(14), D.of(SUMMON, 0).sum(1, 2, 240)};
        ALL[5] = new D[]{D.of(MELEE, 6).range(5), D.of(DASH, 4).dist(5).knock(1.0), D.of(PIERCE, 4).range(6), D.of(SHIELD, 0).factor(0.5f, 60).front(),
                D.of(PULL, 2).pull(1.0).range(12), D.of(MELEE, 8).range(5), D.of(BUFF, 0).reap(2, 6, 1, 160)};
        ALL[6] = new D[]{D.of(PIERCE, 6).range(24), D.of(AREA_AIM, 6).rad(2.5), D.of(TARGET, 0).hold(30).range(16), D.of(TARGET, 0).slow(60).range(16),
                D.of(PIERCE, 6).range(18), D.of(HEAL, 0).heal(4, 80), D.of(ZONE_SELF, 4).rad(6).count(4).step(20)};
        ALL[7] = new D[]{D.of(SHOT, 8).rad(1.8), D.of(SUMMON, 0).sum(0, 2, 200), D.of(MELEE, 6).knock(1.2), D.of(AREA, 0).rad(4).hold(30),
                D.of(SHIELD, 0).factor(0.3f, 80), D.of(TARGET, 6).slow(40).range(16), D.of(SUMMON, 0).sum(2, 3, 300)};
        // ---------- SPIRITUAL ----------
        ALL[8] = new D[]{D.of(SHOT, 4).rad(1.6), D.of(AREA, 0).rad(5).knock(1.8), D.of(BLINK, 0).dist(5), D.of(SHOT, 1).count(5 - 2).rad(1.2),
                D.of(ZONE_AIM, 2).rad(3).count(2).step(10).lift(20), D.of(SHIELD, 0).factor(0.3f, 60), D.of(ZONE_AIM, 2.4f).rad(5).count(5).step(20)};
        ALL[9] = new D[]{D.of(SHOT, 4).rad(1.6), D.of(TARGET, 0).hold(30).range(16), D.of(AREA, 4).rad(3), D.of(PULL, 0).pull(0.8).range(14),
                D.of(ZONE_AIM, 0).rad(3).count(1).slow(40), D.of(HEAL, 0).heal(4, 80), D.of(ZONE_AIM, 2).rad(5).count(6).step(20).slow(20)};
        ALL[10] = new D[]{D.of(SHOT, 5).rad(1.8), D.of(STREAM, 0.4f).ticks(40).knock(0.2), D.of(WAVE, 2).dist(4).rad(4).knock(1.4), D.of(TARGET, 0).slow(40).range(16),
                D.of(SHIELD, 0).absorb(8, 60), D.of(HEAL, 0).heal(4, 80), D.of(WAVE, 3.5f).count(4).dist(4).rad(5).knock(1.2)};
        ALL[11] = new D[]{D.of(SHOT, 6).rad(1.8), D.of(WAVE, 1).count(4).dist(2).rad(1.6), D.of(WALL, 0).wall(1, 120), D.of(WAVE, 1.3f).count(3).dist(4).rad(3).knock(1.0),
                D.of(TARGET, 0).hold(30).range(16), D.of(SHIELD, 0).factor(0.35f, 60), D.of(ZONE_SELF, 3.5f).rad(6).count(4).step(15).slow(10)};
        ALL[12] = new D[]{D.of(SHOT, 6).rad(1.8).fire(2), D.of(DASH, 4).dist(5).fire(2), D.of(AREA, 4).rad(4).fire(2), D.of(TARGET, 3).slow(30).range(14).fire(2),
                D.of(RAIN, 1).count(8).rad(2.4), D.of(SHIELD, 0).factor(0.3f, 60), D.of(ZONE_SELF, 4).rad(5).count(4).step(15).fire(3)};
        ALL[13] = new D[]{D.of(SHOT, 6).rad(1.6), D.of(DASH, 3).dist(6), D.of(CHAIN, 3).count(3), D.of(TARGET, 0).slow(40).range(16),
                D.of(AREA_AIM, 6).rad(3), D.of(SHIELD, 0).absorb(8, 60), D.of(ZONE_AIM, 4).rad(6).count(4).step(30)};
        ALL[14] = new D[]{D.of(SHOT, 6).rad(1.6).slow(20), D.of(AREA, 3).rad(5).slow(40), D.of(WAVE, 1.5f).count(4).dist(2.5).rad(1.8).slow(20), D.of(TARGET, 0).hold(30).range(16),
                D.of(WALL, 0).wall(2, 140), D.of(HEAL, 0).heal(4, 80), D.of(ZONE_AIM, 2.6f).rad(6).count(6).step(20).slow(30)};
        ALL[15] = new D[]{D.of(SHOT, 7).rad(1.8), D.of(WAVE, 1.5f).count(4).dist(2.5).rad(1.8), D.of(AREA, 6).rad(3), D.of(TARGET, 0).hold(30).range(16),
                D.of(WALL, 0).wall(3, 140), D.of(AREA, 4).rad(5).knock(1.5), D.of(ZONE_AIM, 3).rad(7).count(6).step(20)};
    }

    static D get(int race, int slot) {
        int k = race - 16;
        return k < 0 || k > 15 || slot < 0 || slot > 6 ? null : ALL[k][slot];
    }
}
