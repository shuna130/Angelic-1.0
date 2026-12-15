package com.angelic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.UUID;

/** Всё хранится в PERSISTED_NBT_TAG: Forge сохраняет его после смерти и выхода. */
public final class PlayerData {
    public static final int[] COSTS = {3, 5, 7, 9, 12, 15};
    public static final int ULT_COST = 25, HALO_COST = 20, FLIGHT_COST = 50;

    public static CompoundTag root(Player p) {
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        CompoundTag t = persisted.getCompound("angelic");
        persisted.put("angelic", t);
        if (!t.contains("race")) {
            t.putInt("race", -1);
            t.putBoolean("wings", true);
            t.putBoolean("halo", true);
        }
        return t;
    }

    public static int race(Player p) { return root(p).getInt("race"); }

    /** Отдельный прогресс каждой расы. */
    public static CompoundTag progress(CompoundTag root, int race) {
        CompoundTag all = root.getCompound("races");
        root.put("races", all);
        CompoundTag t = all.getCompound("r" + race);
        all.put("r" + race, t);
        if (t.getIntArray("up").length != 7) t.putIntArray("up", new int[7]);
        int[] st = t.getIntArray("stats");
        if (st.length != 5) {
            int[] n = new int[5];
            System.arraycopy(st, 0, n, 0, Math.min(4, st.length));
            t.putIntArray("stats", n);
        }
        return t;
    }

    private static boolean pay(CompoundTag root, CompoundTag prog, int cost) {
        if (root.getInt("points") < cost) return false;
        root.putInt("points", root.getInt("points") - cost);
        prog.putInt("spent", prog.getInt("spent") + cost);
        return true;
    }

    /** slot 0..5 способности, 6 ультимейт, 7 нимб */
    public static void buy(ServerPlayer p, int slot) {
        CompoundTag root = root(p);
        int race = root.getInt("race");
        if (race < 0) return;
        CompoundTag g = progress(root, race);
        int open = g.getInt("open");
        if (slot >= 0 && slot < 6 && slot == open && pay(root, g, COSTS[slot])) g.putInt("open", open + 1);
        else if (slot == 6 && open == 6 && !g.getBoolean("ult") && pay(root, g, ULT_COST)) g.putBoolean("ult", true);
        else if (slot == 7 && !g.getBoolean("nimbus") && pay(root, g, HALO_COST)) g.putBoolean("nimbus", true);
        else if (slot == 8 && Race.canFly(race) && !g.getBoolean("flight") && pay(root, g, FLIGHT_COST)) g.putBoolean("flight", true);
    }

    public static boolean unlocked(CompoundTag g, int slot) {
        return slot == 6 ? g.getBoolean("ult") : slot >= 0 && slot < g.getInt("open");
    }

    public static void upgrade(ServerPlayer p, int slot) {
        CompoundTag root = root(p);
        int race = root.getInt("race");
        if (race < 0 || slot < 0 || slot > 6) return;
        CompoundTag g = progress(root, race);
        int[] up = g.getIntArray("up");
        if (unlocked(g, slot) && up[slot] < 3 && pay(root, g, 2 * (up[slot] + 1))) {
            up[slot]++;
            g.putIntArray("up", up);
        }
    }

    public static void stat(ServerPlayer p, int i) {
        CompoundTag root = root(p);
        int race = root.getInt("race");
        if (race < 0 || i < 0 || i > 4) return;
        CompoundTag g = progress(root, race);
        int[] s = g.getIntArray("stats");
        int max = i == 4 ? 13 : 5, cost = i == 4 ? 3 + 2 * s[i] : 2 * (s[i] + 1);
        if (s[i] < max && pay(root, g, cost)) {
            s[i]++;
            g.putIntArray("stats", s);
            applyStats(p);
        }
    }

    public static void reset(ServerPlayer p) {
        CompoundTag root = root(p);
        int race = root.getInt("race");
        if (race < 0) return;
        CompoundTag g = progress(root, race);
        root.putInt("points", root.getInt("points") + (int) Math.floor(g.getInt("spent") * 0.7));
        root.getCompound("races").remove("r" + race);
        applyStats(p);
    }

    public static void exchange(ServerPlayer p) {
        var inv = p.getInventory();
        if (inv.countItem(Items.EXPERIENCE_BOTTLE) < 64) return;
        int left = 64;
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(Items.EXPERIENCE_BOTTLE)) {
                int n = Math.min(left, s.getCount());
                s.shrink(n);
                left -= n;
            }
        }
        CompoundTag root = root(p);
        root.putInt("points", root.getInt("points") + 3);
    }

    /** Снижение урона от способностей: -5% за уровень, максимум 13 уровней (-65%). */
    public static float abilityReduction(Player p) {
        CompoundTag root = root(p);
        int race = root.getInt("race");
        return race < 0 ? 0f : Math.min(0.65f, progress(root, race).getIntArray("stats")[4] * 0.05f);
    }

    public static float statBonus(Player p, int i, float perLevel) {
        CompoundTag root = root(p);
        int race = root.getInt("race");
        return race < 0 ? 0 : progress(root, race).getIntArray("stats")[i] * perLevel;
    }

    private static final UUID HP = UUID.fromString("6f1b1c10-1111-4a5e-9c10-0a1b2c3d4e51");
    private static final UUID SPD = UUID.fromString("6f1b1c10-2222-4a5e-9c10-0a1b2c3d4e52");
    private static final UUID KB = UUID.fromString("6f1b1c10-4444-4a5e-9c10-0a1b2c3d4e54");
    private static final UUID DMG = UUID.fromString("6f1b1c10-3333-4a5e-9c10-0a1b2c3d4e53");

    public static void applyStats(ServerPlayer p) {
        int race = race(p);
        boolean arch = race == Race.ARCHANGEL.ordinal();
        boolean ancient = race == 14;
        modifier(p, Attributes.KNOCKBACK_RESISTANCE, KB, race == 12 ? 0.6 : race == 15 ? 0.8 : 0, AttributeModifier.Operation.ADDITION);
        modifier(p, Attributes.MAX_HEALTH, HP, statBonus(p, 0, 2f) + (arch ? 10 : 0) + (ancient ? 12 : 0) + (race == 22 ? 2 : 0), AttributeModifier.Operation.ADDITION);
        modifier(p, Attributes.MOVEMENT_SPEED, SPD, statBonus(p, 1, 0.03f) + (arch ? 0.1 : 0), AttributeModifier.Operation.MULTIPLY_TOTAL);
        modifier(p, Attributes.ATTACK_DAMAGE, DMG, statBonus(p, 2, 0.04f) + (arch ? 0.2 : 0), AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static void modifier(ServerPlayer p, Attribute attr, UUID id, double value, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (value != 0) inst.addTransientModifier(new AttributeModifier(id, "angelic", value, op));
    }

    public static boolean isAlly(Player a, net.minecraft.world.entity.Entity b) {
        return b instanceof Player && root(a).getCompound("allies").contains(b.getUUID().toString());
    }
}
