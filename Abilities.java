package com.angelic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class Abilities {
    /** Перезарядки в секундах: 6 активных и ультимейт. */
    public static final int[][] COOLDOWN = {
            {4, 6, 14, 18, 14, 8, 90}, {16, 14, 25, 12, 30, 180, 120}, {12, 16, 8, 18, 10, 24, 120}, {10, 8, 7, 18, 14, 12, 120},
            {10, 9, 14, 11, 15, 14, 120}, {9, 10, 12, 14, 30, 10, 130}, {7, 10, 12, 16, 15, 14, 140}, {10, 25, 40, 16, 30, 30, 160},
            // DEMONIC
            {6, 8, 10, 12, 15, 20, 90}, {6, 14, 10, 13, 18, 16, 100}, {6, 14, 12, 15, 18, 22, 110}, {8, 7, 13, 16, 18, 24, 120},
            {7, 10, 15, 12, 18, 22, 130}, {7, 11, 16, 12, 15, 24, 140}, {9, 13, 17, 25, 15, 20, 150}, {10, 14, 16, 25, 22, 30, 180},
            // UNDEAD
            {7, 14, 12, 17, 22, 24, 120}, {8, 10, 18, 25, 19, 22, 130}, {8, 20, 14, 18, 20, 30, 140}, {8, 13, 12, 20, 18, 28, 140},
            {9, 18, 19, 20, 40, 24, 160}, {10, 14, 17, 28, 19, 25, 170}, {11, 18, 21, 22, 24, 32, 180}, {11, 40, 16, 22, 32, 25, 200},
            // SPIRITUAL
            {7, 11, 12, 15, 19, 25, 120}, {8, 16, 17, 15, 19, 28, 130}, {8, 15, 13, 17, 25, 28, 140}, {9, 14, 23, 18, 20, 27, 145},
            {8, 14, 17, 16, 23, 27, 150}, {8, 15, 17, 20, 22, 28, 160}, {9, 16, 18, 22, 25, 30, 170}, {10, 17, 20, 23, 27, 20, 190}
    };

    /** Базовый урон для описания в меню (0 = не наносит урон напрямую; для серий и зон указан суммарный максимум). */
    private static final float[][] DMG_BASE = {
            {7, 0, 24, 0, 0, 9, 0}, {0, 0, 0, 0, 0, 0, 0}, {0, 0, 0, 0, 35, 0, 0}, {0, 6, 8, 2, 14, 16, 30},
            {8, 6, 4, 8, 10, 0, 25}, {6, 15, 10, 18, 0, 13, 60}, {12, 24, 15, 0, 11, 72, 74}, {24, 0, 0, 0, 0, 12, 20},
            {8, 6, 4, 4, 10, 0, 20}, {6, 0, 6, 2, 0, 8, 24}, {8, 12, 10, 6, 10, 0, 28}, {6, 8, 4, 10, 12, 8, 30},
            {8, 6, 10, 0, 8, 0, 32}, {10, 8, 12, 8, 8, 0, 36}, {12, 10, 12, 0, 12, 18, 40}, {14, 12, 8, 0, 16, 0, 44}
    };

    public static final float[][] DMG = new float[32][7];

    static {
        for (int r = 0; r < 32; r++)
            for (int sl = 0; sl < 7; sl++) {
                if (r < 16) DMG[r][sl] = DMG_BASE[r][sl];
                else { D d = Defs.get(r, sl); DMG[r][sl] = d == null ? 0 : d.total(); }
            }
    }

    public static void tp(Entity e, double x, double y, double z) {
        if (e instanceof ServerPlayer sp) sp.connection.teleport(x, y, z, sp.getYRot(), sp.getXRot());
        else e.teleportTo(x, y, z);
    }

    public static void cast(ServerPlayer p, int slot) {
        CompoundTag root = PlayerData.root(p);
        int race = root.getInt("race");
        if (race < 0 || slot < 0 || slot > 6 || !p.isAlive() || p.isSpectator() || ServerEvents.isLocked(p)) return;
        CompoundTag g = PlayerData.progress(root, race);
        if (!PlayerData.unlocked(g, slot)) return;
        long now = p.level().getGameTime();
        if (g.getLong("cd" + slot) > now) return;
        // «Последний шанс» срабатывает сам
        if (race == 1 && slot == 5) return;

        int up = g.getIntArray("up")[slot];
        Ctx c = new Ctx(p, race, up);
        if (race == 13 && root.getFloat("blood") >= 30f) {
            // накопленная кровавая энергия усиливает следующую способность
            c.boost = 1.25f;
        }
        if (!run(c, slot)) return;
        if (c.boost > 1f && race == 13) {
            root.putFloat("blood", root.getFloat("blood") - 30f);
            p.heal(2);
            Fx.flash(c.level, race, p.position().add(0, 1, 0), 2);
        }
        g.putLong("cd" + slot, now + (long) (COOLDOWN[race][slot] * 20 * (1 - 0.07 * up)));
        HornPassives.onCast(p, race);
        boolean ult = slot == 6;
        Fx.sound(c.level, race, ult ? Fx.ULT : Fx.CAST, p.position(), ult ? 2f : 1f, ult ? 1f : 0.92f + slot * 0.04f);
        Net.castFx(p, race, ult ? 1 : 0);

        if (root.getBoolean("charged") && !ult) {
            root.putBoolean("charged", false);
            Vec3 v = c.aim(20);
            c.area(v, 4, 8);
            Fx.sphere(c.level, race, v, 3);
            Fx.flash(c.level, race, v, 4);
        }
        Net.sync(p);
    }

    /** Контекст одного применения. */
    static final class Ctx {
        final ServerPlayer p;
        final ServerLevel level;
        final int race, up;
        final float power;
        final double reach;
        private long lastHitSound = -1;
        float boost = 1f;

        Ctx(ServerPlayer p, int race, int up) {
            this.p = p;
            this.level = p.serverLevel();
            this.race = race;
            this.up = up;
            this.power = Race.values()[race].power * (1 + 0.1f * up) * (1 + PlayerData.statBonus(p, 2, 0.04f)) * ServerEvents.boostMult(p);
            this.reach = (1 + 0.08 * up) * (1 + PlayerData.statBonus(p, 3, 0.05f));
        }

        Vec3 aim(double range) {
            Vec3 from = p.getEyePosition(), to = from.add(p.getLookAngle().scale(range * reach));
            LivingEntity t = target(range);
            if (t != null) return t.position().add(0, t.getBbHeight() / 2, 0);
            HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            return hit.getLocation();
        }

        LivingEntity target(double range) {
            Vec3 from = p.getEyePosition(), to = from.add(p.getLookAngle().scale(range * reach));
            HitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 end = block.getLocation();
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, from, end, new AABB(from, end).inflate(1),
                    e -> e != p && e instanceof LivingEntity le && le.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand),
                    from.distanceToSqr(end));
            return hit != null && hit.getEntity() instanceof LivingEntity le ? le : null;
        }

        /** Враги: все живые, кроме себя и союзников. */
        List<LivingEntity> enemies(Vec3 center, double radius) {
            double r = radius * reach;
            return level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(r),
                    e -> e != p && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                            && !PlayerData.isAlly(p, e) && e.position().distanceTo(center) <= r + 1);
        }

        List<LivingEntity> friends(double radius) {
            List<LivingEntity> list = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
                    p.getBoundingBox().inflate(radius * reach), e -> e != p && PlayerData.isAlly(p, e)));
            list.add(p);
            return list;
        }

        void hit(LivingEntity e, float amount) {
            e.invulnerableTime = 0;
            e.hurt(level.damageSources().indirectMagic(p, p), amount * power * boost);
            Vec3 at = e.position().add(0, e.getBbHeight() / 2, 0);
            Fx.impact(level, race, at);
            long now = level.getGameTime();
            if (now != lastHitSound) {
                lastHitSound = now;
                Fx.sound(level, race, Fx.HIT, at, 0.8f, 0.9f + level.random.nextFloat() * 0.2f);
            }
        }

        void area(Vec3 center, double radius, float amount) {
            for (LivingEntity e : enemies(center, radius)) hit(e, amount);
            Fx.ring(level, race, center, radius * reach);
        }

        /** Урон по линии без рисования; возвращает конец. */
        Vec3 pierce(double range, float amount) {
            Vec3 from = p.getEyePosition().add(0, -0.3, 0), to = aim(range);
            Set<LivingEntity> hits = new HashSet<>();
            int n = (int) from.distanceTo(to) + 1;
            for (int i = 1; i <= n; i++) hits.addAll(enemies(from.lerp(to, i / (double) n), 1.2));
            for (LivingEntity e : hits) hit(e, amount);
            return to;
        }

        void dash(double strength, double lift) {
            Vec3 v = p.getLookAngle().scale(strength).add(0, lift, 0);
            p.setDeltaMovement(v);
            p.hurtMarked = true;
            p.fallDistance = 0;
        }
    }

    static void effect(LivingEntity e, MobEffect type, int ticks, int amp) {
        e.addEffect(new MobEffectInstance(type, ticks, amp));
    }

    static void push(LivingEntity e, Vec3 from, double strength, double lift) {
        Vec3 d = e.position().subtract(from).normalize().scale(strength);
        e.setDeltaMovement(d.x, lift, d.z);
        e.hurtMarked = true;
    }

    private static boolean run(Ctx c, int slot) {
        if (c.race >= 16) return Generic.run(c, slot);
        if (c.race >= 8) return DemonAbilities.run(c, slot);
        ServerPlayer p = c.p;
        ServerLevel l = c.level;
        int r = c.race;
        Vec3 me = p.position(), eye = p.getEyePosition(), look = p.getLookAngle(), chest = me.add(0, 1, 0);
        LivingEntity t = c.target(24);
        int extra = c.up * 10;

        switch (r * 10 + slot) {
            // ---------- Обычный ангел ----------
            case 0 -> {
                Vec3 end = c.aim(28), from = eye.add(look.scale(0.8)).add(0, -0.35, 0);
                Fx.flash(l, r, from, 2);
                int fly = Math.max(2, (int) (from.distanceTo(end) / 2.5));
                Fx.bolt(l, r, from, end, fly);
                ServerEvents.later(fly, () -> { c.area(end, 2.5, 7); Fx.flash(l, r, end, 3); Fx.burst(l, r, end, 30, 0.4); Fx.shock(l, r, end, 3.5, 6); });
            }
            case 1 -> {
                Fx.wings(l, r, me, p.getYRot());
                c.dash(1.8 * c.reach, 0.25);
                for (int i = 0; i < 8; i++) ServerEvents.later(i, () -> { Fx.burst(l, r, p.position().add(0, 1, 0), 5, 0.12); Fx.dot(l, r, p.position().add(0, 1, 0), 4, 0.35); });
            }
            case 2 -> rain(c, c.aim(24), 8, 3, 0);
            case 3 -> { p.heal(8 * c.power); Fx.spiral(l, r, me, 2.6, 0.9, 3, 14, true); Fx.column(l, r, me, 3, 10); Fx.flash(l, r, chest, 3); Fx.burst(l, r, chest, 16, 0.2); }
            case 4 -> {
                if (t == null) return false;
                effect(t, MobEffects.LEVITATION, 40 + extra, 1);
                Fx.spiral(l, r, t.position(), 2.5, 0.8, 2, 12, true);
                Fx.flash(l, r, t.position().add(0, 1, 0), 2);
                for (int i = 0; i < 40 + extra; i += 8) ServerEvents.later(i, () -> Fx.ring(l, r, t.position().add(0, 1.2, 0), 0.9));
            }
            case 5 -> {
                if (t == null || t.distanceTo(p) > 6) return false;
                Fx.slash(l, r, chest.add(look.scale(1.2)), look, 1.6, 2.4);
                c.hit(t, 9);
                push(t, me, 1.6, 0.5);
                Fx.flash(l, r, t.position().add(0, 1, 0), 3);
                Fx.shock(l, r, t.position(), 3, 5);
            }
            case 6 -> {
                buff(p, 300 + extra, 1);
                Fx.rune(l, r, me, 4, 0);
                Fx.column(l, r, me, 10, 12);
                Fx.spiral(l, r, me, 6, 1.5, 4, 24, true);
                Fx.wings(l, r, me, p.getYRot());
                Fx.flash(l, r, chest, 5);
                Fx.burst(l, r, chest, 60, 0.5);
                for (int i = 0; i < 3; i++) ServerEvents.later(i * 6, () -> Fx.shock(l, r, p.position(), 10, 12));
            }
            // ---------- Ангел-хранитель ----------
            case 10 -> {
                effect(p, MobEffects.ABSORPTION, 200 + extra, 2);
                Fx.flash(l, r, chest, 3);
                Fx.domeFollow(l, r, p, 1.0, 2.4, 200 + extra);
            }
            case 11 -> {
                for (LivingEntity a : c.friends(12)) {
                    a.heal(6 * c.power);
                    cleanse(a);
                    Fx.column(l, r, a.position(), 3, 8);
                    Fx.spiral(l, r, a.position(), 2.5, 0.8, 2, 10, true);
                    Fx.burst(l, r, a.position().add(0, 1, 0), 14, 0.2);
                }
            }
            case 12 -> {
                if (!(t instanceof ServerPlayer ally) || !PlayerData.isAlly(p, ally)) return false;
                ServerEvents.link(ally, p, 300 + extra);
                Fx.flash(l, r, ally.position().add(0, 1, 0), 3);
                for (int i = 0; i < 300 + extra; i += 20) ServerEvents.later(i, () -> {
                    if (ally.isAlive() && p.isAlive()) { Fx.stream(l, r, ally.getEyePosition(), p.getEyePosition(), 8, 0.4); Fx.ring(l, r, ally.position(), 1); }
                });
            }
            case 13 -> {
                LivingEntity ally = c.friends(48).stream().filter(a -> a != p).min(Comparator.comparingDouble(a -> a.getHealth())).orElse(null);
                if (ally == null) return false;
                Fx.wings(l, r, me, p.getYRot());
                Fx.bolt(l, r, chest, ally.position().add(0, 1, 0), 4);
                tp(p, ally.getX(), ally.getY(), ally.getZ());
                Fx.wings(l, r, p.position(), p.getYRot());
                Fx.flash(l, r, p.position().add(0, 1, 0), 3);
                Fx.burst(l, r, p.position().add(0, 1, 0), 24, 0.3);
            }
            case 14 -> {
                Fx.flash(l, r, chest, 3);
                Fx.shock(l, r, me, 7, 8);
                Fx.dome(l, r, me.add(0, 0.5, 0), 7, 160 + extra);
                Fx.runeFor(l, r, me, 6, 160 + extra);
                zone(c, me, 7, 160 + extra, 10, (ctx, center) -> {
                    for (LivingEntity a : ctx.friends(48)) if (a.position().distanceTo(center) < 7) effect(a, MobEffects.DAMAGE_RESISTANCE, 30, 1);
                    for (LivingEntity e : ctx.enemies(center, 7)) push(e, center, 0.6, 0.2);
                });
            }
            case 16 -> {
                for (LivingEntity a : c.friends(24)) {
                    a.heal(20 * c.power);
                    cleanse(a);
                    ServerEvents.ward(a, 200 + extra);
                    Fx.column(l, r, a.position(), 6, 12);
                    Fx.spiral(l, r, a.position(), 5, 1.2, 3, 16, true);
                    Fx.burst(l, r, a.position().add(0, 1, 0), 30, 0.4);
                }
                Fx.rune(l, r, me, 6, 0);
                Fx.sphere(l, r, chest, 10);
                Fx.flash(l, r, chest, 5);
                for (int i = 0; i < 3; i++) ServerEvents.later(i * 6, () -> Fx.shock(l, r, p.position(), 24, 14));
            }
            // ---------- Херувим ----------
            case 20 -> {
                Fx.eye(l, r, me.add(0, 3.2, 0), 1.3, look);
                Fx.shock(l, r, me, 30, 10);
                for (LivingEntity e : c.enemies(me, 30)) {
                    e.removeEffect(MobEffects.INVISIBILITY);
                    effect(e, MobEffects.GLOWING, 200 + extra, 0);
                    Fx.eye(l, r, e.position().add(0, e.getBbHeight() + 0.6, 0), 0.45, look.scale(-1));
                    Fx.flash(l, r, e.position().add(0, 1, 0), 2);
                }
            }
            case 21 -> {
                if (t == null) return false;
                ServerEvents.hold(t, 60 + extra);
                Fx.domeShrink(l, r, t, 1.0, 3.4, 1.4, 60 + extra);
                Fx.flash(l, r, t.position().add(0, 1, 0), 3);
            }
            case 22 -> {
                Vec3 v = c.aim(20).subtract(look);
                Fx.ringN(l, r, chest.add(look), 1.3, look);
                Fx.flash(l, r, chest.add(look), 3);
                Fx.bolt(l, r, chest, v.add(0, 1, 0), 3);
                tp(p, v.x, v.y, v.z);
                Fx.ringN(l, r, p.position().add(0, 1, 0), 1.3, look);
                Fx.flash(l, r, p.position().add(0, 1, 0), 3);
                Fx.burst(l, r, p.position().add(0, 1, 0), 24, 0.35);
            }
            case 23 -> {
                for (LivingEntity e : c.enemies(me, 12)) effect(e, MobEffects.MOVEMENT_SLOWDOWN, 100 + extra, 3);
                Fx.rune(l, r, me, 5, 0);
                Fx.dome(l, r, chest, 6, 40);
                for (int i = 0; i < 6; i++) { double rad = 12 - i * 2; ServerEvents.later(i * 3, () -> Fx.ring(l, r, p.position(), rad)); }
                Fx.burst(l, r, chest, 40, 0.05);
            }
            case 24 -> rain(c, c.aim(24), 10, 3.5f, 1);
            case 25 -> {
                effect(p, MobEffects.INVISIBILITY, 100 + extra, 0);
                for (int i = 0; i < 5; i++) {
                    Vec3 q = me.add(Math.cos(i * 1.26) * 3, 0, Math.sin(i * 1.26) * 3);
                    Fx.column(l, r, q, 2.4, 6);
                    Fx.ringN(l, r, q.add(0, 1.2, 0), 1, new Vec3(Math.cos(i * 1.26), 0, Math.sin(i * 1.26)));
                }
                Fx.domeFollow(l, r, p, 1.0, 3.2, 100 + extra);
                Fx.flash(l, r, chest, 3);
                for (LivingEntity e : c.enemies(me, 10)) { effect(e, MobEffects.BLINDNESS, 40, 0); if (e instanceof net.minecraft.world.entity.Mob m) m.setTarget(null); }
            }
            case 26 -> {
                Fx.flash(l, r, chest, 5);
                Fx.shock(l, r, me, 12, 10);
                Fx.dome(l, r, me.add(0, 1, 0), 12, 160 + extra);
                Fx.runeFor(l, r, me, 10, 160 + extra);
                zone(c, me, 12, 160 + extra, 10, (ctx, center) -> {
                    for (LivingEntity e : ctx.enemies(center, 12)) { effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 3); push(e, center, -0.35, 0.1); ctx.hit(e, 3); }
                });
            }
            // ---------- Ангел смерти ----------
            case 30 -> {
                if (t == null) return false;
                ServerEvents.mark(t, 160 + extra);
                effect(t, MobEffects.GLOWING, 160 + extra, 0);
                Fx.rune(l, r, t.position(), 1.6, 0);
                Fx.column(l, r, t.position(), 3, 6);
                Fx.flash(l, r, t.position().add(0, 1, 0), 3);
                for (int i = 0; i < 160 + extra; i += 20) ServerEvents.later(i, () -> {
                    if (!t.isAlive()) return;
                    Fx.ring(l, r, t.position().add(0, t.getBbHeight() + 0.4, 0), 0.5);
                    Fx.streak(l, r, t.position().add(0, t.getBbHeight() + 2.5, 0), t.position().add(0, t.getBbHeight() + 0.3, 0));
                });
            }
            case 31 -> {
                if (t == null) return false;
                Vec3 tc = t.position().add(0, 1, 0);
                Fx.stream(l, r, tc, chest, 10, 0.8);
                Fx.stream(l, r, tc, chest, 10, -0.8);
                Fx.burst(l, r, tc, 16, 0.25);
                c.hit(t, 6);
                p.heal(5 * c.power);
                Fx.flash(l, r, chest, 2);
            }
            case 32 -> {
                c.pierce(16, 8);
                Fx.flash(l, r, eye.add(look), 2);
                for (int i = 0; i < 8; i++) { int k = i; ServerEvents.later(i, () -> Fx.slash(l, r, eye.add(look.scale(1.5 + k * 2)), look, 1.0 + k * 0.25, 2.4)); }
            }
            case 33 -> {
                for (LivingEntity e : c.enemies(c.aim(18), 5)) {
                    ServerEvents.hold(e, 40 + extra);
                    Fx.spiral(l, r, e.position(), 2.2, 0.7, 3, 10, true);
                    Fx.rune(l, r, e.position(), 1.2, 0);
                    for (int k = 0; k < 4; k++) Fx.line(l, r, e.position().add(Math.cos(k * 1.57) * 2, 0, Math.sin(k * 1.57) * 2), e.position().add(0, 1, 0));
                    c.hit(e, 2);
                }
            }
            case 34 -> {
                LivingEntity m = c.enemies(me, 30).stream().filter(ServerEvents::isMarked).findFirst().orElse(null);
                if (m == null) return false;
                for (int i = 0; i < 4; i++) ServerEvents.later(i * 10, () -> {
                    if (!p.isAlive() || !m.isAlive()) return;
                    Fx.stream(l, r, p.position().add(0, 1.2, 0), m.position().add(0, 1, 0), 4, 1.2);
                    Fx.slash(l, r, m.position().add(0, 1, 0), p.getLookAngle(), 1.4, 3);
                    c.hit(m, 3.5f);
                });
            }
            case 35 -> {
                if (t == null) return false;
                Fx.streak(l, r, t.position().add(0, 14, 0), t.position());
                Fx.column(l, r, t.position(), 4, 6);
                Fx.flash(l, r, t.position().add(0, 1, 0), 5);
                Fx.burst(l, r, t.position().add(0, 1, 0), 30, 0.5);
                c.hit(t, t.getHealth() < t.getMaxHealth() * 0.35f ? 16 : 5);
            }
            case 36 -> {
                Fx.rune(l, r, me, 5, 0);
                Fx.sphere(l, r, chest, 3);
                Fx.flash(l, r, chest, 5);
                for (int i = 1; i <= 5; i++) {
                    int k = i;
                    ServerEvents.later(i * 6, () -> {
                        Fx.shock(l, r, p.position(), k * 3 + 3, 4);
                        Fx.burst(l, r, p.position().add(0, 1, 0), 40, 0.25 + k * 0.1);
                        c.area(p.position(), k * 3, 6);
                    });
                }
            }
            // ---------- Падший ангел ----------
            case 40 -> {
                Vec3 v = c.aim(22);
                Fx.crack(l, r, v.add(0, -1, 0), 3);
                Fx.flash(l, r, v, 2);
                ServerEvents.later(6, () -> { c.area(v, 3.5, 8); Fx.flash(l, r, v, 4); Fx.burst(l, r, v, 40, 0.5); Fx.shock(l, r, v, 4, 6); });
            }
            case 41 -> {
                Fx.wings(l, r, me, p.getYRot());
                Fx.slash(l, r, chest, look, 2.6, 5.5);
                Fx.slash(l, r, chest, look.scale(-1), 2.2, 3);
                for (LivingEntity e : c.enemies(me, 5)) { c.hit(e, 6); push(e, me, 1.4, 0.4); }
                Fx.shock(l, r, chest, 5, 5);
            }
            case 42 -> {
                for (LivingEntity e : c.enemies(me, 8)) {
                    Fx.stream(l, r, e.position().add(0, 1, 0), chest, 8, 0.6);
                    c.hit(e, 4);
                    p.heal(2.5f);
                }
                Fx.flash(l, r, chest, 3);
                Fx.ring(l, r, me, 8);
            }
            case 43 -> {
                Vec3 v = c.aim(18);
                Fx.rune(l, r, v, 3, 0);
                zone(c, v, 3, 100 + extra, 5, (ctx, center) -> {
                    for (int k = 0; k < 14; k++) {
                        Vec3 q = center.add(ctx.level.random.nextGaussian() * 1.2, 0.1, ctx.level.random.nextGaussian() * 1.2);
                        Fx.vel(ctx.level, ctx.race, q, new Vec3(0, 0.18, 0));
                        if (k % 4 == 0) Fx.flash(ctx.level, ctx.race, q.add(0, 0.5, 0), 1);
                    }
                    if (ctx.level.getGameTime() % 10 < 5) for (LivingEntity e : ctx.enemies(center, 3)) { e.setSecondsOnFire(3); ctx.hit(e, 2); }
                });
            }
            case 44 -> {
                c.dash(0.4, 1.4);
                Fx.wings(l, r, me, p.getYRot());
                for (int i = 0; i < 18; i++) ServerEvents.later(i, () -> Fx.dot(l, r, p.position().add(0, 1, 0), 4, 0.4));
                ServerEvents.later(18, () -> { p.setDeltaMovement(0, -2.5, 0); p.hurtMarked = true; });
                ServerEvents.later(30, () -> {
                    p.fallDistance = 0;
                    c.area(p.position(), 6, 10);
                    for (LivingEntity e : c.enemies(p.position(), 6)) push(e, p.position(), 1, 0.7);
                    Fx.shock(l, r, p.position(), 6, 8);
                    Fx.burst(l, r, p.position().add(0, 0.5, 0), 50, 0.6);
                    Fx.flash(l, r, p.position().add(0, 0.5, 0), 5);
                    Fx.crack(l, r, p.position(), 3);
                });
                ServerEvents.noFall(p, 80);
            }
            case 45 -> {
                if (t == null) return false;
                effect(t, MobEffects.WITHER, 100 + extra, 1);
                effect(t, MobEffects.WEAKNESS, 100 + extra, 1);
                Fx.spiral(l, r, t.position(), 2.4, 0.9, 3, 14, true);
                Fx.rune(l, r, t.position(), 1.4, 0);
                Fx.sphere(l, r, t.position().add(0, 1, 0), 1.2);
                Fx.flash(l, r, t.position().add(0, 1, 0), 3);
            }
            case 46 -> {
                Fx.flash(l, r, chest, 6);
                for (int k = 0; k < 12; k++) Fx.line(l, r, me.add(Math.cos(k * 0.5236), 0.1, Math.sin(k * 0.5236)), me.add(Math.cos(k * 0.5236) * 10, 0.1, Math.sin(k * 0.5236) * 10));
                Fx.dome(l, r, me.add(0, 1, 0), 10, 200 + extra);
                Fx.runeFor(l, r, me, 9, 200 + extra);
                zone(c, me, 10, 200 + extra, 10, (ctx, center) -> {
                    if (ctx.p.position().distanceTo(center) < 10) { effect(ctx.p, MobEffects.DAMAGE_BOOST, 30, 1); ctx.p.heal(1); }
                    for (LivingEntity e : ctx.enemies(center, 10)) { effect(e, MobEffects.WEAKNESS, 30, 1); effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1); ctx.hit(e, 2.5f); }
                });
            }
            // ---------- Серафим ----------
            case 50 -> {
                c.pierce(10, 6);
                for (LivingEntity e : c.enemies(c.aim(10), 3)) e.setSecondsOnFire(5);
                Fx.flash(l, r, eye.add(look), 3);
                for (int i = 0; i < 8; i++) ServerEvents.later(i, () -> {
                    Vec3 o = p.getEyePosition().add(0, -0.3, 0), d = p.getLookAngle();
                    for (int k = 0; k < 10; k++) {
                        Vec3 pt = o.add(d.scale(0.8 + k * 1.1));
                        Fx.vel(l, r, pt, d.scale(0.35).add(0, 0.03, 0));
                        Fx.dot(l, r, pt, 2, 0.2 + k * 0.04);
                    }
                });
            }
            case 51 -> {
                c.dash(1.2, 0.6);
                for (int i = 0; i < 6; i++) ServerEvents.later(i * 4, () -> {
                    Fx.wings(l, r, p.position(), p.getYRot());
                    c.area(p.position(), 4, 2.5f);
                    Fx.shock(l, r, p.position().add(0, 1, 0), 4, 3);
                    Fx.burst(l, r, p.position().add(0, 1, 0), 14, 0.3);
                });
                ServerEvents.noFall(p, 80);
            }
            case 52 -> {
                Vec3 v = c.aim(26);
                Fx.rune(l, r, v, 3, 0);
                Fx.flash(l, r, v.add(0, 12, 0), 4);
                for (int i = 0; i < 8; i++) { double h = 12 - i * 1.4, rad = 4 - i * 0.4; ServerEvents.later(i * 2, () -> Fx.ring(l, r, v.add(0, h, 0), rad)); }
                ServerEvents.later(18, () -> {
                    Fx.pillar(l, r, v, 14);
                    Fx.flash(l, r, v.add(0, 1, 0), 6);
                    Fx.shock(l, r, v, 5, 8);
                    Fx.burst(l, r, v.add(0, 1, 0), 50, 0.6);
                    for (LivingEntity e : c.enemies(v, 3)) { c.hit(e, 10); e.setSecondsOnFire(4); }
                });
            }
            case 53 -> {
                Vec3 v = c.aim(18);
                for (int i = 0; i < 3; i++) {
                    Vec3 s = v.add(Math.cos(i * 2.09) * 2.5, 0, Math.sin(i * 2.09) * 2.5);
                    Fx.rune(l, r, s, 1.3, i);
                    ServerEvents.later(30, () -> { c.area(s, 2.5, 6); Fx.column(l, r, s, 8, 6); Fx.flash(l, r, s, 4); Fx.burst(l, r, s.add(0, 1, 0), 30, 0.5); });
                }
            }
            case 54 -> {
                effect(p, MobEffects.DIG_SPEED, 200 + extra, 2);
                effect(p, MobEffects.DAMAGE_BOOST, 200 + extra, 1);
                effect(p, MobEffects.FIRE_RESISTANCE, 200 + extra, 0);
                ServerEvents.wrath(p, 200 + extra);
                Fx.spiral(l, r, me, 3, 1, 3, 12, true);
                Fx.flash(l, r, chest, 4);
                for (int i = 0; i < 200 + extra; i += 4) ServerEvents.later(i, () -> {
                    Vec3 q = p.position();
                    for (int k = 0; k < 3; k++) Fx.vel(l, r, q.add(l.random.nextGaussian() * 0.4, 0.2 + l.random.nextDouble() * 1.4, l.random.nextGaussian() * 0.4), new Vec3(0, 0.12, 0));
                });
            }
            case 55 -> {
                Vec3 end = c.pierce(32, 13);
                Fx.beam(l, r, eye.add(look.scale(0.5)).add(0, -0.3, 0), end, 0.9, 8);
                Fx.flash(l, r, end, 5);
                Fx.burst(l, r, end, 40, 0.5);
            }
            case 56 -> {
                Vec3 v = c.aim(32);
                Fx.rune(l, r, v, 8, 0);
                Fx.flash(l, r, v.add(0, 14, 0), 6);
                Fx.ring(l, r, v.add(0, 14, 0), 6);
                for (int i = 0; i < 12; i++) ServerEvents.later(i * 5, () -> {
                    Vec3 s = v.add(l.random.nextGaussian() * 3, 0, l.random.nextGaussian() * 3);
                    Fx.pillar(l, r, s, 10);
                    Fx.flash(l, r, s, 3);
                    for (LivingEntity e : c.enemies(s, 3.5)) { c.hit(e, 5); e.setSecondsOnFire(5); }
                });
                ServerEvents.later(70, () -> { Fx.shock(l, r, v, 10, 10); Fx.flash(l, r, v.add(0, 1, 0), 8); Fx.burst(l, r, v.add(0, 1, 0), 80, 0.8); });
            }
            // ---------- Архангел ----------
            case 60 -> {
                Vec3 end = c.pierce(40, 12);
                Fx.wings(l, r, me, p.getYRot());
                Fx.beam(l, r, eye.add(look.scale(0.5)).add(0, -0.3, 0), end, 1.2, 10);
                Fx.pillar(l, r, end, 8);
                Fx.flash(l, r, end, 6);
                Fx.burst(l, r, end, 50, 0.6);
                Fx.shock(l, r, end, 5, 6);
            }
            case 61 -> zone(c, me, 5, 160 + extra, 3, (ctx, center) -> {
                double base = ctx.level.getGameTime() * 0.2;
                Vec3 at = ctx.p.position();
                for (int i = 0; i < 6; i++) {
                    double a = base + i * 1.047;
                    Vec3 b = at.add(Math.cos(a) * 2.2, 1.2, Math.sin(a) * 2.2);
                    for (double y = -0.7; y <= 0.7; y += 0.25) Fx.dot(ctx.level, ctx.race, b.add(0, y, 0), 1, 0.02);
                    Fx.flash(ctx.level, ctx.race, b, 1);
                }
                if ((ctx.level.getGameTime() / 3) % 4 == 0) for (LivingEntity e : ctx.enemies(at, 5)) ctx.hit(e, 4);
            });
            case 62 -> {
                if (t == null) return false;
                effect(t, MobEffects.GLOWING, 40, 0);
                Fx.rune(l, r, t.position(), 2.5, 0);
                Fx.ring(l, r, t.position(), 1.2);
                ServerEvents.later(30, () -> {
                    if (!t.isAlive()) return;
                    Fx.streak(l, r, t.position().add(0, 16, 0), t.position());
                    Fx.column(l, r, t.position(), 14, 4);
                    Fx.flash(l, r, t.position().add(0, 1, 0), 6);
                    Fx.shock(l, r, t.position(), 5, 6);
                    c.hit(t, 15);
                });
            }
            case 63 -> {
                for (LivingEntity e : c.enemies(me, 10)) { effect(e, MobEffects.MOVEMENT_SLOWDOWN, 120 + extra, 3); effect(e, MobEffects.WEAKNESS, 120 + extra, 1); }
                Vec3 h = me.add(0, 2.5, 0);
                for (int i = 0; i < 24; i++) { double a = i * Math.PI / 12; Fx.dot(l, r, h.add(Math.cos(a) * 0.6, i % 2 == 0 ? 0.35 : 0.1, Math.sin(a) * 0.6), 2, 0.02); }
                for (int i = 0; i < 12; i++) { double a = i * Math.PI / 6; Fx.line(l, r, me.add(Math.cos(a) * 1.5, 0.2, Math.sin(a) * 1.5), me.add(Math.cos(a) * 10, 0.2, Math.sin(a) * 10)); }
                Fx.shock(l, r, me, 10, 10);
                Fx.flash(l, r, h, 5);
            }
            case 64 -> {
                c.dash(0, 1.3);
                ServerEvents.noFall(p, 120);
                Fx.column(l, r, me, 10, 8);
                Fx.wings(l, r, me, p.getYRot());
                Fx.spiral(l, r, me, 8, 1.2, 3, 14, true);
                ServerEvents.later(15, () -> {
                    Vec3 q = p.position().add(0, 1, 0);
                    for (int i = 1; i <= 3; i++) { int k = i; ServerEvents.later(k * 2, () -> Fx.sphere(l, r, q, k * 3)); }
                    Fx.flash(l, r, q, 8);
                    Fx.burst(l, r, q, 90, 0.9);
                    c.area(p.position(), 9, 11);
                    effect(p, MobEffects.SLOW_FALLING, 80, 0);
                });
            }
            case 65 -> {
                Vec3 d = p.getLookAngle();
                for (int i = 1; i <= 8; i++) {
                    Vec3 v = p.getEyePosition().add(d.scale(i * 2.5 * c.reach));
                    ServerEvents.later(i * 2, () -> {
                        Fx.ringN(l, r, v, 2.6, d);
                        Fx.line(l, r, v.add(0, -2.6, 0), v.add(0, 2.6, 0));
                        Fx.flash(l, r, v, 2);
                        c.area(v, 2.5, 9);
                    });
                }
            }
            case 66 -> {
                Vec3 v = c.aim(40);
                Fx.rune(l, r, v.add(0, 14, 0), 12, 0);
                Fx.ring(l, r, v.add(0, 14, 0), 9);
                Fx.ring(l, r, v.add(0, 14, 0), 6);
                Fx.flash(l, r, v.add(0, 14, 0), 8);
                for (int i = 0; i < 10; i++) {
                    int k = i;
                    ServerEvents.later(i * 8, () -> {
                        Vec3 s = k == 9 ? v : v.add(l.random.nextGaussian() * 3, 0, l.random.nextGaussian() * 3);
                        Fx.pillar(l, r, s, 14);
                        Fx.flash(l, r, s, 4);
                        c.area(s, k == 9 ? 10 : 4, k == 9 ? 14 : 6);
                        if (k == 9) { Fx.shock(l, r, v, 10, 10); Fx.flash(l, r, v.add(0, 1, 0), 10); Fx.burst(l, r, v.add(0, 1, 0), 120, 1.0); }
                    });
                }
            }
            // ---------- Небесный престол ----------
            case 70 -> {
                for (int i = 0; i < 3; i++) Fx.wheel(l, r, p, 1.0, 2.2f + i * 0.7f, 0.05f + i * 0.02f, i * 2.1f, 160 + extra);
                Fx.flash(l, r, chest, 3);
                zone(c, me, 6, 160 + extra, 10, (ctx, center) -> {
                    Vec3 at = ctx.p.position().add(0, 1, 0);
                    for (LivingEntity e : ctx.enemies(at, 5)) ctx.hit(e, 3);
                });
            }
            case 71 -> {
                if (t == null) return false;
                ServerEvents.silence(t, 100 + extra);
                Fx.rune(l, r, t.position().add(0, 2.8, 0), 1.2, 0);
                Fx.streak(l, r, t.position().add(0, 6, 0), t.position());
                for (int k = 0; k < 4; k++) Fx.line(l, r, t.position().add(0, 2.8, 0), t.position().add(Math.cos(k * 1.57) * 1.5, 0.2, Math.sin(k * 1.57) * 1.5));
                Fx.sphere(l, r, t.position().add(0, 1, 0), 1.5);
                Fx.flash(l, r, t.position().add(0, 1, 0), 3);
            }
            case 72 -> {
                if (t == null) return false;
                Vec3 center = t.position();
                Fx.dome(l, r, center.add(0, 1, 0), 9, 240 + extra);
                Fx.runeFor(l, r, center, 8, 240 + extra);
                Fx.flash(l, r, center.add(0, 1, 0), 5);
                zone(c, center, 9, 240 + extra, 10, (ctx, o) -> {
                    for (int k = 0; k < 10; k++) Fx.vel(ctx.level, ctx.race, o.add(ctx.level.random.nextGaussian() * 3, 1 + ctx.level.random.nextGaussian() * 3, ctx.level.random.nextGaussian() * 3), new Vec3(0, 0.02, 0));
                    for (LivingEntity e : List.of(t, ctx.p)) if (e.isAlive() && e.level() == ctx.level && e.position().distanceTo(o) > 9) tp(e, o.x, o.y, o.z);
                });
            }
            case 73 -> {
                Fx.eye(l, r, me.add(0, 6, 0), 3, look);
                Fx.shock(l, r, me, 12, 10);
                for (LivingEntity e : c.enemies(me, 40)) {
                    effect(e, MobEffects.GLOWING, 200 + extra, 0);
                    ServerEvents.mark(e, 200 + extra);
                    Fx.eye(l, r, e.position().add(0, e.getBbHeight() + 0.7, 0), 0.5, look.scale(-1));
                    Fx.line(l, r, me.add(0, 6, 0), e.position().add(0, e.getBbHeight() + 0.7, 0));
                }
            }
            case 74 -> {
                Vec3 v = c.aim(24);
                Fx.flash(l, r, v.add(0, 1, 0), 4);
                Fx.shock(l, r, v, 8, 6);
                Fx.runeFor(l, r, v, 7, 160 + extra);
                zone(c, v, 8, 160 + extra, 5, (ctx, center) -> {
                    for (int k = 0; k < 5; k++) {
                        Vec3 q = center.add(ctx.level.random.nextGaussian() * 3, 1 + ctx.level.random.nextDouble() * 6, ctx.level.random.nextGaussian() * 3);
                        Fx.vel(ctx.level, ctx.race, q, new Vec3(0, -0.7, 0));
                    }
                    for (LivingEntity e : ctx.enemies(center, 8)) { effect(e, MobEffects.JUMP, 30, 128); effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 2); e.setDeltaMovement(e.getDeltaMovement().add(0, -0.8, 0)); e.hurtMarked = true; }
                });
            }
            case 75 -> {
                if (t == null) return false;
                Fx.domeShrink(l, r, t, 1.0, 2.2, 0.2, 14);
                Fx.flash(l, r, t.position().add(0, 1, 0), 3);
                ServerEvents.erase(t, 60 + extra);
                ServerEvents.later(60 + extra, () -> {
                    if (!t.isAlive()) return;
                    Fx.sphere(l, r, t.position().add(0, 1, 0), 2);
                    Fx.flash(l, r, t.position().add(0, 1, 0), 5);
                    Fx.burst(l, r, t.position().add(0, 1, 0), 40, 0.5);
                    Fx.shock(l, r, t.position(), 4, 6);
                    c.hit(t, 12);
                });
            }
            case 76 -> {
                Fx.flash(l, r, chest, 8);
                Fx.rune(l, r, me, 8, 0);
                for (int i = 0; i < 5; i++) {
                    int k = i;
                    ServerEvents.later(k * 3, () -> {
                        Fx.ring(l, r, p.position().add(0, 3 + k * 2, 0), 4 + k * 1.5);
                        Fx.ringN(l, r, p.position().add(0, 3 + k * 2, 0), 3 + k, new Vec3(Math.cos(k), 0.5, Math.sin(k)));
                    });
                }
                for (LivingEntity e : c.enemies(me, 20)) ServerEvents.hold(e, 70 + extra);
                ServerEvents.later(55, () -> {
                    for (LivingEntity e : c.enemies(p.position(), 20)) { Fx.pillar(l, r, e.position(), 20); Fx.flash(l, r, e.position().add(0, 1, 0), 4); c.hit(e, 20); }
                    Fx.shock(l, r, p.position(), 20, 12);
                    Fx.flash(l, r, p.position().add(0, 1, 0), 10);
                    Fx.burst(l, r, p.position().add(0, 1, 0), 120, 1.0);
                });
            }
            default -> { return false; }
        }
        return true;
    }

    private static void buff(ServerPlayer p, int ticks, int amp) {
        effect(p, MobEffects.MOVEMENT_SPEED, ticks, amp);
        effect(p, MobEffects.DAMAGE_BOOST, ticks, amp);
        effect(p, MobEffects.REGENERATION, ticks, amp);
    }

    static void cleanse(LivingEntity e) {
        List<MobEffect> bad = e.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(x -> !x.isBeneficial()).toList();
        bad.forEach(e::removeEffect);
    }

    /** Дождь из стрел (style 0) или осколков (style 1). */
    private static void rain(Ctx c, Vec3 v, int waves, float dmg, int style) {
        Fx.rune(c.level, c.race, v, 4, 0);
        for (int i = 0; i < waves; i++) ServerEvents.later(4 + i * 4, () -> {
            Vec3 s = v.add(c.level.random.nextGaussian() * 1.4, 0, c.level.random.nextGaussian() * 1.4);
            Vec3 top = style == 1 ? s.add(3, 10, 2) : s.add(0, 10, 0);
            Fx.streak(c.level, c.race, top, s);
            Fx.burst(c.level, c.race, s, 10, 0.3);
            c.area(s, 2, dmg);
        });
    }

    interface ZoneTick { void run(Ctx c, Vec3 center); }

    private static void zone(Ctx c, Vec3 center, double radius, int ticks, int step, ZoneTick body) {
        for (int i = 0; i < ticks; i += step) ServerEvents.later(i, () -> {
            if (!c.p.isAlive() || c.p.serverLevel() != c.level) return;
            body.run(c, center);
        });
    }
}
