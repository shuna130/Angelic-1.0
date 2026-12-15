package com.angelic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Движок способностей UNDEAD и SPIRITUAL: поведение берётся из таблицы Defs. */
final class Generic {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private static void fx(Abilities.Ctx c, D d, LivingEntity e) {
        if (d.slow > 0) Abilities.effect(e, MobEffects.MOVEMENT_SLOWDOWN, d.slow, 1);
        if (d.poison > 0) Abilities.effect(e, MobEffects.POISON, d.poison, 0);
        if (d.weak > 0) Abilities.effect(e, MobEffects.WEAKNESS, d.weak, 0);
        if (d.fire > 0) e.setSecondsOnFire(d.fire);
        if (d.lift > 0) Abilities.effect(e, MobEffects.LEVITATION, d.lift, 0);
        if (d.hold > 0) ServerEvents.hold(e, d.hold);
        if (d.knock > 0) Abilities.push(e, c.p.position(), d.knock, 0.35);
    }

    private static void hitOne(Abilities.Ctx c, D d, LivingEntity e) {
        if (d.dmg > 0) c.hit(e, d.dmg);
        fx(c, d, e);
    }

    static boolean run(Abilities.Ctx c, int slot) {
        D d = Defs.get(c.race, slot);
        if (d == null) return false;
        ServerPlayer p = c.p;
        ServerLevel l = c.level;
        int r = c.race;
        Vec3 me = p.position(), eye = p.getEyePosition(), look = p.getLookAngle(), chest = me.add(0, 1, 0);
        Vec3 flat = look.multiply(1, 0, 1).lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : look.multiply(1, 0, 1).normalize();
        Vec3 from = eye.add(look.scale(0.8)).add(0, -0.35, 0);

        switch (d.t) {
            case SHOT -> {
                Vec3 end = c.aim(d.range);
                Fx.flash(l, r, from, 2);
                for (int i = 0; i < d.count; i++) {
                    int k = i;
                    Vec3 e2 = d.count > 1 ? end.add((l.random.nextDouble() - 0.5) * 2.4, (l.random.nextDouble() - 0.5), (l.random.nextDouble() - 0.5) * 2.4) : end;
                    int fly = Math.max(2, (int) (from.distanceTo(e2) / 2.5));
                    ServerEvents.later(k * 3, () -> {
                        Fx.bolt(l, r, from, e2, fly);
                        ServerEvents.later(fly, () -> {
                            for (LivingEntity e : c.enemies(e2, d.rad)) hitOne(c, d, e);
                            Fx.flash(l, r, e2, 2);
                            Fx.burst(l, r, e2, 12, 0.35);
                            if (d.count == 1) Fx.shock(l, r, e2, d.rad + 1, 6);
                        });
                    });
                }
            }
            case PIERCE -> {
                Vec3 end = c.aim(d.range), from2 = eye.add(0, -0.3, 0);
                Set<LivingEntity> hits = new HashSet<>();
                int n = (int) from2.distanceTo(end) + 1;
                for (int i = 1; i <= n; i++) hits.addAll(c.enemies(from2.lerp(end, i / (double) n), 1.1));
                for (LivingEntity e : hits) hitOne(c, d, e);
                Fx.beam(l, r, from2.add(look.scale(0.4)), end, 0.6, 6);
                Fx.flash(l, r, end, 3);
                Fx.burst(l, r, end, 14, 0.4);
            }
            case MELEE -> {
                LivingEntity t = c.target(d.range);
                if (t == null || t.distanceTo(p) > d.range + 0.5) return false;
                Fx.slash(l, r, chest.add(look.scale(1.2)), look, 1.6, 2.4);
                hitOne(c, d, t);
                if (d.selfHeal > 0) Extra.heal(p, d.selfHeal);
                Fx.shock(l, r, t.position(), 2.5, 5);
            }
            case TARGET -> {
                LivingEntity t = c.target(d.range);
                if (t == null) return false;
                Vec3 tc = t.position().add(0, 1, 0);
                Fx.stream(l, r, chest, tc, 6, 0.4);
                Fx.runeFor(l, r, t.position(), 1.4, 36);
                Fx.flash(l, r, tc, 3);
                hitOne(c, d, t);
                if (d.selfHeal > 0) Extra.heal(p, d.selfHeal);
            }
            case AREA -> {
                for (LivingEntity e : c.enemies(me, d.rad)) hitOne(c, d, e);
                Fx.shock(l, r, me, d.rad, 7);
                Fx.flash(l, r, chest, 4);
                Fx.burst(l, r, chest, 36, 0.5);
            }
            case AREA_AIM -> {
                Vec3 v = c.aim(d.range);
                Fx.runeFor(l, r, v, d.rad + 0.8, 16);
                ServerEvents.later(10, () -> {
                    for (LivingEntity e : c.enemies(v, d.rad)) hitOne(c, d, e);
                    Fx.column(l, r, v, 6, 3);
                    Fx.shock(l, r, v, d.rad + 1, 6);
                    Fx.flash(l, r, v.add(0, 1, 0), 4);
                    Fx.burst(l, r, v.add(0, 1, 0), 24, 0.5);
                });
            }
            case ZONE_SELF, ZONE_AIM -> {
                Vec3 center = d.t == D.T.ZONE_SELF ? me : c.aim(d.range);
                int dur = d.count * d.step + 10;
                if (d.rad >= 3 || d.t == D.T.ZONE_SELF) Fx.dome(l, r, center.add(0, 1, 0), d.rad, dur);
                Fx.runeFor(l, r, center, d.rad, dur);
                Fx.flash(l, r, center.add(0, 1, 0), 3);
                for (int i = 0; i < d.count; i++) ServerEvents.later(i * d.step, () -> {
                    if (!p.isAlive()) return;
                    Vec3 cc = d.t == D.T.ZONE_SELF ? p.position() : center;
                    for (LivingEntity e : c.enemies(cc, d.rad)) {
                        hitOne(c, d, e);
                        if (d.pullS > 0) Abilities.push(e, cc, -d.pullS, 0.1);
                    }
                    Fx.burst(l, r, cc.add(0, 1, 0), 10, 0.3);
                });
            }
            case RAIN -> {
                Vec3 v = c.aim(d.range);
                Fx.runeFor(l, r, v, d.rad + 1, 8 + d.count * 4);
                for (int i = 0; i < d.count; i++) ServerEvents.later(4 + i * 4, () -> {
                    Vec3 s = v.add(l.random.nextGaussian() * 1.4, 0, l.random.nextGaussian() * 1.4);
                    Fx.streak(l, r, s.add(1, 10, 1), s);
                    Fx.burst(l, r, s, 6, 0.3);
                    for (LivingEntity e : c.enemies(s, d.rad)) hitOne(c, d, e);
                });
            }
            case DASH -> {
                c.dash(d.dist * 0.33 * c.reach, 0.1);
                ServerEvents.noFall(p, 40);
                Set<LivingEntity> hit = new HashSet<>();
                Fx.burst(l, r, chest, 12, 0.3);
                for (int i = 0; i < 8; i++) ServerEvents.later(i, () -> {
                    Fx.dot(l, r, p.position().add(0, 1, 0), 3, 0.3);
                    for (LivingEntity e : c.enemies(p.position().add(0, 1, 0), 2)) if (hit.add(e)) hitOne(c, d, e);
                });
            }
            case BLINK -> {
                Vec3 target = eye.add(look.scale(d.dist));
                BlockHitResult br = l.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                Vec3 dest = br.getType() == HitResult.Type.MISS ? target : br.getLocation().subtract(look.scale(0.8));
                Vec3 feet = dest.subtract(0, p.getEyeHeight(), 0);
                for (int i = 0; i < 3 && !l.noCollision(p, p.getBoundingBox().move(feet.subtract(me))); i++) feet = me.lerp(feet, 0.7);
                Fx.burst(l, r, chest, 20, 0.35);
                Fx.ringN(l, r, chest.add(look), 1.2, look);
                Abilities.tp(p, feet.x, feet.y, feet.z);
                p.fallDistance = 0;
                Fx.burst(l, r, feet.add(0, 1, 0), 16, 0.3);
                Fx.flash(l, r, feet.add(0, 1, 0), 3);
            }
            case PULL -> {
                LivingEntity t = c.target(d.range);
                if (t == null) return false;
                Vec3 dir = me.subtract(t.position()).normalize().scale(d.pullS);
                t.setDeltaMovement(dir.x, 0.25, dir.z);
                t.hurtMarked = true;
                Fx.line(l, r, chest, t.position().add(0, 1, 0));
                Fx.flash(l, r, t.position().add(0, 1, 0), 3);
                hitOne(c, d, t);
            }
            case SHIELD -> {
                if (d.absorb > 0) Extra.absorb(p, d.absorb, d.ticks);
                else ServerEvents.shield(p, d.ticks, d.factor);
                if (d.front) Extra.front(p, d.ticks);
                if (d.noAtk) Extra.noAttack(p, d.ticks);
                Fx.domeFollow(l, r, p, 1.0, 2.2, d.ticks);
                Fx.flash(l, r, chest, 3);
                Fx.burst(l, r, chest, 16, 0.25);
            }
            case HEAL -> {
                Extra.hot(p, d.heal, d.ticks);
                Fx.spiral(l, r, me, 2.6, 0.9, 3, 14, true);
                Fx.domeFollow(l, r, p, 1.0, 1.5, d.ticks);
                Fx.flash(l, r, chest, 3);
            }
            case SUMMON -> Extra.summon(c, d.zomb, d.skel, d.ticks);
            case WAVE -> {
                Fx.flash(l, r, eye.add(look), 2);
                for (int i = 0; i < d.count; i++) {
                    int k = i;
                    ServerEvents.later(k * 5, () -> {
                        Vec3 q = p.position().add(flat.scale(d.dist * (k + 1)));
                        Fx.shock(l, r, q, d.rad, 6);
                        Fx.column(l, r, q, 3, 3);
                        for (LivingEntity e : c.enemies(q, d.rad)) hitOne(c, d, e);
                    });
                }
            }
            case CHAIN -> {
                LivingEntity first = c.target(d.range);
                if (first == null) first = c.enemies(c.aim(d.range), 6).stream().findFirst().orElse(null);
                if (first == null) return false;
                List<LivingEntity> seen = new ArrayList<>();
                LivingEntity cur = first;
                Vec3 prev = chest;
                for (int i = 0; i < d.count && cur != null; i++) {
                    LivingEntity tgt = cur;
                    Vec3 a = prev, b = tgt.position().add(0, 1, 0);
                    ServerEvents.later(i * 3, () -> { Fx.line(l, r, a, b); Fx.flash(l, r, b, 2); if (tgt.isAlive()) hitOne(c, d, tgt); });
                    seen.add(tgt);
                    prev = b;
                    cur = c.enemies(tgt.position(), 8).stream().filter(x -> !seen.contains(x)).min(Comparator.comparingDouble(x -> x.distanceToSqr(tgt))).orElse(null);
                }
            }
            case INVIS -> {
                Abilities.effect(p, MobEffects.INVISIBILITY, d.ticks, 0);
                Extra.invis(p, d.ticks);
                Fx.burst(l, r, chest, 26, 0.4);
                Fx.dome(l, r, chest, 1.8, 16);
                for (LivingEntity e : c.enemies(me, 14)) if (e instanceof net.minecraft.world.entity.Mob m) m.setTarget(null);
            }
            case STREAM -> {
                for (int i = 0; i < d.ticks; i += 4) ServerEvents.later(i, () -> {
                    if (!p.isAlive()) return;
                    Vec3 o = p.getEyePosition().add(0, -0.3, 0), lk = p.getLookAngle(), end = o.add(lk.scale(8));
                    Fx.beam(l, r, o.add(lk.scale(0.5)), end, 0.5, 2);
                    Set<LivingEntity> hits = new HashSet<>();
                    for (int j = 1; j <= 8; j++) hits.addAll(c.enemies(o.add(lk.scale(j)), 1.1));
                    for (LivingEntity e : hits) { hitOne(c, d, e); Abilities.push(e, p.position(), 0.2, 0.05); }
                });
            }
            case WALL -> Extra.wall(c, d, flat);
            case BUFF -> {
                if (d.speedT > 0) Abilities.effect(p, MobEffects.MOVEMENT_SPEED, d.speedT, 1);
                if (d.firstHit > 0) Extra.firstHit(p, d.speedT, d.firstHit);
                if (d.reap) Extra.reap(p, d.ticks, d.reapCap, d.selfHeal, d.reapBonus);
                Fx.domeFollow(l, r, p, 1.0, 1.9, Math.max(40, d.ticks));
                Fx.spiral(l, r, me, 3, 1, 3, 12, true);
                Fx.flash(l, r, chest, 4);
                Fx.burst(l, r, chest, 24, 0.4);
            }
            default -> { return false; }
        }
        return true;
    }
}
