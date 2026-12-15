package com.angelic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;

public final class ServerEvents {
    private record Task(int at, Runnable run) {}
    private record Link(UUID guard, int until) {}

    private static int tick;
    private static final List<Task> TASKS = new ArrayList<>();
    private static final Map<UUID, Integer> LOCK = new HashMap<>(), MARK = new HashMap<>(), SILENCE = new HashMap<>(),
            ERASED = new HashMap<>(), WARD = new HashMap<>(), NOFALL = new HashMap<>(), WRATH = new HashMap<>(),
            CHARGE = new HashMap<>(), COMBAT = new HashMap<>(), STACKS = new HashMap<>(), SHIELD = new HashMap<>(), BOOST = new HashMap<>();
    private static final Map<UUID, Float> SHIELD_F = new HashMap<>(), BOOST_F = new HashMap<>();
    private static final Map<UUID, Link> LINKS = new HashMap<>();
    private static final Map<String, Integer> PVP_REWARD = new HashMap<>();

    private static boolean active(Map<UUID, Integer> map, UUID id) { return map.getOrDefault(id, 0) > tick; }

    public static void later(int delay, Runnable r) { TASKS.add(new Task(tick + delay, r)); }
    public static boolean isLocked(ServerPlayer p) { return active(LOCK, p.getUUID()) || active(SILENCE, p.getUUID()); }
    public static boolean isMarked(LivingEntity e) { return active(MARK, e.getUUID()); }
    public static void mark(LivingEntity e, int t) { MARK.put(e.getUUID(), tick + t); }
    public static void silence(LivingEntity e, int t) { SILENCE.put(e.getUUID(), tick + t); CHARGE.remove(e.getUUID()); }
    /** Защитный барьер: входящий урон уменьшается на factor. */
    public static void shield(LivingEntity e, int t, float factor) { SHIELD.put(e.getUUID(), tick + t); SHIELD_F.put(e.getUUID(), factor); }
    /** Усиление способностей на время. */
    public static void boost(LivingEntity e, int t, float mult) { BOOST.put(e.getUUID(), tick + t); BOOST_F.put(e.getUUID(), mult); }
    public static float boostMult(LivingEntity e) { return active(BOOST, e.getUUID()) ? BOOST_F.getOrDefault(e.getUUID(), 1f) : 1f; }
    public static void ward(LivingEntity e, int t) { WARD.put(e.getUUID(), tick + t); }
    public static void noFall(LivingEntity e, int t) { NOFALL.put(e.getUUID(), tick + t); }
    public static void wrath(LivingEntity e, int t) { WRATH.put(e.getUUID(), tick + t); }
    public static void link(ServerPlayer ally, ServerPlayer guard, int t) { LINKS.put(ally.getUUID(), new Link(guard.getUUID(), tick + t)); }

