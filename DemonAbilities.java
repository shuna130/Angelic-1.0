package com.angelic;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;
import java.util.function.Consumer;

/** DEMONIC: 8 рас по 6 активных способностей и ультимейту. Значения урона заданы в единицах здоровья (сердце = 2). */
final class DemonAbilities {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    static boolean run(Abilities.Ctx c, int slot) {
        ServerPlayer p = c.p;
        ServerLevel l = c.level;
        int r = c.race;
        Vec3 me = p.position(), eye = p.getEyePosition(), look = p.getLookAngle(), chest = me.add(0, 1, 0);
        Vec3 flat = look.multiply(1, 0, 1).lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : look.multiply(1, 0, 1).normalize();
        LivingEntity t = c.target(24);
        int extra = c.up * 10;

        switch (r * 10 + slot) {
            // ---------- Демон ----------
            case 80 -> shot(c, 28, 8, 2.2, true);
            case 81 -> {
                if (t == null || t.distanceTo(p) > 5) return false;
                Fx.slash(l, r, chest.add(look.scale(1.2)), look, 1.7, 2.6);
                c.hit(t, 6);
                Abilities.push(t, me, 1.2, 0.4);
                Fx.shock(l, r, t.position(), 3, 5);
                Fx.flash(l, r, t.position().add(0, 1, 0), 3);
            }
            case 82 -> {
                c.dash(1.8 * c.reach, 0.15);
                ServerEvents.noFall(p, 40);
                Fx.burst(l, r, chest, 10, 0.3);
                Set<LivingEntity> hit = new HashSet<>();
                for (int i = 0; i < 8; i++) ServerEvents.later(i, () -> {
                    Fx.dot(l, r, p.position().add(0, 1, 0), 3, 0.3);
                    for (LivingEntity e : c.enemies(p.position().add(0, 1, 0), 2)) if (hit.add(e)) { c.hit(e, 4); Abilities.push(e, p.position(), 0.8, 0.3); e.setSecondsOnFire(2); }
                });
            }
            case 83 -> {
                if (t == null) return false;
                Vec3 tc = t.position().add(0, 1, 0);
                Fx.line(l, r, chest, tc);
                Fx.stream(l, r, chest, tc, 6, 0.5);
                Fx.runeFor(l, r, t.position(), 1.4, 30);
                c.hit(t, 4);
                t.setSecondsOnFire(3);
                Vec3 pull = me.subtract(t.position()).normalize().scale(1.1);
                t.setDeltaMovement(pull.x, 0.3, pull.z);
                t.hurtMarked = true;
            }
            case 84 -> {
                Fx.runeFor(l, r, me, 4, 100);
                Fx.shock(l, r, me, 4, 8);
                pulses(c, me, 4, 5, 20, 2f, true, null);
            }
            case 85 -> {
                ServerEvents.shield(p, 80, 0.5f);
                Fx.domeFollow(l, r, p, 1.0, 2.2, 80);
                Fx.flash(l, r, chest, 3);
                Fx.burst(l, r, chest, 20, 0.25);
            }
            case 86 -> {
                Fx.rune(l, r, me, 5, 0);
                Fx.flash(l, r, chest, 5);
                for (int i = 0; i < 4; i++) {
                    int k = i;
                    ServerEvents.later(k * 6, () -> {
                        Vec3 q = p.position().add(flat.scale(3 + k * 3));
                        Fx.shock(l, r, q, 4, 6);
                        Fx.column(l, r, q, 5, 3);
                        for (LivingEntity e : c.enemies(q, 4)) { c.hit(e, 5); e.setSecondsOnFire(3); }
                    });
                }
                Fx.burst(l, r, chest, 60, 0.5);
            }
            // ---------- Демон теней ----------
            case 90 -> shot(c, 28, 6, 2.0, false);
            case 91 -> {
                Abilities.effect(p, MobEffects.INVISIBILITY, 80 + extra, 0);
                Abilities.effect(p, MobEffects.MOVEMENT_SPEED, 80, 1);
                decoy(c, me, 80);
                Fx.burst(l, r, chest, 30, 0.4);
                Fx.dome(l, r, chest, 2, 20);
                for (LivingEntity e : c.enemies(me, 16)) if (e instanceof Mob m) m.setTarget(null);
            }
            case 92 -> {
                Vec3 dest = t != null ? t.position().subtract(flat.scale(1.2)) : c.aim(10).subtract(look);
                Fx.ringN(l, r, chest.add(look), 1.3, look);
                Fx.burst(l, r, chest, 20, 0.3);
                Abilities.tp(p, dest.x, dest.y, dest.z);
                Fx.ringN(l, r, dest.add(0, 1, 0), 1.3, look);
                Fx.flash(l, r, dest.add(0, 1, 0), 3);
                if (t != null) for (LivingEntity e : c.enemies(dest, 3)) c.hit(e, 6);
            }
            case 93 -> {
                if (t == null) return false;
                ServerEvents.hold(t, 50 + extra);
                c.hit(t, 2);
                Fx.runeFor(l, r, t.position(), 1.6, 60);
                Fx.spiral(l, r, t.position(), 2, 0.7, 3, 10, true);
                for (int k = 0; k < 4; k++) Fx.line(l, r, t.position().add(Math.cos(k * 1.57) * 2, 0, Math.sin(k * 1.57) * 2), t.position().add(0, 1, 0));
            }
            case 94 -> {
                decoy(c, me.add(look.scale(2)), 120);
                Abilities.effect(p, MobEffects.MOVEMENT_SPEED, 60, 0);
                Fx.burst(l, r, chest, 24, 0.3);
                Fx.runeFor(l, r, me.add(look.scale(2)), 1.2, 40);
            }
            case 95 -> {
                Vec3 v = c.aim(18);
                Fx.dome(l, r, v.add(0, 1, 0), 5, 80);
                Fx.runeFor(l, r, v, 5, 80);
                pulses(c, v, 5, 4, 20, 2f, false, e -> { Abilities.effect(e, MobEffects.BLINDNESS, 30, 0); Abilities.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1); });
            }
            case 96 -> {
                Fx.dome(l, r, chest, 12, 160);
                Fx.runeFor(l, r, me, 11, 160);
                Fx.flash(l, r, chest, 5);
                pulses(c, me, 12, 8, 20, 3f, false, e -> { Abilities.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1); Fx.pillar(l, r, e.position(), 4); });
            }
            // ---------- Демон пламени ----------
            case 100 -> {
                Vec3 end = c.pierce(30, 8);
                Fx.beam(l, r, eye.add(look.scale(0.5)).add(0, -0.3, 0), end, 0.4, 5);
                for (LivingEntity e : c.enemies(end, 2.5)) e.setSecondsOnFire(4);
                Fx.flash(l, r, end, 3);
                Fx.burst(l, r, end, 20, 0.4);
            }
            case 101 -> rain(c, c.aim(22), 6, 2f, true);
            case 102 -> {
                Vec3 v = c.aim(22);
                Fx.runeFor(l, r, v, 3, 14);
                ServerEvents.later(10, () -> {
                    for (LivingEntity e : c.enemies(v, 4)) { c.hit(e, 10); e.setSecondsOnFire(4); }
                    Fx.column(l, r, v, 4, 4);
                    Fx.shock(l, r, v, 4.5, 7);
                    Fx.flash(l, r, v.add(0, 1, 0), 4);
                    Fx.burst(l, r, v.add(0, 1, 0), 50, 0.6);
                });
            }
            case 103 -> {
                Fx.wings(l, r, me, p.getYRot());
                waveFwd(c, 3, 3.5, 3.2, 2f, 5, true);
            }
            case 104 -> {
                Vec3 right = new Vec3(-flat.z, 0, flat.x), base = me.add(flat.scale(7));
                for (int i = -4; i <= 4; i++) Fx.column(l, r, base.add(right.scale(i)), 3, 90);
                Fx.flash(l, r, base.add(0, 1, 0), 4);
                for (int i = 0; i < 5; i++) ServerEvents.later(i * 20, () -> {
                    for (LivingEntity e : c.enemies(base, 7)) {
                        Vec3 rel = e.position().subtract(base);
                        if (Math.abs(rel.dot(right)) <= 4.6 && Math.abs(rel.dot(flat)) <= 1.6) { c.hit(e, 2); e.setSecondsOnFire(3); }
                    }
                });
            }
            case 105 -> {
                ServerEvents.boost(p, 160, 1.3f);
                Abilities.effect(p, MobEffects.FIRE_RESISTANCE, 160, 0);
                Fx.spiral(l, r, me, 3, 1, 3, 12, true);
                Fx.domeFollow(l, r, p, 1.0, 1.8, 160);
                Fx.flash(l, r, chest, 4);
                Fx.burst(l, r, chest, 30, 0.4);
            }
            case 106 -> {
                Vec3 v = c.aim(24);
                Fx.runeFor(l, r, v, 7, 120);
                Fx.flash(l, r, v.add(0, 1, 0), 4);
                for (int i = 0; i < 7; i++) {
                    int k = i;
                    ServerEvents.later(8 + k * 16, () -> {
                        for (int j = 0; j < 3; j++) Fx.column(l, r, v.add(l.random.nextGaussian() * 3, 0, l.random.nextGaussian() * 3), 6 + j * 2, 4);
                        for (LivingEntity e : c.enemies(v, 6)) { c.hit(e, 4); e.setSecondsOnFire(4); }
                        Fx.shock(l, r, v, 7, 8);
                        Fx.burst(l, r, v.add(0, 1, 0), 40, 0.6);
                        if (k == 6) { Fx.pillar(l, r, v, 18); Fx.flash(l, r, v.add(0, 1, 0), 8); }
                    });
                }
            }
            // ---------- Пожиратель душ ----------
            case 110 -> {
                if (t == null || t.distanceTo(p) > 14) return false;
                Vec3 tc = t.position().add(0, 1, 0);
                Fx.stream(l, r, tc, chest, 10, 0.8);
                Fx.stream(l, r, tc, chest, 10, -0.8);
                c.hit(t, 6);
                p.heal(3);
                Fx.flash(l, r, chest, 2);
            }
            case 111 -> shot(c, 26, 8, 1.8, false);
            case 112 -> {
                if (t == null) return false;
                ServerEvents.hold(t, 50 + extra);
                c.hit(t, 4);
                Fx.runeFor(l, r, t.position(), 1.5, 60);
                for (int k = 0; k < 4; k++) Fx.line(l, r, t.position().add(Math.cos(k * 1.57) * 2, 0, Math.sin(k * 1.57) * 2), t.position().add(0, 1.2, 0));
                Fx.spiral(l, r, t.position(), 2, 0.6, 3, 10, true);
            }
            case 113 -> {
                if (c.enemies(me, 8).isEmpty()) return false;
                Fx.runeFor(l, r, me, 8, 45);
                for (int i = 0; i < 5; i++) ServerEvents.later(i * 8, () -> {
                    for (LivingEntity e : c.enemies(p.position(), 8)) { Fx.stream(l, r, e.position().add(0, 1, 0), p.position().add(0, 1, 0), 6, 0.5); c.hit(e, 2); }
                });
            }
            case 114 -> {
                List<LivingEntity> es = c.enemies(me, 16);
                if (es.isEmpty()) return false;
                for (int i = 0; i < 6; i++) {
                    LivingEntity e = es.get(i % es.size());
                    ServerEvents.later(i * 4, () -> Fx.stream(l, r, p.position().add(0, 1.4, 0), e.position().add(0, 1, 0), 8, 1.5));
                    ServerEvents.later(i * 4 + 8, () -> { if (e.isAlive()) c.hit(e, 2); });
                }
            }
            case 115 -> {
                p.heal(8);
                Abilities.cleanse(p);
                Fx.column(l, r, me, 3, 8);
                Fx.spiral(l, r, me, 2.6, 0.9, 3, 14, true);
                Fx.domeFollow(l, r, p, 1.0, 1.6, 24);
                Fx.flash(l, r, chest, 3);
            }
            case 116 -> {
                Fx.rune(l, r, me, 6, 0);
                Fx.dome(l, r, chest, 14, 120);
                Fx.flash(l, r, chest, 5);
                for (int i = 0; i < 10; i++) ServerEvents.later(i * 8, () -> {
                    int n = 0;
                    for (LivingEntity e : c.enemies(p.position(), 14)) {
                        c.hit(e, 3);
                        if (n++ < 6) Fx.stream(l, r, p.position().add(0, 1.4, 0), e.position().add(0, 1, 0), 6, 1.2);
                    }
                });
            }
            // ---------- Демон бездны ----------
            case 120 -> {
                Vec3 end = c.aim(26), from = eye.add(look.scale(0.8)).add(0, -0.35, 0);
                int fly = Math.max(3, (int) (from.distanceTo(end) / 2.0));
                Fx.bolt(l, r, from, end, fly);
                ServerEvents.later(fly, () -> {
                    for (LivingEntity e : c.enemies(end, 2.6)) c.hit(e, 8);
                    pull(c, end, 5, 0.6);
                    Fx.dome(l, r, end, 2.6, 16);
                    Fx.flash(l, r, end, 4);
                    Fx.burst(l, r, end, 30, 0.4);
                });
            }
            case 121 -> {
                Vec3 v = c.aim(18);
                Fx.ringN(l, r, v.add(0, 1.2, 0), 2.4, look);
                Fx.ringN(l, r, v.add(0, 1.2, 0), 1.6, look);
                Fx.crack(l, r, v, 3);
                ServerEvents.later(8, () -> {
                    for (LivingEntity e : c.enemies(v, 3)) c.hit(e, 6);
                    pull(c, v, 5, 0.5);
                    Fx.flash(l, r, v.add(0, 1.2, 0), 4);
                    Fx.burst(l, r, v.add(0, 1.2, 0), 30, 0.4);
                });
            }
            case 122 -> {
                Vec3 v = c.aim(20);
                Fx.dome(l, r, v.add(0, 1, 0), 5, 70);
                Fx.runeFor(l, r, v, 5, 70);
                pulses(c, v, 6, 5, 14, 2f, false, e -> pull(c, v, 6, 0.7));
            }
            case 123 -> {
                Vec3 v = c.aim(10).subtract(look.scale(0.5));
                Fx.ringN(l, r, chest.add(look), 1.3, look);
                Fx.burst(l, r, chest, 24, 0.35);
                Abilities.tp(p, v.x, v.y, v.z);
                Fx.ringN(l, r, v.add(0, 1, 0), 1.3, look);
                Fx.flash(l, r, v.add(0, 1, 0), 3);
            }
            case 124 -> {
                Vec3 v = c.aim(16);
                Fx.dome(l, r, v.add(0, 1, 0), 6, 100);
                Fx.runeFor(l, r, v, 6, 100);
                pulses(c, v, 6, 4, 25, 2f, false, e -> { Abilities.effect(e, MobEffects.CONFUSION, 60, 0); Abilities.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 1); });
            }
            case 125 -> {
                ServerEvents.shield(p, 100, 0.5f);
                Fx.domeFollow(l, r, p, 1.0, 2.6, 100);
                Fx.shock(l, r, me, 4, 8);
                Fx.flash(l, r, chest, 3);
            }
            case 126 -> {
                Vec3 v = c.aim(24);
                Fx.dome(l, r, v.add(0, 2, 0), 3.5, 130);
                Fx.runeFor(l, r, v, 12, 130);
                Fx.flash(l, r, v.add(0, 2, 0), 5);
                pulses(c, v.add(0, 1, 0), 12, 6, 20, 4f, false, e -> pull(c, v, 12, 0.9));
                ServerEvents.later(125, () -> {
                    for (LivingEntity e : c.enemies(v, 12)) c.hit(e, 8);
                    Fx.shock(l, r, v, 12, 10);
                    Fx.flash(l, r, v.add(0, 2, 0), 8);
                    Fx.burst(l, r, v.add(0, 2, 0), 100, 0.9);
                });
            }
            // ---------- Демон крови ----------
            case 130 -> {
                c.pierce(12, 10);
                Fx.flash(l, r, eye.add(look), 2);
                for (int i = 0; i < 6; i++) { int k = i; ServerEvents.later(i, () -> Fx.slash(l, r, eye.add(look.scale(1.5 + k * 2)), look, 1.3, 2.4)); }
            }
            case 131 -> {
                Set<LivingEntity> hit = new HashSet<>();
                for (int i = 1; i <= 8; i++) {
                    int k = i;
                    ServerEvents.later(k * 2, () -> {
                        Vec3 q = p.position().add(flat.scale(1.5 * k));
                        Fx.column(l, r, q, 2.4, 2);
                        Fx.burst(l, r, q.add(0, 1, 0), 6, 0.3);
                        for (LivingEntity e : c.enemies(q, 1.6)) if (hit.add(e)) { c.hit(e, 8); Abilities.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 40, 1); }
                    });
                }
            }
            case 132 -> rain(c, c.aim(22), 6, 2f, false);
            case 133 -> {
                if (t == null || t.distanceTo(p) > 12) return false;
                Fx.stream(l, r, t.position().add(0, 1, 0), chest, 10, 0.8);
                c.hit(t, 8);
                p.heal(4);
                Fx.flash(l, r, chest, 2);
            }
            case 134 -> bloodStream(c);
            case 135 -> {
                ServerEvents.shield(p, 120, 0.5f);
                Fx.domeFollow(l, r, p, 1.0, 2.4, 120);
                Fx.spiral(l, r, me, 2.4, 1, 2, 10, true);
                Fx.flash(l, r, chest, 3);
            }
            case 136 -> {
                Fx.dome(l, r, chest, 14, 160);
                Fx.runeFor(l, r, me, 13, 160);
                Fx.vfx(l, Fx.V_RUNE, r, me.add(0, 16, 0), 9f, 0, UP, 160);
                Fx.flash(l, r, me.add(0, 16, 0), 6);
                pulses(c, me, 14, 8, 20, 4.5f, false, e -> { Fx.column(l, r, e.position(), 3, 3); p.heal(0.5f); });
            }
            // ---------- Древний демон ----------
            case 140 -> {
                Vec3 end = c.pierce(30, 12);
                Fx.beam(l, r, eye.add(look.scale(0.5)).add(0, -0.3, 0), end, 0.9, 8);
                Fx.runeFor(l, r, end, 2.5, 20);
                Fx.flash(l, r, end, 5);
                Fx.burst(l, r, end, 30, 0.5);
            }
            case 141 -> {
                Vec3 v = c.aim(20);
                Fx.runeFor(l, r, v, 4, 18);
                ServerEvents.later(16, () -> {
                    for (LivingEntity e : c.enemies(v, 4)) c.hit(e, 10);
                    Fx.column(l, r, v, 8, 4);
                    Fx.shock(l, r, v, 5, 7);
                    Fx.flash(l, r, v.add(0, 1, 0), 5);
                    Fx.burst(l, r, v.add(0, 1, 0), 40, 0.6);
                });
            }
            case 142 -> {
                Vec3 v = c.aim(18);
                Fx.runeFor(l, r, v, 5, 80);
                pulses(c, v, 5, 4, 20, 3f, false, e -> Abilities.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
            }
            case 143 -> {
                ServerEvents.shield(p, 140, 0.55f);
                Fx.domeFollow(l, r, p, 1.0, 2.8, 140);
                Fx.runeFor(l, r, me, 3, 60);
                Fx.flash(l, r, chest, 3);
            }
            case 144 -> {
                Fx.flash(l, r, eye.add(look), 3);
                waveFwd(c, 3, 4.5, 4.5, 4f, 6, false);
            }
            case 145 -> {
                Vec3 v = c.aim(20);
                Fx.ringN(l, r, v.add(0, 1.5, 0), 3, look);
                Fx.ringN(l, r, v.add(0, 1.5, 0), 2, new Vec3(-look.z, 0, look.x));
                Fx.crack(l, r, v, 3);
                pulses(c, v, 4, 3, 12, 6f, false, e -> Fx.burst(l, r, e.position().add(0, 1, 0), 8, 0.3));
            }
            case 146 -> {
                Fx.runeFor(l, r, me, 14, 150);
                Fx.dome(l, r, chest, 12, 150);
                Fx.flash(l, r, chest, 6);
                for (int i = 0; i < 8; i++) ServerEvents.later(i * 16, () -> Fx.shock(l, r, p.position(), 13, 10));
                pulses(c, me, 13, 8, 16, 5f, false, e -> Fx.pillar(l, r, e.position(), 5));
            }
            // ---------- Владыка ада ----------
            case 150 -> {
                Vec3 end = c.pierce(36, 14);
                Fx.beam(l, r, eye.add(look.scale(0.5)).add(0, -0.3, 0), end, 1.4, 10);
                Fx.pillar(l, r, end, 9);
                Fx.flash(l, r, end, 6);
                Fx.burst(l, r, end, 50, 0.6);
                for (LivingEntity e : c.enemies(end, 3)) e.setSecondsOnFire(5);
            }
            case 151 -> {
                Vec3 v = c.aim(22);
                Fx.ringN(l, r, v.add(0, 2, 0), 3, look);
                Fx.ringN(l, r, v.add(0, 2, 0), 2, look);
                Fx.runeFor(l, r, v, 3, 30);
                ServerEvents.later(18, () -> {
                    for (LivingEntity e : c.enemies(v, 3.5)) { c.hit(e, 12); e.setSecondsOnFire(4); }
                    Fx.column(l, r, v, 12, 5);
                    Fx.flash(l, r, v.add(0, 1, 0), 6);
                    Fx.burst(l, r, v.add(0, 1, 0), 50, 0.7);
                });
            }
            case 152 -> {
                Fx.slash(l, r, chest.add(look), look, 2.5, 3);
                waveFwd(c, 2, 4, 5, 4f, 6, false);
                Fx.shock(l, r, me, 8, 8);
            }
            case 153 -> {
                ServerEvents.shield(p, 160, 0.6f);
                Fx.domeFollow(l, r, p, 1.0, 2.8, 160);
                Fx.vfxF(l, Fx.V_RING, r, p, 2.3, 0.9f, 0, UP, 160);
                Fx.flash(l, r, chest, 4);
            }
            case 154 -> {
                Vec3 v = c.aim(24);
                Fx.vfx(l, Fx.V_RUNE, r, v.add(0, 9, 0), 5f, 0, UP, 100);
                Fx.flash(l, r, v.add(0, 9, 0), 6);
                Fx.runeFor(l, r, v, 7, 100);
                pulses(c, v, 7, 4, 25, 4f, true, e -> Fx.column(l, r, e.position(), 6, 3));
            }
            case 155 -> {
                ServerEvents.boost(p, 200, 1.3f);
                Fx.domeFollow(l, r, p, 1.0, 2.0, 200);
                Fx.runeFor(l, r, me, 3, 60);
                Fx.flash(l, r, chest, 5);
                Fx.spiral(l, r, me, 4, 1.2, 3, 14, true);
            }
            case 156 -> {
                Fx.runeFor(l, r, me, 14, 180);
                Fx.dome(l, r, chest, 14, 180);
                Fx.vfxF(l, Fx.V_RING, r, p, 2.6, 1.1f, 0, UP, 180);
                Fx.flash(l, r, chest, 8);
                for (int i = 0; i < 5; i++) ServerEvents.later(i * 30, () -> Fx.shock(l, r, p.position(), 14, 12));
                pulses(c, me, 14, 11, 16, 4f, true, e -> Fx.column(l, r, e.position(), 6, 4));
            }
            default -> { return false; }
        }
        return true;
    }

    /** Снаряд: летит к цели и взрывается в точке попадания. */
    private static void shot(Abilities.Ctx c, double range, float dmg, double radius, boolean fire) {
        ServerLevel l = c.level;
        int r = c.race;
        Vec3 end = c.aim(range), from = c.p.getEyePosition().add(c.p.getLookAngle().scale(0.8)).add(0, -0.35, 0);
        int fly = Math.max(2, (int) (from.distanceTo(end) / 2.5));
        Fx.flash(l, r, from, 2);
        Fx.bolt(l, r, from, end, fly);
        ServerEvents.later(fly, () -> {
            for (LivingEntity e : c.enemies(end, radius)) { c.hit(e, dmg); if (fire) e.setSecondsOnFire(3); }
            Fx.flash(l, r, end, 3);
            Fx.burst(l, r, end, 30, 0.4);
            Fx.shock(l, r, end, radius + 1, 6);
        });
    }

    /** Серия ударов по области: count раз с интервалом step тиков. */
    private static void pulses(Abilities.Ctx c, Vec3 center, double radius, int count, int step, float dmg, boolean fire, Consumer<LivingEntity> extra) {
        for (int i = 0; i < count; i++) ServerEvents.later(i * step, () -> {
            if (!c.p.isAlive()) return;
            for (LivingEntity e : c.enemies(center, radius)) {
                c.hit(e, dmg);
                if (fire) e.setSecondsOnFire(3);
                if (extra != null) extra.accept(e);
            }
        });
    }

    /** Волны вперёд от игрока. */
    private static void waveFwd(Abilities.Ctx c, int steps, double stepDist, double radius, float dmg, int tickStep, boolean fire) {
        ServerPlayer p = c.p;
        for (int i = 0; i < steps; i++) {
            int k = i;
            ServerEvents.later(k * tickStep, () -> {
                Vec3 look = p.getLookAngle().multiply(1, 0, 1);
                if (look.lengthSqr() < 1e-4) return;
                Vec3 q = p.position().add(look.normalize().scale(stepDist * (k + 1)));
                Fx.shock(c.level, c.race, q, radius, 6);
                Fx.column(c.level, c.race, q, 3, 3);
                for (LivingEntity e : c.enemies(q, radius)) { c.hit(e, dmg); if (fire) e.setSecondsOnFire(3); Abilities.push(e, p.position(), 0.5, 0.2); }
            });
        }
    }

    private static void rain(Abilities.Ctx c, Vec3 v, int waves, float dmg, boolean fire) {
        Fx.runeFor(c.level, c.race, v, 4, 4 + waves * 4 + 10);
        for (int i = 0; i < waves; i++) ServerEvents.later(4 + i * 4, () -> {
            Vec3 s = v.add(c.level.random.nextGaussian() * 1.6, 0, c.level.random.nextGaussian() * 1.6);
            Fx.streak(c.level, c.race, s.add(2, 10, 1), s);
            Fx.burst(c.level, c.race, s, 8, 0.3);
            for (LivingEntity e : c.enemies(s, 2)) { c.hit(e, dmg); if (fire) e.setSecondsOnFire(2); }
        });
    }

    static void pull(Abilities.Ctx c, Vec3 center, double radius, double strength) {
        for (LivingEntity e : c.enemies(center, radius)) {
            Vec3 d = center.subtract(e.position());
            if (d.lengthSqr() < 0.25) continue;
            Vec3 v = d.normalize().scale(Math.min(strength, d.length() * 0.4));
            e.setDeltaMovement(v.x, Math.max(0.05, v.y * 0.5), v.z);
            e.hurtMarked = true;
        }
    }

    /** Теневая копия: силуэт из частиц, мобы идут к нему и теряют цель. */
    static void decoy(Abilities.Ctx c, Vec3 pos, int ticks) {
        for (int i = 0; i < ticks; i += 8) ServerEvents.later(i, () -> {
            Fx.dot(c.level, c.race, pos.add(0, 0.9, 0), 3, 0.18);
            Fx.dot(c.level, c.race, pos.add(0, 1.6, 0), 2, 0.1);
            Fx.flash(c.level, c.race, pos.add(0, 1.0, 0), 1);
            for (LivingEntity e : c.enemies(pos, 18)) if (e instanceof Mob m) { m.setTarget(null); m.getNavigation().moveTo(pos.x, pos.y, pos.z, 1.0); }
        });
    }

    // ---------- Кровавый поток ----------
    private static boolean canBreak(ServerPlayer p, ServerLevel l, BlockPos pos, BlockState st) {
        if (!ServerConfig.BLOOD_BREAK.get() || st.isAir() || !st.getFluidState().isEmpty()) return false;
        float h = st.getDestroySpeed(l, pos);
        if (h < 0 || h > ServerConfig.BLOOD_MAX_HARDNESS.get()) return false;
        if (l.getBlockEntity(pos) != null || st.is(BlockTags.WITHER_IMMUNE) || st.is(BlockTags.DRAGON_IMMUNE)) return false;
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(st.getBlock());
        if (id == null || ServerConfig.BLOOD_FORBIDDEN.get().contains(id.toString())) return false;
        if (!l.mayInteract(p, pos) || !p.mayBuild()) return false;
        return !MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(l, pos, st, p));
    }

    /** Ровно 2 секунды плотной струи: урон существам с лимитом и постепенное разрушение блоков. */
    private static void bloodStream(Abilities.Ctx c) {
        ServerPlayer p = c.p;
        ServerLevel l = c.level;
        int r = c.race;
        Map<BlockPos, Float> progress = new HashMap<>();
        Map<LivingEntity, Float> dealt = new HashMap<>();
        int[] broken = {0};
        Fx.flash(l, r, p.getEyePosition().add(p.getLookAngle()), 2);
        for (int i = 0; i < 40; i += 2) {
            int k = i;
            ServerEvents.later(k, () -> {
                if (!p.isAlive() || p.serverLevel() != l) return;
                Vec3 from = p.getEyePosition().add(0, -0.25, 0), look = p.getLookAngle();
                double range = 10 * c.reach;
                BlockHitResult hit = l.clip(new ClipContext(from, from.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
                Vec3 end = hit.getLocation();
                if (k % 4 == 0) Fx.beam(l, r, from.add(look.scale(0.4)), end, 0.7, 2);
                for (int j = 0; j < 4; j++) Fx.vel(l, r, from.add(look.scale(1 + j * 2)), look.scale(0.6).add(0, -0.05 - l.random.nextDouble() * 0.1, 0));
                Fx.dot(l, r, from.add(look.scale(0.5)), 2, 0.12);
                // урон существам вдоль струи (до 8 на цель)
                Set<LivingEntity> in = new HashSet<>();
                int n = (int) from.distanceTo(end) + 1;
                for (int j = 1; j <= n; j++) in.addAll(c.enemies(from.lerp(end, j / (double) n), 1.0));
                for (LivingEntity e : in) {
                    float done = dealt.getOrDefault(e, 0f);
                    if (done >= 8f) continue;
                    float amt = Math.min(0.8f, 8f - done);
                    e.invulnerableTime = 0;
                    e.hurt(l.damageSources().indirectMagic(p, p), amt * c.power * c.boost);
                    dealt.put(e, done + amt);
                    Abilities.push(e, p.position(), 0.25, 0.05);
                    Fx.burst(l, r, e.position().add(0, 1, 0), 3, 0.25);
                }
                // давление отбрасывает самого демона
                p.setDeltaMovement(p.getDeltaMovement().add(look.scale(-0.03).multiply(1, 0.2, 1)));
                p.hurtMarked = true;
                // брызги и разрушение блока
                if (hit.getType() == HitResult.Type.BLOCK) {
                    Fx.burst(l, r, end, 5, 0.35);
                    Fx.dot(l, r, end.add(0, 0.1, 0), 2, 0.25);
                    BlockPos bp = hit.getBlockPos();
                    BlockState st = l.getBlockState(bp);
                    if (broken[0] < ServerConfig.BLOOD_MAX_BLOCKS.get() && canBreak(p, l, bp, st)) {
                        float need = 4f; // в 3 раза быстрее прежних 12 тиков и не зависит от прочности
                        float prog = progress.getOrDefault(bp, 0f) + 2f;
                        if (prog >= need) {
                            l.destroyBlockProgress(p.getId(), bp, -1);
                            l.destroyBlock(bp, false, p);
                            progress.remove(bp);
                            broken[0]++;
                            Fx.burst(l, r, Vec3.atCenterOf(bp), 14, 0.5);
                        } else {
                            progress.put(bp, prog);
                            l.destroyBlockProgress(p.getId(), bp, Math.min(9, (int) (prog / need * 10)));
                        }
                    }
                }
            });
        }
        ServerEvents.later(44, () -> { for (BlockPos bp : progress.keySet()) l.destroyBlockProgress(p.getId(), bp, -1); });
    }
}
