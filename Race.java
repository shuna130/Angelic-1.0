package com.angelic;

/** 0-7 ANGELIC, 8-15 DEMONIC, 16-23 UNDEAD, 24-31 SPIRITUAL. Прогресс каждой расы хранится отдельно. */
public enum Race {
    ANGEL(45.0, 0xF2F2F2, 1.00), GUARDIAN(22.0, 0x65CFFF, 1.10), CHERUB(13.0, 0xA78BFA, 1.20), DEATH(8.0, 0xB56BFF, 1.35),
    FALLEN(6.0, 0xE34B55, 1.45), SERAPH(4.0, 0xFF9D35, 1.60), ARCHANGEL(1.5, 0xFFD75E, 2.00), THRONE(0.5, 0xF5F0FF, 2.40),
    DEMON(45.0, 0xE0302A, 1.0), SHADOW(22.0, 0x8A6BE0, 1.0), FLAME(13.0, 0xFF6A1F, 1.0), SOUL(8.0, 0x3FE0B0, 1.0),
    ABYSS(6.0, 0xA24BFF, 1.0), BLOOD(4.0, 0xC4122E, 1.0), ANCIENT(1.5, 0xD9A441, 1.0), HELL(0.5, 0xFF3B3B, 1.0),
    ZOMBIE(45.0, 0x7BA05B, 1.0), SKELETON(22.0, 0xD8D4C0, 1.0), GHOST(13.0, 0x9ED8E8, 1.0), GHOUL(8.0, 0x8A9A3A, 1.0),
    LICH(6.0, 0x6A5ACD, 1.0), KNIGHT(4.0, 0x7080A0, 1.0), ANCIENT_UNDEAD(1.5, 0xB0A070, 1.0), KING(0.5, 0x66FFB0, 1.0),
    WIND(45.0, 0xBFE9FF, 1.0), PLANT(22.0, 0x3FD97A, 1.0), WATER(13.0, 0x3A8DFF, 1.0), EARTH(8.0, 0xA8814F, 1.0),
    FIRE(6.0, 0xFF7A2A, 1.0), LIGHTNING(4.0, 0xFFE04A, 1.0), ICE(1.5, 0xA8E6FF, 1.0), CRYSTAL(0.5, 0xB070FF, 1.0);

    public final double chance;
    public final int color;
    public final float power;

    Race(double chance, int color, double power) {
        this.chance = chance;
        this.color = color;
        this.power = (float) power;
    }

    public static boolean isDemon(int id) { return id >= 8 && id < 16; }
    public static int group(int id) { return id < 0 ? 0 : id / 8; }
    /** Полёт доступен ангелам, демонам и духам (у нежити крыльев нет). */
    public static boolean canFly(int id) { return id >= 0 && group(id) != 2; }

    /** group: 0 ангелы, 1 демоны, 2 нежить, 3 духи. С зельем удачи: +2 п.п. каждой расе от третьей, разница вычитается из первой. */
    public static int roll(int group, double random01, boolean lucky) {
        double r = random01 * 100.0, sum = 0;
        for (int i = 0; i < 8; i++) {
            double c = values()[group * 8 + i].chance;
            if (lucky) {
                if (i >= 2) c += 2;
                if (i == 0) c -= 12;
            }
            sum += c;
            if (r < sum) return group * 8 + i;
        }
        return group * 8;
    }
}
