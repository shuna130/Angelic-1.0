package com.angelic;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;

/** Боевые состояния UNDEAD и SPIRITUAL: барьеры, призывы, стены, пассивки, полёт и духовная сила. */
public final class Extra {
    private static final Map<UUID, float[]> ABSORB = new HashMap<>(), FIRST = new HashMap<>(), REAP = new HashMap<>();
    private static final Map<UUID, Long> FRONT = new HashMap<>(), NOATK = new HashMap<>(), INVIS = new HashMap<>(), HOT = new HashMap<>(), PEND = new HashMap<>(), PUFF = new HashMap<>();
    private static final Map<UUID, Vec3> GLIDE = new HashMap<>();
    private static final Map<UUID, List<Mob>> SUMMONS = new HashMap<>();
    private static final Map<String, Long> CD = new HashMap<>();
    private static final Map<String, int[]> HITS = new HashMap<>();
    private static final Map<UUID, Integer> LAST_SLOW = new HashMap<>();

    private static boolean ready(ServerPlayer p, String key, int cd) {
        long now = p.level().getGameTime();
        String k = p.getUUID() + key;
        if (CD.getOrDefault(k, 0L) > now) return false;
        CD.put(k, now + cd);
        return true;
    }

    private static boolean live(Map<UUID, Long> m, ServerPlayer p) { return m.getOrDefault(p.getUUID(), 0L) > p.level().getGameTime(); }

    // ---------- состояния, которые включают способности ----------
    static void heal(ServerPlayer p, float amount) { p.heal(amount); }
    static void absorb(ServerPlayer p, float amount, int ticks) { ABSORB.put(p.getUUID(), new float[]{amount, p.level().getGameTime() + ticks}); }
    static void front(ServerPlayer p, int ticks) { FRONT.put(p.getUUID(), p.level().getGameTime() + ticks); }
    static void noAttack(ServerPlayer p, int ticks) { NOATK.put(p.getUUID(), p.level().getGameTime() + ticks); }
    static void invis(ServerPlayer p, int ticks) { INVIS.put(p.getUUID(), p.level().getGameTime() + ticks); }
    static void firstHit(ServerPlayer p, int ticks, float bonus) { FIRST.put(p.getUUID(), new float[]{p.level().getGameTime() + ticks, bonus}); }
    static void reap(ServerPlayer p, int ticks, float cap, float heal, float bonus) { REAP.put(p.getUUID(), new float[]{p.level().getGameTime() + ticks, cap, 0, heal, bonus}); }
    static boolean cantAttack(ServerPlayer p) { return live(NOATK, p); }

    /** Лечение по секундам; одновременно действует только один эффект, чтобы лечение не суммировалось. */
    static void hot(ServerPlayer p, float total, int ticks) {
        if (live(HOT, p)) return;
        HOT.put(p.getUUID(), p.level().getGameTime() + ticks);
        int n = Math.max(1, ticks / 20);
        for (int i = 1; i <= n; i++) ServerEvents.later(i * 20, () -> { if (p.isAlive()) { p.heal(total / n); Fx.dot(p.serverLevel(), PlayerData.race(p), p.position().add(0, 1.4, 0), 3, 0.3); } });
    }

    // ---------- временные стены ----------
    static void wall(Abilities.Ctx c, D d, Vec3 flat) {
        ServerPlayer p = c.p;
        ServerLevel l = c.level;
        Block block = d.wall == 1 ? Blocks.STONE : d.wall == 2 ? Blocks.PACKED_ICE : Blocks.AMETHYST_BLOCK;
        Vec3 right = new Vec3(-flat.z, 0, flat.x), base = p.position().add(flat.scale(3));
        List<BlockPos> placed = new ArrayList<>();
        for (int w = -2; w <= 2; w++)
            for (int h = 0; h < 3; h++) {
                BlockPos bp = BlockPos.containing(base.add(right.scale(w)).add(0, h, 0));
                if (!l.isLoaded(bp) || !l.getBlockState(bp).isAir() || !l.mayInteract(p, bp) || !p.mayBuild()) continue;
                l.setBlock(bp, block.defaultBlockState(), 3);
                placed.add(bp);
            }
        for (BlockPos bp : placed) Fx.dot(l, c.race, Vec3.atCenterOf(bp), 3, 0.3);
        Fx.runeFor(l, c.race, base, 3, 30);
        Fx.flash(l, c.race, base.add(0, 1.5, 0), 3);
        ServerEvents.later(d.ticks, () -> {
            for (BlockPos bp : placed) if (l.isLoaded(bp) && l.getBlockState(bp).is(block)) { l.setBlock(bp, Blocks.AIR.defaultBlockState(), 3); Fx.dot(l, c.race, Vec3.atCenterOf(bp), 2, 0.3); }
        });
    }

