package com.angelic;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.*;

/** Пассивки демонических рогов: работают только после покупки рогов соответствующей расой. */
final class HornPassives {
    private record Node(ServerLevel level, Vec3 pos, long until, UUID owner, int race) {}
    private record Mark(UUID owner, long until) {}
    private record Streak(UUID target, int n, long last) {}

    private static final List<Node> TRAIL = new ArrayList<>();
    private static final Map<UUID, Long> TRAIL_UNTIL = new HashMap<>(), SOUL_UNTIL = new HashMap<>();
    private static final Map<String, Long> CD = new HashMap<>();
    private static final Map<UUID, Mark> BLOOD = new HashMap<>();
    private static final Map<UUID, Streak> STREAK = new HashMap<>();

    static boolean has(ServerPlayer p, int race) {
        return PlayerData.race(p) == race && PlayerData.progress(PlayerData.root(p), race).getBoolean("nimbus");
    }

    private static boolean ready(ServerPlayer p, String key, int cd) {
        long now = p.level().getGameTime();
        String k = p.getUUID() + key;
        if (CD.getOrDefault(k, 0L) > now) return false;
        CD.put(k, now + cd);
        return true;
    }

    /** Защитные пассивки: вызывается, когда демон получает урон. Может отменить событие (уклонение). */
    static float defend(LivingHurtEvent e, ServerPlayer v, float amount) {
        int race = PlayerData.race(v);
        if (race < 8 || !has(v, race)) return amount;
        ServerLevel l = v.serverLevel();
        Vec3 at = v.position();
        Entity src = e.getSource().getEntity();
        long now = l.getGameTime();
        switch (race) {
            case 8 -> {
                if (amount >= 6 && ready(v, "retal", 160)) {
                    Abilities.Ctx c = new Abilities.Ctx(v, 8, 0);
                    for (LivingEntity x : c.enemies(at, 4)) { c.hit(x, 6); Abilities.push(x, at, 1.0, 0.4); x.setSecondsOnFire(2); }
                    Fx.shock(l, 8, at, 4, 6);
                    Fx.flash(l, 8, at.add(0, 1, 0), 4);
                    Fx.burst(l, 8, at.add(0, 1, 0), 30, 0.5);
                }
            }
            case 9 -> {
                if (amount >= 2 && ready(v, "swap", 240)) {
                    Abilities.Ctx c = new Abilities.Ctx(v, 9, 0);
                    DemonAbilities.decoy(c, at, 80);
                    Vec3 dir = (src != null ? at.subtract(src.position()) : v.getLookAngle()).multiply(1, 0, 1);
                    if (dir.lengthSqr() < 1e-4) dir = new Vec3(1, 0, 0);
                    Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize().scale(3);
                    if (v.getRandom().nextBoolean()) side = side.scale(-1);
                    for (int i = 0; i < 2; i++) {
                        Vec3 s2 = i == 0 ? side : side.scale(-1);
                        if (l.noCollision(v, v.getBoundingBox().move(s2))) {
                            Fx.burst(l, 9, at.add(0, 1, 0), 24, 0.4);
                            Fx.flash(l, 9, at.add(0, 1, 0), 3);
                            Abilities.tp(v, at.x + s2.x, at.y, at.z + s2.z);
                            Fx.burst(l, 9, v.position().add(0, 1, 0), 16, 0.3);
                            break;
                        }
                    }
                }
            }
            case 11 -> {
                if (SOUL_UNTIL.getOrDefault(v.getUUID(), 0L) > now) {
                    SOUL_UNTIL.remove(v.getUUID());
                    amount = Math.max(0, amount - 10);
                    Fx.burst(l, 11, at.add(0, 1.3, 0), 24, 0.4);
                    Fx.flash(l, 11, at.add(0, 1.3, 0), 3);
                    Fx.dome(l, 11, at.add(0, 1, 0), 1.6, 12);
                }
            }
            case 12 -> {
                if (v.getRandom().nextFloat() < 0.25f && ready(v, "dodge", 120)) {
                    e.setCanceled(true);
                    Abilities.Ctx c = new Abilities.Ctx(v, 12, 0);
                    Fx.ringN(l, 12, at.add(0, 1.2, 0), 2.2, new Vec3(0, 0, 1));
                    Fx.ringN(l, 12, at.add(0, 1.2, 0), 1.5, new Vec3(1, 0, 0));
                    Fx.flash(l, 12, at.add(0, 1.2, 0), 3);
                    for (int i = 0; i < 3; i++) ServerEvents.later(i * 6, () -> DemonAbilities.pull(c, at, 6, 0.6));
                    return 0;
                }
            }
            case 13 -> {
                if (src instanceof LivingEntity a && a != v) {
                    BLOOD.put(a.getUUID(), new Mark(v.getUUID(), now + 160));
                    Fx.ring(l, 13, a.position().add(0, a.getBbHeight() + 0.3, 0), 0.5);
                    Fx.flash(l, 13, a.position().add(0, a.getBbHeight() + 0.3, 0), 2);
                }
            }
            default -> {}
        }
        return amount;
    }

