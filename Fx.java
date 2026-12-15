package com.angelic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * Эффекты способностей. Щиты, кольца, руны, столбы и лучи — полупрозрачные текстуры на клиенте (один пакет на эффект),
 * частицы — небольшие энергетические сферы.
 */
public final class Fx {
    public static final int CAST = 0, HIT = 1, CHARGE = 2, ULT = 3;
    public static final int V_DOME = 0, V_SHOCK = 1, V_RUNE = 2, V_RING = 3, V_PILLAR = 4, V_BEAM = 5, V_EYE = 6, V_BURST = 7, V_WHEEL = 8;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Random RND = new Random();

    public static void sound(ServerLevel l, int race, int kind, Vec3 v, float vol, float pitch) {
        l.playSound(null, v.x, v.y, v.z, Angelic.VOICE[race][kind].get(), SoundSource.PLAYERS, vol, pitch);
    }

    public static void vfx(ServerLevel l, int kind, int race, Vec3 p, float a, float b, Vec3 n, int ticks) {
        Net.vfx(l, p, new Net.Vfx(kind, race, p.x, p.y, p.z, a, b, (float) n.x, (float) n.y, (float) n.z, ticks, 0));
    }

    /** Эффект, который следует за существом (yOff — смещение по высоте). */
    public static void vfxF(ServerLevel l, int kind, int race, Entity e, double yOff, float a, float b, Vec3 n, int ticks) {
        Net.vfx(l, e.position(), new Net.Vfx(kind, race, 0, yOff, 0, a, b, (float) n.x, (float) n.y, (float) n.z, ticks, e.getId()));
    }

    public static void dot(ServerLevel l, int race, Vec3 v, int n, double s) {
        l.sendParticles(Angelic.GLOW[race].get(), v.x, v.y, v.z, n, s, s, s, 0.02);
    }

    public static void vel(ServerLevel l, int race, Vec3 p, Vec3 v) {
        l.sendParticles(Angelic.GLOW[race].get(), p.x, p.y, p.z, 0, v.x, v.y, v.z, 1.0);
    }

    public static void flash(ServerLevel l, int race, Vec3 p, int n) {
        l.sendParticles(Angelic.FLASH[race].get(), p.x, p.y, p.z, n, 0.08, 0.08, 0.08, 0);
    }

    /** Разлёт энергетических сфер: клиент сам создаёт частицы, по сети уходит один пакет. */
    public static void burst(ServerLevel l, int r, Vec3 p, int n, double speed) {
        vfx(l, V_BURST, r, p, (float) Math.max(1, n * 0.6), (float) speed, UP, 1);
    }

    public static void impact(ServerLevel l, int r, Vec3 p) {
        flash(l, r, p, 1);
        burst(l, r, p, 8, 0.3);
        dot(l, r, p, 3, 0.3);
    }

    public static void dome(ServerLevel l, int r, Vec3 c, double radius, int ticks) { vfx(l, V_DOME, r, c, (float) radius, 0, UP, ticks); }
    public static void sphere(ServerLevel l, int r, Vec3 c, double radius) { dome(l, r, c, radius, 16); }
    public static void domeFollow(ServerLevel l, int r, Entity e, double yOff, double radius, int ticks) { vfxF(l, V_DOME, r, e, yOff, (float) radius, 0, UP, ticks); }
    public static void domeShrink(ServerLevel l, int r, Entity e, double yOff, double from, double to, int ticks) { vfxF(l, V_DOME, r, e, yOff, (float) from, (float) to, UP, ticks); }
    public static void wheel(ServerLevel l, int r, Entity e, double yOff, float radius, float speed, float phase, int ticks) {
        vfxF(l, V_WHEEL, r, e, yOff, radius, speed, new Vec3(phase, 0.45, 0), ticks);
    }

    public static void ringN(ServerLevel l, int r, Vec3 c, double radius, Vec3 normal) {
        vfx(l, V_RING, r, c, (float) radius, 0, normal.lengthSqr() < 1e-6 ? UP : normal.normalize(), 14);
    }

    public static void ring(ServerLevel l, int r, Vec3 c, double radius) { ringN(l, r, c.add(0, 0.1, 0), radius, UP); }

    public static void shock(ServerLevel l, int r, Vec3 c, double maxR, int ticks) {
        vfx(l, V_SHOCK, r, c.add(0, 0.15, 0), (float) maxR, 0, UP, Math.max(6, ticks + 4));
    }

    public static void runeFor(ServerLevel l, int r, Vec3 c, double radius, int ticks) { vfx(l, V_RUNE, r, c.add(0, 0.08, 0), (float) radius, 0, UP, ticks); }
    public static void rune(ServerLevel l, int r, Vec3 c, double radius, double rot) { runeFor(l, r, c, radius, 40); }

    public static void column(ServerLevel l, int r, Vec3 base, double height, int ticks) {
        vfx(l, V_PILLAR, r, base, (float) (0.5 + Math.min(1.2, height * 0.06)), (float) height, UP, ticks + 14);
        flash(l, r, base.add(0, 0.5, 0), 1);
        dot(l, r, base.add(0, height * 0.5, 0), 3, 0.4);
    }