    // ---------- призывы ----------
    private static boolean isSummon(Entity e) { return e.getPersistentData().hasUUID("angelicOwner"); }

    static void summon(Abilities.Ctx c, int zombies, int skeletons, int ticks) {
        ServerPlayer p = c.p;
        ServerLevel l = c.level;
        boolean king = PlayerData.race(p) == 23;
        int dur = king ? (int) (ticks * 1.25) : ticks;
        List<Mob> list = SUMMONS.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
        list.removeIf(m -> !m.isAlive());
        while (!list.isEmpty() && list.size() + zombies + skeletons > 4) list.remove(0).discard();
        for (int i = 0; i < zombies + skeletons; i++) {
            Mob m = i < zombies ? EntityType.ZOMBIE.create(l) : EntityType.SKELETON.create(l);
            if (m == null) continue;
            double a = i * 2.1 + l.random.nextDouble();
            Vec3 pos = p.position().add(Math.cos(a) * 2, 0, Math.sin(a) * 2);
            if (!l.noCollision(m, m.getBoundingBox().move(pos.subtract(m.position())))) pos = p.position();
            m.moveTo(pos.x, pos.y, pos.z, p.getYRot(), 0);
            m.setPersistenceRequired();
            m.getPersistentData().putUUID("angelicOwner", p.getUUID());
            m.getPersistentData().putLong("angelicUntil", l.getGameTime() + dur);
            m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
            for (EquipmentSlot s : EquipmentSlot.values()) m.setDropChance(s, 0f);
            m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(12);
            m.setHealth(12);
            if (i < zombies) m.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(king ? 3.3 : 3);
            else { m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW)); if (m instanceof AbstractSkeleton sk) sk.reassessWeaponGoal(); }
            l.addFreshEntity(m);
            list.add(m);
            Fx.burst(l, c.race, pos.add(0, 1, 0), 16, 0.3);
            Fx.flash(l, c.race, pos.add(0, 1, 0), 2);
            Fx.runeFor(l, c.race, pos, 1.0, 24);
        }
    }

    private static void manageSummons(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, List<Mob>>> it = SUMMONS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, List<Mob>> en = it.next();
            ServerPlayer owner = server.getPlayerList().getPlayer(en.getKey());
            List<Mob> list = en.getValue();
            for (Iterator<Mob> mi = list.iterator(); mi.hasNext(); ) {
                Mob m = mi.next();
                if (!m.isAlive()) { mi.remove(); continue; }
                if (owner == null || m.level().getGameTime() >= m.getPersistentData().getLong("angelicUntil")) {
                    if (m.level() instanceof ServerLevel sl) Fx.burst(sl, owner == null ? 17 : Math.max(0, PlayerData.race(owner)), m.position().add(0, 1, 0), 12, 0.3);
                    m.discard();
                    mi.remove();
                    continue;
                }
                LivingEntity t = m.getTarget();
                if (t == null || !t.isAlive()) {
                    Abilities.Ctx c = new Abilities.Ctx(owner, Math.max(0, PlayerData.race(owner)), 0);
                    m.setTarget(c.enemies(m.position(), 16).stream().filter(x -> !isSummon(x) && (x instanceof Enemy || x instanceof Player))
                            .min(Comparator.comparingDouble(x -> x.distanceToSqr(m))).orElse(null));
                }
            }
            if (list.isEmpty()) it.remove();
        }
    }

    @SubscribeEvent
    public static void changeTarget(LivingChangeTargetEvent e) {
        if (!isSummon(e.getEntity()) || e.getNewTarget() == null) return;
        UUID owner = e.getEntity().getPersistentData().getUUID("angelicOwner");
        LivingEntity t = e.getNewTarget();
        if (t.getUUID().equals(owner) || isSummon(t)) { e.setCanceled(true); return; }
        if (t instanceof Player pl && e.getEntity().level() instanceof ServerLevel sl) {
            ServerPlayer o = sl.getServer().getPlayerList().getPlayer(owner);
            if (o != null && PlayerData.isAlly(o, pl)) e.setCanceled(true);
        }
    }

    @SubscribeEvent public static void drops(LivingDropsEvent e) { if (isSummon(e.getEntity())) e.setCanceled(true); }
    @SubscribeEvent public static void xp(LivingExperienceDropEvent e) { if (isSummon(e.getEntity())) e.setCanceled(true); }

    // ---------- получение урона ----------
    static float defend(LivingHurtEvent e, ServerPlayer v, float amount) {
        int race = PlayerData.race(v);
        if (race < 16) return amount;
        ServerLevel l = v.serverLevel();
        long now = l.getGameTime();
        Entity src = e.getSource().getEntity();
        float[] ab = ABSORB.get(v.getUUID());
        if (ab != null && ab[1] > now && ab[0] > 0) {
            float got = Math.min(ab[0], amount);
            ab[0] -= got;
            amount -= got;
            Fx.burst(l, race, v.position().add(0, 1, 0), 8, 0.3);
        }
        if (live(FRONT, v) && src != null) {
            Vec3 dir = src.position().subtract(v.position()).multiply(1, 0, 1);
            Vec3 lk = v.getLookAngle().multiply(1, 0, 1);
            if (dir.lengthSqr() > 1e-4 && lk.lengthSqr() > 1e-4 && dir.normalize().dot(lk.normalize()) > 0.2) amount *= 0.5f;
        }
        if ((race == 21 || race == 31) && e.getSource().getDirectEntity() instanceof LivingEntity) amount *= 0.9f;
        if (race == 28 && e.getSource().is(DamageTypeTags.IS_FIRE) && !e.getSource().is(DamageTypes.LAVA)) amount *= 0.5f;
        if (!HornPassives.has(v, race)) return amount;
        boolean strong = amount >= 5;
        Abilities.Ctx c = new Abilities.Ctx(v, race, 0);
        Vec3 at = v.position();
        LivingEntity atk = src instanceof LivingEntity a && a != v ? a : null;
        switch (race) {
            case 17 -> { if (atk != null && v.getRandom().nextFloat() < 0.15f && ready(v, "bone", 600)) { atk.hurt(l.damageSources().indirectMagic(v, v), 2); Fx.burst(l, race, atk.position().add(0, 1, 0), 12, 0.4); } }
            case 18, 24 -> {
                if (strong && v.getRandom().nextFloat() < 0.2f && ready(v, "shift", race == 24 ? 500 : 600)) {
                    Vec3 dir = (atk != null ? at.subtract(atk.position()) : v.getLookAngle()).multiply(1, 0, 1);
                    if (dir.lengthSqr() < 1e-4) dir = new Vec3(1, 0, 0);
                    Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize().scale(2);
                    for (int i = 0; i < 2; i++) {
                        Vec3 s2 = i == 0 ? side : side.scale(-1);
                        if (l.noCollision(v, v.getBoundingBox().move(s2))) { Fx.burst(l, race, at.add(0, 1, 0), 14, 0.3); Abilities.tp(v, at.x + s2.x, at.y, at.z + s2.z); break; }
                    }
                }
            }
            case 21, 31 -> {
                if (atk != null) {
                    int[] h = HITS.computeIfAbsent(v.getUUID() + ":" + atk.getUUID(), k -> new int[2]);
                    if (now - h[1] > 200) h[0] = 0;
                    h[1] = (int) now;
                    if (++h[0] >= 3) {
                        h[0] = 0;
                        if (race == 21) PEND.put(v.getUUID(), now + 200);
                        else if (ready(v, "crystal", 700)) { atk.hurt(l.damageSources().indirectMagic(v, v), 4); Fx.burst(l, race, atk.position().add(0, 1, 0), 20, 0.5); Fx.column(l, race, atk.position(), 3, 3); }
                    }
                }
            }
            case 22 -> {
                if (strong && atk != null && ready(v, "rune", 700)) {
                    Vec3 q = atk.position();
                    Fx.runeFor(l, race, q, 1.6, 24);
                    ServerEvents.later(20, () -> { for (LivingEntity x : c.enemies(q, 2.2)) c.hit(x, 4); Fx.shock(l, race, q, 3, 6); Fx.burst(l, race, q.add(0, 1, 0), 20, 0.5); });
                }
            }
            case 25 -> { if (strong && atk != null && ready(v, "roots", 600)) { Abilities.effect(atk, MobEffects.MOVEMENT_SLOWDOWN, 20, 3); Fx.runeFor(l, race, atk.position(), 1.4, 24); Fx.column(l, race, atk.position(), 2, 3); } }
            case 26, 27 -> { if (strong && atk != null && ready(v, "react", 600)) { atk.hurt(l.damageSources().indirectMagic(v, v), 2); Fx.burst(l, race, atk.position().add(0, 1, 0), 18, 0.5); Fx.shock(l, race, at, 3, 5); } }
            case 29 -> { if (strong && atk != null && v.getRandom().nextFloat() < 0.2f && ready(v, "spark", 600)) { atk.hurt(l.damageSources().indirectMagic(v, v), 2); Fx.line(l, race, at.add(0, 1, 0), atk.position().add(0, 1, 0)); Fx.flash(l, race, atk.position().add(0, 1, 0), 3); } }
            case 30 -> { if (strong && atk != null && ready(v, "icetrail", 600)) { Abilities.effect(atk, MobEffects.MOVEMENT_SLOWDOWN, 20, 2); Fx.runeFor(l, race, atk.position(), 1.4, 24); Fx.burst(l, race, atk.position().add(0, 0.5, 0), 14, 0.3); } }
            default -> {}
        }
        return amount;
    }

    // ---------- нанесение урона ----------
    static float deal(ServerPlayer p, LivingEntity victim, float amount) {
        long now = p.level().getGameTime();
        UUID id = p.getUUID();
        if (live(INVIS, p)) { INVIS.remove(id); p.removeEffect(MobEffects.INVISIBILITY); }
        float[] f = FIRST.get(id);
        if (f != null) { FIRST.remove(id); if (f[0] > now) amount += f[1]; }
        float[] r = REAP.get(id);
        if (r != null && r[0] > now) {
            amount += r[4];
            float give = Math.min(r[3], r[1] - r[2]);
            if (give > 0) { p.heal(give); r[2] += give; }
        }
        int race = PlayerData.race(p);
        if (race == 21 && PEND.getOrDefault(id, 0L) > now && HornPassives.has(p, race) && ready(p, "blast", 700)) {
            PEND.remove(id);
            ServerLevel l = p.serverLevel();
            Abilities.Ctx c = new Abilities.Ctx(p, race, 0);
            Vec3 at = victim.position();
            for (LivingEntity x : c.enemies(at, 2.2)) if (x != victim) c.hit(x, 4);
            amount += 4;
            Fx.shock(l, race, at, 3, 6);
            Fx.burst(l, race, at.add(0, 1, 0), 24, 0.5);
        }
        if (race == 23 && HornPassives.has(p, race)) {
            int[] h = HITS.computeIfAbsent("k" + id + ":" + victim.getUUID(), k -> new int[2]);
            if (now - h[1] > 200) h[0] = 0;
            h[1] = (int) now;
            if (++h[0] >= 5 && ready(p, "kingrune", 800)) {
                h[0] = 0;
                ServerLevel l = p.serverLevel();
                Abilities.Ctx c = new Abilities.Ctx(p, race, 0);
                Vec3 at = victim.position();
                Fx.runeFor(l, race, at, 2, 24);
                ServerEvents.later(20, () -> { for (LivingEntity x : c.enemies(at, 2.5)) c.hit(x, 6); Fx.column(l, race, at, 5, 3); Fx.shock(l, race, at, 3.5, 6); Fx.burst(l, race, at.add(0, 1, 0), 24, 0.5); });
            }
        }
        return amount;
    }

    static void onKill(ServerPlayer p, LivingEntity dead) {
        if (PlayerData.race(p) == 19 && dead instanceof Enemy && HornPassives.has(p, 19) && ready(p, "flesh", 500)) {
            p.heal(4);
            Fx.stream(p.serverLevel(), 19, dead.position().add(0, 1, 0), p.position().add(0, 1.2, 0), 8, 0.6);
        }
    }

    /** Смертельная защита покупаемых пассивок нежити: редкая, с длинной перезарядкой и заметной слабостью. */
    static boolean saveFromDeath(ServerPlayer v) {
        int race = PlayerData.race(v);
        if ((race != 16 && race != 20) || !HornPassives.has(v, race)) return false;
        if (v.getRandom().nextFloat() >= (race == 16 ? 0.3f : 0.15f) || !ready(v, "lastchance", 3000)) return false;
        v.setHealth(race == 16 ? 1f : 2f);
        if (race == 16) v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 4));
        v.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 3));
        Fx.pillar(v.serverLevel(), race, v.position(), 4);
        Fx.burst(v.serverLevel(), race, v.position().add(0, 1, 0), 30, 0.5);
        return true;
    }

    // ---------- падение ----------
    @SubscribeEvent
    public static void fall(LivingFallEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        int race = PlayerData.race(p);
        if (race < 0) return;
        CompoundTag root = PlayerData.root(p);
        if (race >= 24 && PlayerData.progress(root, race).getBoolean("flight") && root.getFloat("spirit") >= 99.5f && e.getDistance() > 3) {
            e.setDamageMultiplier(0);
            root.putFloat("spirit", 0f);
            Fx.burst(p.serverLevel(), race, p.position().add(0, 0.3, 0), 30, 0.5);
            Fx.shock(p.serverLevel(), race, p.position(), 4, 6);
            Net.sync(p);
            return;
        }
        float m = switch (race) { case 17 -> 0.2f; case 18 -> 0.5f; case 24 -> 0.4f; case 27 -> 0.85f; default -> 1f; };
        if (m != 1f) e.setDamageMultiplier(e.getDamageMultiplier() * m);
    }

    // ---------- полёт ----------
    private static boolean flightOk(ServerPlayer p) {
        int race = PlayerData.race(p);
        return race >= 0 && Race.canFly(race) && PlayerData.progress(PlayerData.root(p), race).getBoolean("flight");
    }

    private static void stopGlide(ServerPlayer p) {
        if (GLIDE.remove(p.getUUID()) != null) {
            p.getAbilities().mayfly = p.isCreative() || p.isSpectator();
            p.getAbilities().flying = p.getAbilities().flying && p.getAbilities().mayfly;
            p.onUpdateAbilities();
        }
    }

    /** Клавиша X: у ангелов и демонов — планирование как на элитрах, у духов — толчок воздуха за счёт духовной силы. */
    static void flightKey(ServerPlayer p) {
        if (!flightOk(p) || !p.isAlive()) return;
        int race = PlayerData.race(p);
        ServerLevel l = p.serverLevel();
        if (Race.group(race) == 3) {
            CompoundTag root = PlayerData.root(p);
            float en = root.getFloat("spirit");
            long now = l.getGameTime();
            if (en < 20f || PUFF.getOrDefault(p.getUUID(), 0L) > now) return;
            PUFF.put(p.getUUID(), now + 6);
            root.putFloat("spirit", en - 20f);
            Vec3 look = p.getLookAngle();
            p.setDeltaMovement(look.x * 0.5, 0.55, look.z * 0.5);
            p.hurtMarked = true;
            p.fallDistance = 0;
            ServerEvents.noFall(p, 60);
            Fx.burst(l, race, p.position().add(0, 0.2, 0), 14, 0.35);
            Fx.shock(l, race, p.position(), 2.5, 5);
            Fx.sound(l, race, Fx.CAST, p.position(), 0.5f, 1.5f);
            Net.castFx(p, race, 0);
            Net.sync(p);
            return;
        }
        if (GLIDE.containsKey(p.getUUID())) { stopGlide(p); return; }
        if (p.onGround() || p.isInWaterOrBubble() || p.isPassenger()) return;
        GLIDE.put(p.getUUID(), p.position());
        p.getAbilities().mayfly = true;
        p.onUpdateAbilities();
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.scale(0.7));
        p.hurtMarked = true;
        Net.castFx(p, race, 0);
        Fx.sound(l, race, Fx.CAST, p.position(), 0.6f, 1.2f);
    }

    private static void glideTick(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Vec3>> it = GLIDE.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Vec3> en = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p == null) { it.remove(); continue; }
            if (!p.isAlive() || p.onGround() || p.isInWaterOrBubble() || !flightOk(p)) { it.remove(); p.getAbilities().mayfly = p.isCreative() || p.isSpectator(); p.onUpdateAbilities(); continue; }
            Vec3 pos = p.position(), vel = pos.subtract(en.getValue());
            en.setValue(pos);
            Vec3 look = p.getLookAngle();
            double pitch = Math.toRadians(p.getXRot()), lookH = Math.sqrt(look.x * look.x + look.z * look.z), velH = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
            float f2 = (float) Math.cos(pitch);
            f2 = (float) (f2 * f2 * Math.min(1.0, look.length() / 0.4));
            Vec3 v = vel.add(0, 0.08 * (-1.0 + f2 * 0.75), 0);
            if (v.y < 0 && lookH > 0) { double d5 = v.y * -0.1 * f2; v = v.add(look.x * d5 / lookH, d5, look.z * d5 / lookH); }
            if (pitch < 0 && lookH > 0) { double d10 = velH * -Math.sin(pitch) * 0.04; v = v.add(-look.x * d10 / lookH, d10 * 3.2, -look.z * d10 / lookH); }
            if (lookH > 0) v = v.add((look.x / lookH * velH - v.x) * 0.1, 0, (look.z / lookH * velH - v.z) * 0.1);
            v = v.multiply(0.99, 0.98, 0.99);
            if (velH < 0.25 && lookH > 0) v = v.add(look.x / lookH * 0.04, 0, look.z / lookH * 0.04);
            p.setDeltaMovement(v);
            p.hurtMarked = true;
            p.fallDistance = 0;
            if (p.tickCount % 4 == 0) Fx.dot(p.serverLevel(), PlayerData.race(p), pos.add(0, 1, 0), 1, 0.3);
        }
    }

    private static void trimSlow(ServerPlayer p, float factor) {
        MobEffectInstance m = p.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (m == null) { LAST_SLOW.remove(p.getUUID()); return; }
        int d = m.getDuration();
        Integer last = LAST_SLOW.get(p.getUUID());
        if (last == null || d > last + 5) {
            int nd = Math.max(1, (int) (d * factor));
            p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, nd, m.getAmplifier()));
            LAST_SLOW.put(p.getUUID(), nd);
        } else LAST_SLOW.put(p.getUUID(), d);
    }

    static void tick(MinecraftServer server, long tick) {
        glideTick(server);
        if (tick % 10 == 0) manageSummons(server);
        if (tick % 20 != 0) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isAlive()) continue;
            int race = PlayerData.race(p);
            if (race < 16) continue;
            switch (race) {
                case 16, 25 -> p.removeEffect(MobEffects.POISON);
                case 20 -> { p.removeEffect(MobEffects.POISON); trimSlow(p, 0.5f); }
                case 18, 26 -> p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false));
                case 29 -> trimSlow(p, 0.7f);
                case 30 -> p.setTicksFrozen(0);
                case 19 -> {
                    Abilities.Ctx c = new Abilities.Ctx(p, race, 0);
                    for (LivingEntity x : c.enemies(p.position(), 6)) if (x instanceof Enemy) x.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0, true, false));
                }
                default -> {}
            }
            if (race >= 24 && PlayerData.progress(PlayerData.root(p), race).getBoolean("flight")) {
                CompoundTag root = PlayerData.root(p);
                root.putFloat("spirit", Math.min(100f, root.getFloat("spirit") + (p.onGround() ? 10f : 2f)));
            }
        }
    }
}
