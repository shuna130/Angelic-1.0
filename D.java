package com.angelic;

/** Описание способности нежити и духов: тип, урон и параметры. Урон в единицах здоровья (сердце = 2). */
final class D {
    enum T { SHOT, PIERCE, MELEE, TARGET, AREA, AREA_AIM, ZONE_SELF, ZONE_AIM, RAIN, DASH, BLINK, PULL, SHIELD, HEAL, SUMMON, WAVE, CHAIN, INVIS, STREAM, WALL, BUFF }

    final T t;
    final float dmg;
    double rad = 2.2, range = 24, knock, pullS, dist = 5;
    int count = 1, step = 10, ticks, slow, poison, weak, hold, fire, lift, zomb, skel, wall, speedT;
    float heal, factor = 0.3f, absorb, firstHit, selfHeal, reapBonus, reapCap;
    boolean front, noAtk, reap;

    D(T t, float dmg) { this.t = t; this.dmg = dmg; }

    static D of(T t, float dmg) { return new D(t, dmg); }
    D rad(double v) { rad = v; return this; }
    D range(double v) { range = v; return this; }
    D knock(double v) { knock = v; return this; }
    D pull(double v) { pullS = v; return this; }
    D dist(double v) { dist = v; return this; }
    D count(int v) { count = v; return this; }
    D step(int v) { step = v; return this; }
    D ticks(int v) { ticks = v; return this; }
    D slow(int v) { slow = v; return this; }
    D poison(int v) { poison = v; return this; }
    D weak(int v) { weak = v; return this; }
    D hold(int v) { hold = v; return this; }
    D fire(int v) { fire = v; return this; }
    D lift(int v) { lift = v; return this; }
    D sum(int z, int s, int tk) { zomb = z; skel = s; ticks = tk; return this; }
    D wall(int w, int tk) { wall = w; ticks = tk; return this; }
    D speed(int v) { speedT = v; return this; }
    D heal(float total, int tk) { heal = total; ticks = tk; return this; }
    D factor(float f, int tk) { factor = f; ticks = tk; return this; }
    D absorb(float a, int tk) { absorb = a; ticks = tk; return this; }
    D front() { front = true; return this; }
    D noAtk() { noAtk = true; return this; }
    D first(float b) { firstHit = b; return this; }
    D selfHeal(float h) { selfHeal = h; return this; }
    D reap(float bonus, float cap, float heal, int tk) { reap = true; reapBonus = bonus; reapCap = cap; selfHeal = heal; ticks = tk; return this; }

    /** Суммарный максимум урона по одной цели — для описания в меню. */
    float total() {
        return switch (t) {
            case SHOT, WAVE, CHAIN, RAIN -> dmg * count;
            case ZONE_SELF, ZONE_AIM -> dmg * count;
            case STREAM -> dmg * (ticks / 4);
            default -> dmg;
        };
    }
}