    public static void erase(LivingEntity e, int t) {
        ERASED.put(e.getUUID(), tick + t);
        e.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, t, 0));
        hold(e, t);
    }

    /** Удержание на месте. Повторно не накладывается сразу, чтобы не было бесконечного контроля. */
    public static void hold(LivingEntity e, int t) {
        Vec3 at = e.position();
        CompoundTag d = e.getPersistentData();
        long now = e.level().getGameTime();
        if (d.getLong("angelicImmune") > now) return;
        d.putLong("angelicImmune", now + t + 60);
        CHARGE.remove(e.getUUID());
        for (int i = 0; i < t; i++) later(i, () -> {
            if (!e.isAlive()) return;
            Abilities.tp(e, at.x, at.y, at.z);
            e.setDeltaMovement(Vec3.ZERO);
            e.hurtMarked = true;
        });
    }

    public static void startCharge(ServerPlayer p) {
        CompoundTag root = PlayerData.root(p);
        int race = root.getInt("race");
        if (race < 0 || isLocked(p)) return;
        CompoundTag g = PlayerData.progress(root, race);
        if (!g.getBoolean("ult") || g.getLong("cd6") > p.level().getGameTime()) return;
        CHARGE.put(p.getUUID(), tick + 60);
    }

    public static void stopCharge(ServerPlayer p) { CHARGE.remove(p.getUUID()); }

    public static void roll(ServerPlayer p, int group) {
        boolean lucky = PlayerData.root(p).getLong("luck") > p.level().getGameTime();
        int race = Race.roll(group, p.getRandom().nextDouble(), lucky);
        setRace(p, race, false);
        LOCK.put(p.getUUID(), tick + 150);
        Net.announce(p, race);
        ServerLevel l = p.serverLevel();
        int pre = new int[]{6, 13, 16, 31}[group];
        Fx.runeFor(l, pre, p.position(), 3, 100);
        Fx.sound(l, pre, Fx.CHARGE, p.position(), 1.2f, 0.8f);
        // результат показывается после рулетки на клиенте (около 5 секунд)
        later(95, () -> {
            if (!p.isAlive() || p.hasDisconnected()) return;
            Net.visual(p);
            Net.sync(p);
            Vec3 at = p.position();
            Fx.sound(l, race, Fx.ULT, at, 1.6f, 1f);
            int k = race % 8;
            Fx.rune(l, race, at, 3 + k * 0.4, 0);
            Fx.column(l, race, at, 4 + k, 14);
            Fx.flash(l, race, at.add(0, 1, 0), 2 + k);
            Fx.shock(l, race, at, 4 + k, 10);
            Fx.burst(l, race, at.add(0, 1, 0), 20 + k * 12, 0.3 + k * 0.08);
            if (race % 8 >= 5) Fx.dome(l, race, at.add(0, 1, 0), 3 + (race % 8) * 0.5, 40);
        });
    }

    private static final Map<UUID, Integer> DASH_CD = new HashMap<>();

    /** Рывок на левый Alt. keys: 1 вперёд, 2 назад, 4 влево, 8 вправо. */
    public static void dash(ServerPlayer p, int keys) {
        int race = PlayerData.race(p);
        if (race < 0 || !p.isAlive() || p.isSpectator() || isLocked(p)) return;
        if (DASH_CD.getOrDefault(p.getUUID(), 0) > tick) return;
        DASH_CD.put(p.getUUID(), tick + 40);
        double yaw = Math.toRadians(p.getYRot());
        Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)), right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 dir = fwd.scale(((keys & 1) != 0 ? 1 : 0) - ((keys & 2) != 0 ? 1 : 0)).add(right.scale(((keys & 8) != 0 ? 1 : 0) - ((keys & 4) != 0 ? 1 : 0)));
        if (dir.lengthSqr() < 1e-4) dir = fwd;
        dir = dir.normalize();
        double s = p.onGround() ? 1.5 : 1.15;
        p.setDeltaMovement(dir.x * s, p.onGround() ? 0.15 : 0.05, dir.z * s);
        p.hurtMarked = true;
        p.fallDistance = 0;
        noFall(p, 20);
        ServerLevel l = p.serverLevel();
        Fx.sound(l, race, Fx.CAST, p.position(), 0.5f, 1.7f);
        Net.castFx(p, race, 0);
        for (int i = 0; i < 6; i++) later(i, () -> { Fx.dot(l, race, p.position().add(0, 1, 0), 2, 0.3); Fx.burst(l, race, p.position().add(0, 1, 0), 2, 0.08); });
    }

    public static void setRace(ServerPlayer p, int race) { setRace(p, race, true); }

    public static void setRace(ServerPlayer p, int race, boolean show) {
        PlayerData.root(p).putInt("race", race);
        PlayerData.root(p).putBoolean("charged", false);
        CHARGE.remove(p.getUUID());
        PlayerData.applyStats(p);
        if (show) {
            Net.sync(p);
            Net.visual(p);
        }
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        tick++;
        HornPassives.tick(e.getServer(), tick);
        Extra.tick(e.getServer(), tick);
        List<Task> due = new ArrayList<>();
        TASKS.removeIf(t -> { if (t.at <= tick) { due.add(t); return true; } return false; });
        due.forEach(t -> t.run.run());
        for (UUID id : new ArrayList<>(CHARGE.keySet())) {
            ServerPlayer p = e.getServer().getPlayerList().getPlayer(id);
            if (p == null || !p.isAlive() || isLocked(p)) { CHARGE.remove(id); continue; }
            int race = PlayerData.race(p);
            if (race < 0) { CHARGE.remove(id); continue; }
            int left = CHARGE.get(id) - tick;
            int done = 60 - left;
            ServerLevel l = p.serverLevel();
            if (done % 2 == 0) {
                double a = done * 0.5, rad = 1.8 - done / 60.0;
                Vec3 pos = p.position().add(Math.cos(a) * rad, done / 30.0, Math.sin(a) * rad);
                Fx.dot(l, race, pos, 2, 0.03);
                Fx.vel(l, race, pos, p.position().add(0, done / 30.0, 0).subtract(pos).scale(0.15));
            }
            if (done % 20 == 0) {
                Fx.sound(l, race, Fx.CHARGE, p.position(), 1.2f, 0.9f + done / 60f * 0.3f);
                Fx.rune(l, race, p.position(), 2.6 - done / 40.0, done * 0.05);
                Fx.flash(l, race, p.position().add(0, 1, 0), 2);
            }
            if (left <= 0) { CHARGE.remove(id); Abilities.cast(p, 6); }
        }
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 20 != 0 || !p.isAlive()) return;
        CompoundTag root = PlayerData.root(p);

        // 1 очко за каждые 5 уровней; повторный набор тех же уровней не считается
        int step = p.experienceLevel / 5;
        if (step > root.getInt("levelStep")) {
            root.putInt("points", root.getInt("points") + step - root.getInt("levelStep"));
            root.putInt("levelStep", step);
        }

        int race = root.getInt("race");
        if (race >= 0) passives(p, race, root);
        Net.sync(p);
    }

    private static void passives(ServerPlayer p, int race, CompoundTag root) {
        Abilities.Ctx c = new Abilities.Ctx(p, race, 0);
        boolean calm = !active(COMBAT, p.getUUID());
        boolean nimbus = PlayerData.progress(root, race).getBoolean("nimbus");
        long sec = p.tickCount / 20;
        switch (race) {
            case 0 -> {
                if (calm) p.heal(1);
                if (nimbus && p.getHealth() < p.getMaxHealth() * 0.3f) {
                    Abilities.effect(p, MobEffects.DAMAGE_RESISTANCE, 40, 0);
                    Abilities.effect(p, MobEffects.REGENERATION, 60, 1);
                }
            }
            case 1 -> {
                if (nimbus) {
                    List<LivingEntity> friends = c.friends(10);
                    for (LivingEntity a : friends) if (a != p) Abilities.effect(a, MobEffects.DAMAGE_RESISTANCE, 40, 0);
                    if (friends.size() > 1) Abilities.effect(p, MobEffects.DAMAGE_RESISTANCE, 40, 0);
                }
            }
            case 2 -> {
                if (sec % 6 == 0) for (LivingEntity x : c.enemies(p.position(), 16))
                    if (x instanceof net.minecraft.world.entity.monster.Enemy || x instanceof Player) Abilities.effect(x, MobEffects.GLOWING, 30, 0);
            }
            case 6 -> {
                Abilities.effect(p, MobEffects.DAMAGE_RESISTANCE, 40, 0);
                p.heal(0.5f);
                p.removeEffect(MobEffects.POISON);
                p.removeEffect(MobEffects.WITHER);
                p.removeEffect(MobEffects.WEAKNESS);
            }
            case 7 -> {
                for (LivingEntity x : c.enemies(p.position(), 8)) {
                    Abilities.effect(x, MobEffects.MOVEMENT_SLOWDOWN, 40, 0);
                    Abilities.effect(x, MobEffects.WEAKNESS, 40, 0);
                }
                p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                p.removeEffect(MobEffects.LEVITATION);
                if (nimbus) {
                    p.heal(0.5f);
                    p.removeEffect(MobEffects.POISON);
                    p.removeEffect(MobEffects.WITHER);
                    if (sec % 10 == 0) {
                        Fx.ring(p.serverLevel(), race, p.position(), 10);
                        for (LivingEntity x : c.enemies(p.position(), 10)) Abilities.effect(x, MobEffects.WEAKNESS, 100, 1);
                    }
                }
            }
            case 9 -> {
                if (p.level().getMaxLocalRawBrightness(p.blockPosition()) <= 7) Abilities.effect(p, MobEffects.MOVEMENT_SPEED, 40, 1);
            }
            case 10, 15 -> Abilities.effect(p, MobEffects.FIRE_RESISTANCE, 60, 0);
            default -> {}
        }
    }

    @SubscribeEvent
    public static void attack(LivingAttackEvent e) {
        if (active(ERASED, e.getEntity().getUUID())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent e) {
        if (active(NOFALL, e.getEntity().getUUID())) e.setCanceled(true);
    }

    private static boolean reacting;

    @SubscribeEvent
    public static void hurt(LivingHurtEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide) return;
        float amount = e.getAmount();
        if (isMarked(victim)) amount *= 1.25f;
        if (active(SHIELD, victim.getUUID())) amount *= 1f - SHIELD_F.getOrDefault(victim.getUUID(), 0.5f);
        if (victim instanceof ServerPlayer vp) {
            int vr = PlayerData.race(vp);
            if (vr == 8 && e.getSource().is(DamageTypeTags.IS_FIRE)) amount *= 0.4f;
            // прокачанная защита от способностей других игроков
            if (e.getSource().is(DamageTypes.INDIRECT_MAGIC) && e.getSource().getEntity() instanceof ServerPlayer) amount *= 1f - PlayerData.abilityReduction(vp);
            if (vr == 13) { CompoundTag vroot = PlayerData.root(vp); vroot.putFloat("blood", Math.min(60f, vroot.getFloat("blood") + amount)); }
        }
        if (victim instanceof ServerPlayer hv) {
            amount = HornPassives.defend(e, hv, amount);
            if (e.isCanceled()) return;
            amount = Extra.defend(e, hv, amount);
        }
        if (e.getSource().getEntity() instanceof ServerPlayer p && p != victim) {
            if (Extra.cantAttack(p)) { e.setCanceled(true); return; }
            amount = HornPassives.deal(p, victim, amount);
            amount = Extra.deal(p, victim, amount);
            if (PlayerData.isAlly(p, victim)) amount *= 0.5f;
            if (PlayerData.race(p) == 13) { CompoundTag proot = PlayerData.root(p); proot.putFloat("blood", Math.min(60f, proot.getFloat("blood") + amount)); }
            COMBAT.put(p.getUUID(), tick + 100);
            CompoundTag root = PlayerData.root(p);
            int race = root.getInt("race");
            if (race >= 0 && !reacting) {
                reacting = true;
                boolean nimbus = PlayerData.progress(root, race).getBoolean("nimbus");
                if (race == 3 && nimbus && victim.getHealth() < victim.getMaxHealth() * 0.35f) amount *= 1.25f;
                if (race == 4) amount *= 1 + Math.min(0.3f, STACKS.merge(p.getUUID(), 1, Integer::sum) * 0.02f);
                if (race == 5) {
                    int heat = STACKS.merge(p.getUUID(), 1, Integer::sum);
                    amount *= 1 + Math.min(0.3f, heat * 0.02f);
                    if (active(WRATH, p.getUUID())) victim.setSecondsOnFire(4);
                    if (nimbus && heat % 5 == 0) { amount += 6; Fx.sphere(p.serverLevel(), race, victim.position().add(0, 1, 0), 2); }
                }
                if (race == 6 && nimbus && STACKS.merge(p.getUUID(), 1, Integer::sum) % 4 == 0) {
                    amount += 10;
                    Abilities.effect(victim, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
                    Fx.sphere(p.serverLevel(), race, victim.position().add(0, 1, 0), 2);
                }
                reacting = false;
            }
        }
        if (victim instanceof ServerPlayer v) {
            COMBAT.put(v.getUUID(), tick + 100);
            Link link = LINKS.get(v.getUUID());
            if (link != null && link.until > tick) {
                ServerPlayer g = v.server.getPlayerList().getPlayer(link.guard);
                if (g != null && g != v && g.isAlive()) {
                    g.hurt(g.damageSources().magic(), amount * 0.4f);
                    amount *= 0.6f;
                }
            }
            CompoundTag root = PlayerData.root(v);
            int race = root.getInt("race");
            if (race >= 0) {
                CompoundTag g = PlayerData.progress(root, race);
                if (race == 1) for (LivingEntity a : new Abilities.Ctx(v, race, 0).friends(8)) if (a != v && v.getRandom().nextFloat() < 0.25f) Abilities.effect(a, MobEffects.ABSORPTION, 100, 0);
                if (race == 2 && g.getBoolean("nimbus")) {
                    Abilities.effect(v, MobEffects.MOVEMENT_SPEED, 40, 1);
                    Abilities.effect(v, MobEffects.DAMAGE_RESISTANCE, 40, 0);
                }
                if (race == 4 && g.getBoolean("nimbus")) {
                    float dark = root.getFloat("dark") + amount;
                    if (dark >= 20) { dark = 0; root.putBoolean("charged", true); }
                    root.putFloat("dark", dark);
                }
            }
        }
        e.setAmount(amount);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void death(LivingDeathEvent e) {
        LivingEntity dead = e.getEntity();
        if (dead.level().isClientSide) return;
        if (dead instanceof ServerPlayer v) {
            if (Extra.saveFromDeath(v)) { e.setCanceled(true); return; }
            CompoundTag root = PlayerData.root(v);
            boolean saved = active(WARD, v.getUUID());
            if (!saved && root.getInt("race") == 1) {
                CompoundTag g = PlayerData.progress(root, 1);
                long now = v.level().getGameTime();
                if (PlayerData.unlocked(g, 5) && g.getLong("cd5") <= now) {
                    g.putLong("cd5", now + Abilities.COOLDOWN[1][5] * 20L);
                    saved = true;
                }
            }
            if (saved) {
                e.setCanceled(true);
                WARD.remove(v.getUUID());
                v.setHealth(v.getMaxHealth() * 0.4f);
                Fx.pillar(v.serverLevel(), 1, v.position(), 5);
                return;
            }
            CHARGE.remove(v.getUUID());
            STACKS.remove(v.getUUID());
        }
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || p == dead || dead instanceof ArmorStand) return;
        CompoundTag root = PlayerData.root(p);
        if (dead instanceof Player) {
            String key = p.getUUID() + ":" + dead.getUUID();
            if (PVP_REWARD.getOrDefault(key, 0) <= tick) {
                root.putInt("points", root.getInt("points") + 1);
                PVP_REWARD.put(key, tick + 12000);
            }
        } else {
            int kills = root.getInt("mobKills") + 1;
            if (kills >= 10) { kills = 0; root.putInt("points", root.getInt("points") + 1); }
            root.putInt("mobKills", kills);
        }
        int race = root.getInt("race");
        HornPassives.onKill(p, dead);
        Extra.onKill(p, dead);
        if (race == 11 && dead instanceof Enemy) {
            p.heal(4);
            Fx.stream(p.serverLevel(), race, dead.position().add(0, 1, 0), p.position().add(0, 1.2, 0), 8, 0.8);
        }
        if (race == 3) {
            Abilities.effect(p, MobEffects.DAMAGE_BOOST, 120, 0);
            if (PlayerData.progress(root, race).getBoolean("nimbus")) {
                Abilities.effect(p, MobEffects.MOVEMENT_SPEED, 100, 1);
                p.heal(4);
            }
            Fx.line(p.serverLevel(), race, dead.position(), p.getEyePosition());
        }
    }

    private static void refresh(Player player) {
        if (player instanceof ServerPlayer p) {
            PlayerData.applyStats(p);
            Net.sync(p);
            Net.visual(p);
        }
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) { refresh(e.getEntity()); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e) { refresh(e.getEntity()); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) { refresh(e.getEntity()); }

    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer viewer && e.getTarget() instanceof ServerPlayer target) Net.visualTo(target, viewer);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent e) {
        TASKS.clear(); LOCK.clear(); CHARGE.clear(); LINKS.clear(); PVP_REWARD.clear();
        SHIELD.clear(); BOOST.clear(); MARK.clear(); SILENCE.clear(); ERASED.clear(); WARD.clear(); NOFALL.clear(); WRATH.clear(); COMBAT.clear(); STACKS.clear();
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) { Commands.register(e.getDispatcher()); }

    @SubscribeEvent
    public static void loot(LootTableLoadEvent e) {
        if (!e.getName().getPath().startsWith("chests/")) return;
        e.getTable().addPool(LootPool.lootPool().name("angelic_luck").setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(Angelic.LUCK.get()))
                .when(LootItemRandomChanceCondition.randomChance(0.01f)).build());
    }
}