    /** Атакующие пассивки: вызывается, когда демон наносит удар. */
    static float deal(ServerPlayer p, LivingEntity victim, float amount) {
        int race = PlayerData.race(p);
        if ((race != 13 && race != 15) || !has(p, race)) return amount;
        ServerLevel l = p.serverLevel();
        long now = l.getGameTime();
        if (race == 13) {
            Mark m = BLOOD.get(victim.getUUID());
            if (m != null && m.owner.equals(p.getUUID()) && m.until > now) {
                BLOOD.remove(victim.getUUID());
                amount += 4;
                p.heal(2);
                Vec3 at = victim.position().add(0, 1, 0);
                Fx.burst(l, 13, at, 20, 0.5);
                Fx.flash(l, 13, at, 3);
                Fx.shock(l, 13, victim.position(), 3, 5);
            }
        } else {
            Streak s = STREAK.get(p.getUUID());
            int n = s != null && s.target.equals(victim.getUUID()) && now - s.last < 160 ? s.n + 1 : 1;
            if (n >= 4) {
                STREAK.remove(p.getUUID());
                seals(p, victim);
            } else STREAK.put(p.getUUID(), new Streak(victim.getUUID(), n, now));
        }
        return amount;
    }

    private static void seals(ServerPlayer p, LivingEntity victim) {
        ServerLevel l = p.serverLevel();
        Abilities.Ctx c = new Abilities.Ctx(p, 15, 0);
        Vec3 at = victim.position();
        Fx.runeFor(l, 15, at, 2.2, 30);
        for (int k = 0; k < 3; k++) Fx.runeFor(l, 15, at.add(Math.cos(k * 2.094) * 1.8, 0, Math.sin(k * 2.094) * 1.8), 0.9, 30);
        ServerEvents.later(25, () -> {
            for (LivingEntity x : c.enemies(at, 3.5)) { c.hit(x, 8); x.setSecondsOnFire(4); }
            Fx.column(l, 15, at, 6, 4);
            Fx.shock(l, 15, at, 4, 6);
            Fx.flash(l, 15, at.add(0, 1, 0), 5);
            Fx.burst(l, 15, at.add(0, 1, 0), 40, 0.6);
        });
    }

    static void onCast(ServerPlayer p, int race) {
        if ((race == 10 && has(p, 10)) || (race == 28 && has(p, 28) && ready(p, "trail", 500))) TRAIL_UNTIL.put(p.getUUID(), p.level().getGameTime() + 80);
    }

    static void onKill(ServerPlayer p, LivingEntity dead) {
        if (has(p, 11)) {
            SOUL_UNTIL.put(p.getUUID(), p.level().getGameTime() + 200);
            Fx.stream(p.serverLevel(), 11, dead.position().add(0, 1, 0), p.position().add(0, 1.3, 0), 8, 0.8);
        }
    }

    static void tick(MinecraftServer server, long tick) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isAlive()) continue;
            int race = PlayerData.race(p);
            if (race < 8 || !has(p, race)) continue;
            ServerLevel l = p.serverLevel();
            long now = l.getGameTime();
            if ((race == 10 || race == 28) && tick % 3 == 0 && TRAIL_UNTIL.getOrDefault(p.getUUID(), 0L) > now) TRAIL.add(new Node(l, p.position(), now + 100, p.getUUID(), race));
            if (race == 11 && tick % 5 == 0 && SOUL_UNTIL.getOrDefault(p.getUUID(), 0L) > now) {
                double a = now * 0.25;
                Vec3 pos = p.position().add(Math.cos(a), 1.3 + 0.2 * Math.sin(a * 2), Math.sin(a));
                Fx.dot(l, 11, pos, 1, 0.03);
                Fx.flash(l, 11, pos, 1);
            }
            if (race == 14 && tick % 160 == 0) {
                Abilities.Ctx c = new Abilities.Ctx(p, 14, 0);
                LivingEntity near = c.enemies(p.position(), 10).stream().min(Comparator.comparingDouble(x -> x.distanceToSqr(p))).orElse(null);
                if (near != null) {
                    Fx.runeFor(l, 14, near.position(), 1.6, 50);
                    Fx.flash(l, 14, near.position().add(0, 0.5, 0), 2);
                    Abilities.effect(near, MobEffects.MOVEMENT_SLOWDOWN, 40, 4);
                }
            }
        }
        if (tick % 4 != 0) return;
        Iterator<Node> it = TRAIL.iterator();
        while (it.hasNext()) {
            Node n = it.next();
            long now = n.level.getGameTime();
            ServerPlayer owner = server.getPlayerList().getPlayer(n.owner);
            if (n.until <= now || owner == null) { it.remove(); continue; }
            for (int i = 0; i < 2; i++) Fx.vel(n.level, n.race, n.pos.add(n.level.random.nextGaussian() * 0.25, 0.1, n.level.random.nextGaussian() * 0.25), new Vec3(0, 0.07, 0));
            Abilities.Ctx c = new Abilities.Ctx(owner, n.race, 0);
            for (LivingEntity x : c.enemies(n.pos, 1.2)) {
                if (now - x.getPersistentData().getLong("angelicTrail") < 10) continue;
                x.getPersistentData().putLong("angelicTrail", now);
                x.setSecondsOnFire(3);
                x.hurt(n.level.damageSources().indirectMagic(owner, owner), 1.0f);
            }
        }
    }
}