    public static void pillar(ServerLevel l, int r, Vec3 base, double height) { column(l, r, base, height, 4); }

    public static void beam(ServerLevel l, int r, Vec3 a, Vec3 b, double width, int ticks) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.2) return;
        vfx(l, V_BEAM, r, a, (float) (width * 0.45), (float) len, d.normalize(), ticks + 6);
        for (int i = 0; i < (int) (len / 1.4); i++) dot(l, r, a.lerp(b, i / (len / 1.4)), 1, width * 0.1);
        flash(l, r, b, 1);
    }

    public static void eye(ServerLevel l, int r, Vec3 c, double size, Vec3 dir) { vfx(l, V_EYE, r, c, (float) size, 0, UP, 30); }

    private static Vec3 rnd() {
        Vec3 v = new Vec3(RND.nextGaussian(), RND.nextGaussian(), RND.nextGaussian());
        return v.lengthSqr() < 1e-6 ? UP : v.normalize();
    }

    public static void line(ServerLevel l, int r, Vec3 a, Vec3 b) {
        int n = (int) Math.min(60, a.distanceTo(b) * 2) + 1;
        for (int i = 0; i <= n; i++) dot(l, r, a.lerp(b, i / (double) n), 1, 0.04);
    }

    public static void bolt(ServerLevel l, int r, Vec3 a, Vec3 b, int ticks) {
        for (int i = 1; i <= ticks; i++) {
            int k = i;
            ServerEvents.later(k - 1, () -> {
                Vec3 p = a.lerp(b, k / (double) ticks);
                flash(l, r, p, 1);
                dot(l, r, p, 2, 0.15);
            });
        }
    }

    public static void spiral(ServerLevel l, int r, Vec3 base, double height, double radius, double turns, int ticks, boolean up) {
        for (int t = 0; t < ticks; t++) {
            int k = t;
            ServerEvents.later(t, () -> {
                double f = (k + 1) / (double) ticks;
                for (int s = 0; s < 2; s++) {
                    double ang = turns * Math.PI * 2 * f + s * Math.PI, y = up ? height * f : height * (1 - f);
                    dot(l, r, base.add(Math.cos(ang) * radius, y, Math.sin(ang) * radius), 1, 0.04);
                }
            });
        }
    }

    public static void slash(ServerLevel l, int r, Vec3 c, Vec3 dir, double radius, double arc) {
        Vec3 d = dir.multiply(1, 0, 1);
        if (d.lengthSqr() < 1e-4) d = new Vec3(0, 0, 1);
        d = d.normalize();
        double base = Math.atan2(d.z, d.x);
        for (int i = 0; i <= 14; i++) {
            double a = base - arc / 2 + arc * i / 14;
            for (int j = 0; j < 2; j++) {
                double rad = radius * (1 + 0.12 * j);
                vel(l, r, c.add(Math.cos(a) * rad, 0, Math.sin(a) * rad), new Vec3(Math.cos(a) * 0.25, 0.02, Math.sin(a) * 0.25));
            }
            if (i % 5 == 0) flash(l, r, c.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), 1);
        }
    }

    public static void streak(ServerLevel l, int r, Vec3 top, Vec3 bottom) {
        int n = (int) (top.distanceTo(bottom) / 0.9) + 1;
        for (int i = 0; i <= n; i++) vel(l, r, top.lerp(bottom, i / (double) n), new Vec3(0, -0.6, 0));
        flash(l, r, bottom, 1);
    }

    public static void wings(ServerLevel l, int r, Vec3 pos, double yawDeg) {
        double yaw = Math.toRadians(yawDeg);
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), right = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
        for (int side = -1; side <= 1; side += 2)
            for (int i = 0; i < 12; i++) {
                double x = 0.3 + i * 0.17, y = 1.2 + Math.sin(i / 11.0 * Math.PI) * 0.9 - i * 0.04;
                Vec3 pt = pos.add(right.scale(side * x)).subtract(fwd.scale(0.25 + i * 0.03)).add(0, y, 0);
                vel(l, r, pt, right.scale(side * 0.14).subtract(fwd.scale(0.06)));
                if (i % 4 == 0) flash(l, r, pt, 1);
                vel(l, r, pt.add(0, -0.3, 0), right.scale(side * 0.05).add(0, -0.03, 0));
            }
    }

    public static void crack(ServerLevel l, int r, Vec3 base, double height) {
        for (int k = 0; k < 12; k++) {
            Vec3 p = base.add((RND.nextDouble() - 0.5) * 0.5, height * k / 11.0, (RND.nextDouble() - 0.5) * 0.5);
            dot(l, r, p, 2, 0.05);
            if (k % 4 == 0) flash(l, r, p, 1);
        }
    }

    public static void stream(ServerLevel l, int r, Vec3 from, Vec3 to, int ticks, double curve) {
        for (int t = 1; t <= ticks; t++) {
            int k = t;
            ServerEvents.later(k - 1, () -> {
                double f = k / (double) ticks;
                for (int s = -1; s <= 1; s += 2) dot(l, r, from.lerp(to, f).add(0, Math.sin(f * Math.PI) * curve * s * 0.5, 0), 1, 0.1);
                if (k % 2 == 0) flash(l, r, from.lerp(to, f), 1);
            });
        }
    }
}
