package com.angelic.client;

import com.angelic.Race;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/** Анимированный 2D-фон; у каждой расы своя тема. */
public final class Backdrop {
    private static final int[] TOP = {0xFF1B1D2E, 0xFF0A1A2C, 0xFF130E2A, 0xFF0A0510, 0xFF160506, 0xFF1A0A05, 0xFF1C180E, 0xFF04050E,
            0xFF0A0405, 0xFF08060F, 0xFF120503, 0xFF050B0A, 0xFF07040F, 0xFF0E0204, 0xFF110C05, 0xFF0C0204};
    private static final int[] BOT = {0xFF3A3556, 0xFF16405E, 0xFF2A1F5A, 0xFF22102E, 0xFF3A0A12, 0xFF4A1B06, 0xFF4A3D14, 0xFF1B1A33,
            0xFF3A0A0C, 0xFF241446, 0xFF5A1805, 0xFF0F3A34, 0xFF2A0F55, 0xFF4A0612, 0xFF4A3410, 0xFF5A0A0A};

    private static float rnd(int i, int salt) {
        float x = (float) Math.sin(i * 127.1 + salt * 311.7) * 43758.547f;
        return x - (float) Math.floor(x);
    }

    private static void motes(GuiGraphics g, int W, int H, float t, int color, int n, float speed, float size, float alpha) {
        for (int i = 0; i < n; i++) {
            float x = (rnd(i, 1) * W + (float) Math.sin(t * 0.6 + i) * 14 + W) % W;
            float y = H - ((rnd(i, 2) * H + t * speed * (0.5f + rnd(i, 3))) % H);
            float s = size * (0.5f + rnd(i, 4));
            Gfx.draw(g, Gfx.GLOW, x, y, s, s, 0, color, alpha * (0.5f + 0.5f * (float) Math.sin(t * 2 + i)));
        }
    }

    private static void demonDraw(GuiGraphics g, int W, int H, int race, float t) {
        int color = Race.values()[race].color;
        float cx = W / 2f, cy = H / 2f;
        g.fillGradient(0, 0, W, H, TOP[race], BOT[race]);
        Gfx.begin(g, true);
        Gfx.draw(g, Gfx.GLOW, cx, H, W * 1.3f, H * 0.9f, 0, color, 0.18f + 0.08f * (float) Math.sin(t * 1.6));
        Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.2f, H * 1.2f, -t * 5, color, 0.26f);
        switch (race) {
            case 8 -> {
                for (int i = 0; i < 7; i++) Gfx.drawFrom(g, Gfx.RAY, rnd(i, 30) * W, H, 18, H * 0.45f * (0.6f + rnd(i, 31)), 180 + (rnd(i, 32) - 0.5f) * 40, color, 0.3f * (0.6f + 0.4f * (float) Math.sin(t * 2 + i)));
                motes(g, W, H, t, 0xFF5A2A, 46, 42, 11, 0.6f);
            }
            case 9 -> {
                for (int i = 0; i < 6; i++) Gfx.draw(g, Gfx.GLOW, (rnd(i, 33) * W + t * (5 + i)) % W, H * (0.5f + 0.45f * rnd(i, 34)), H * 0.9f, H * 0.5f, 0, 0x4A2A8A, 0.18f);
                for (int i = 0; i < 10; i++) Gfx.draw(g, Gfx.GLOW, rnd(i, 35) * W, H - ((rnd(i, 36) * H + t * 22) % H), 16, 50, 0, color, 0.3f * (0.5f + 0.5f * (float) Math.sin(t + i)));
                Gfx.draw(g, Gfx.RING, cx, cy, H * 1.0f, H * 1.0f, t * 4, color, 0.22f);
            }
            case 10 -> {
                Gfx.draw(g, Gfx.GLOW, cx, H, W * 1.4f, H * 1.1f, 0, 0xFF6A1F, 0.3f + 0.1f * (float) Math.sin(t * 2));
                for (int i = 0; i < 6; i++) Gfx.drawFrom(g, Gfx.RAY, cx, H, 40, H * 0.9f, 180 + (i - 2.5f) * 14 + (float) Math.sin(t + i) * 4, 0xFF8A2A, 0.18f);
                motes(g, W, H, t, 0xFF8A2A, 70, 55, 12, 0.7f);
            }
            case 11 -> {
                for (int i = 0; i < 14; i++) Gfx.draw(g, Gfx.GLOW, rnd(i, 37) * W + (float) Math.sin(t + i) * 12, H - ((rnd(i, 38) * H + t * 28) % H), 22, 62, 0, color, 0.34f);
                Gfx.draw(g, Gfx.RING, cx, cy, H * 0.9f + 20 * (float) Math.sin(t), H * 0.9f + 20 * (float) Math.sin(t), t * 6, color, 0.3f);
                motes(g, W, H, t, color, 30, 20, 11, 0.5f);
            }
            case 12 -> {
                for (int i = 0; i < 3; i++) {
                    float ph = (t * 0.2f + i / 3f) % 1f;
                    Gfx.draw(g, Gfx.RING, cx, cy, H * (1.7f - 1.5f * ph), H * (1.7f - 1.5f * ph), t * 10, color, 0.4f * ph);
                }
                for (int i = 0; i < 50; i++) Gfx.draw(g, Gfx.GLOW, rnd(i, 39) * W, rnd(i, 40) * H, 5, 5, 0, 0xC9A0FF, 0.2f + 0.6f * Math.abs((float) Math.sin(t * 0.8 + i)));
                Gfx.draw(g, Gfx.GLOW, cx, cy, H * 0.5f, H * 0.5f, 0, 0x000000, 0.0f);
            }
            case 13 -> {
                float beat = (float) Math.pow(Math.max(0, Math.sin(t * 3)), 4);
                Gfx.draw(g, Gfx.GLOW, cx, cy, H * 1.3f, H * 1.3f, 0, color, 0.15f + 0.25f * beat);
                for (int i = 0; i < 16; i++) Gfx.draw(g, Gfx.GLOW, rnd(i, 41) * W, (rnd(i, 42) * H + t * (40 + 30 * rnd(i, 43))) % H, 7, 30, 0, 0xC4122E, 0.5f);
            }
            case 14 -> {
                Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.7f, H * 1.7f, t * 2, color, 0.22f);
                Gfx.draw(g, Gfx.RUNES, cx, cy, H * 0.8f, H * 0.8f, t * 7, 0xFFD27A, 0.3f);
                Gfx.draw(g, Gfx.RING, cx, cy, H * 1.1f, H * 1.1f, -t * 4, color, 0.3f);
                motes(g, W, H, t, 0xE0B060, 36, 14, 10, 0.5f);
            }
            default -> {
                Gfx.draw(g, Gfx.GLOW, cx, cy, H * 1.5f, H * 1.5f, 0, color, 0.2f + 0.1f * (float) Math.sin(t * 2));
                for (int i = 0; i < 10; i++) Gfx.drawFrom(g, Gfx.RAY, cx, -10, 40, H * 1.2f, -50 + i * 11 + (float) Math.sin(t * 0.6 + i) * 4, color, 0.14f);
                Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.9f, H * 1.9f, t * 3, color, 0.3f);
                Gfx.draw(g, Gfx.RUNES, cx, cy, H * 0.9f, H * 0.9f, -t * 8, 0xFFB0A0, 0.3f);
                motes(g, W, H, t, 0xFF5A3A, 80, 60, 13, 0.7f);
            }
        }
        Gfx.end(g);
        g.fillGradient(0, 0, W, H / 3, 0xC0000000, 0x00000000);
        g.fillGradient(0, H * 2 / 3, W, H, 0x00000000, 0xC0000000);
    }

    private static int shade(int color, float k) {
        return 0xFF000000 | (int) ((color >> 16 & 255) * k) << 16 | (int) ((color >> 8 & 255) * k) << 8 | (int) ((color & 255) * k);
    }

    /** Фоны UNDEAD (кладбищенский туман и руны) и SPIRITUAL (стихии). */
    private static void groupDraw(GuiGraphics g, int W, int H, int race, float t) {
        int color = Race.values()[race].color, grp = race / 8;
        float cx = W / 2f, cy = H / 2f;
        g.fillGradient(0, 0, W, H, shade(color, 0.07f), shade(color, grp == 2 ? 0.26f : 0.36f));
        Gfx.begin(g, true);
        if (grp == 2) {
            for (int i = 0; i < 6; i++) Gfx.draw(g, Gfx.GLOW, (rnd(i, 50) * W + t * (4 + i)) % W, H * (0.55f + 0.4f * rnd(i, 51)), H * 0.9f, H * 0.45f, 0, color, 0.15f);
            Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.3f, H * 1.3f, t * 3, color, 0.22f);
            if (race == 18 || race == 23) for (int i = 0; i < 10; i++) Gfx.draw(g, Gfx.GLOW, rnd(i, 52) * W, H - ((rnd(i, 53) * H + t * 20) % H), 20, 60, 0, color, 0.28f);
            if (race == 22 || race == 23) Gfx.draw(g, Gfx.RUNES, cx, cy, H * 0.8f, H * 0.8f, -t * 6, 0xFFE9A0, 0.25f);
            if (race == 20) Gfx.draw(g, Gfx.RING, cx, cy, H * 1.0f, H * 1.0f, t * 8, 0x80C0FF, 0.3f);
            for (int i = 0; i < 6; i++) Gfx.drawFrom(g, Gfx.RAY, rnd(i, 54) * W, H, 16, H * 0.35f, 180 + (rnd(i, 55) - 0.5f) * 30, color, 0.16f);
            motes(g, W, H, t, race == 17 ? 0xF0ECD8 : color, 34, 14, 10, 0.5f);
        } else {
            Gfx.draw(g, Gfx.GLOW, cx, cy, H * 1.4f, H * 1.4f, 0, color, 0.15f);
            switch (race) {
                case 24 -> { for (int i = 0; i < 4; i++) Gfx.draw(g, Gfx.RING, cx, cy, H * (0.5f + i * 0.4f), H * (0.5f + i * 0.4f), t * (14 - i * 5) * (i % 2 == 0 ? 1 : -1), color, 0.3f); motes(g, W, H, t, 0xFFFFFF, 40, 50, 9, 0.5f); }
                case 25 -> { motes(g, W, H, t, color, 50, 16, 13, 0.6f); Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.2f, H * 1.2f, t * 4, 0x9AFFB0, 0.22f); }
                case 26 -> { for (int i = 0; i < 3; i++) { float ph = (t * 0.25f + i / 3f) % 1f; Gfx.draw(g, Gfx.RING, cx, H, W * (0.2f + 1.2f * ph), W * (0.2f + 1.2f * ph) * 0.5f, 0, color, 0.4f * (1 - ph)); } motes(g, W, H, t, 0xBFE0FF, 40, 24, 10, 0.55f); }
                case 27 -> { Gfx.draw(g, Gfx.GLOW, cx, H, W * 1.3f, H * 0.8f, 0, 0x6A4A2A, 0.3f); motes(g, W, H, t, 0xC8A070, 36, 10, 12, 0.5f); Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.1f, H * 1.1f, -t * 3, color, 0.2f); }
                case 28 -> { Gfx.draw(g, Gfx.GLOW, cx, H, W * 1.4f, H * 1.0f, 0, 0xFF6A1F, 0.3f + 0.1f * (float) Math.sin(t * 2)); motes(g, W, H, t, 0xFF8A2A, 60, 50, 11, 0.65f); for (int i = 0; i < 5; i++) Gfx.drawFrom(g, Gfx.RAY, cx, H, 36, H * 0.8f, 180 + (i - 2) * 16, 0xFF8A2A, 0.16f); }
                case 29 -> { for (int i = 0; i < 6; i++) { float fl = Math.max(0f, (float) Math.sin(t * 5 + i * 2.3f)); Gfx.drawFrom(g, Gfx.RAY, rnd(i, 56) * W, -10, 20, H * 1.1f, (rnd(i, 57) - 0.5f) * 30, color, 0.45f * fl * fl); } Gfx.draw(g, Gfx.RING, cx, cy, H, H, t * 20, 0x8AD8FF, 0.25f); motes(g, W, H, t, color, 30, 40, 8, 0.6f); }
                case 30 -> { for (int i = 0; i < 70; i++) Gfx.draw(g, Gfx.GLOW, rnd(i, 58) * W, (rnd(i, 59) * H + t * 12) % H, 5, 5, 0, 0xFFFFFF, 0.3f + 0.5f * Math.abs((float) Math.sin(t + i))); Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.3f, H * 1.3f, t * 3, color, 0.25f); }
                default -> { Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.3f, H * 1.3f, t * 5, color, 0.3f); Gfx.draw(g, Gfx.RING, cx, cy, H * 0.8f, H * 0.8f, -t * 9, 0xE0C8FF, 0.35f); for (int i = 0; i < 24; i++) Gfx.draw(g, Gfx.GLOW, rnd(i, 60) * W, rnd(i, 61) * H, 12, 12, 45, 0xD0A0FF, 0.3f + 0.6f * Math.abs((float) Math.sin(t * 1.2 + i))); }
            }
        }
        Gfx.end(g);
        g.fillGradient(0, 0, W, H / 3, 0xB0000000, 0x00000000);
        g.fillGradient(0, H * 2 / 3, W, H, 0x00000000, 0xB0000000);
    }

    public static void draw(GuiGraphics g, int W, int H, int race) {
        float t = (Util.getMillis() % 1000000L) / 1000f;
        if (race >= 16) { groupDraw(g, W, H, race, t); return; }
        if (race >= 8) { demonDraw(g, W, H, race, t); return; }
        int color = Race.values()[race].color;
        g.fillGradient(0, 0, W, H, TOP[race], BOT[race]);
        Gfx.begin(g, true);
        float cx = W / 2f, cy = H / 2f;
        switch (race) {
            case 0 -> {
                for (int i = 0; i < 3; i++) Gfx.draw(g, Gfx.GLOW, W * (0.25f + 0.25f * i) + (float) Math.sin(t * 0.3 + i) * 30, H * 0.4f + (float) Math.cos(t * 0.25 + i) * 20, H * 1.1f, H * 1.1f, 0, i == 1 ? 0xFFE9A0 : 0xFFFFFF, 0.18f);
                for (int i = 0; i < 6; i++) Gfx.drawFrom(g, Gfx.RAY, cx, -10, 44, H * 1.3f, 20 * i - 50 + (float) Math.sin(t * 0.2 + i) * 6, 0xFFF1B0, 0.16f);
                for (int i = 0; i < 8; i++) {
                    float x = (rnd(i, 5) * W + (float) Math.sin(t * 0.5 + i) * 25 + W) % W, y = ((rnd(i, 6) * H + t * 14) % (H + 40)) - 20;
                    Gfx.draw(g, Gfx.FEATHER, x, y, 14, 28, t * 20 + i * 40, 0xFFFFFF, 0.3f);
                }
                motes(g, W, H, t, 0xFFE9A0, 30, 18, 14, 0.6f);
            }
            case 1 -> {
                Gfx.draw(g, Gfx.GLOW, cx, H * 0.9f, W * 1.1f, H * 0.9f, 0, color, 0.25f);
                Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.25f, H * 1.25f, t * 6, color, 0.35f);
                Gfx.draw(g, Gfx.RING, cx, cy, H * 0.95f, H * 0.95f, -t * 9, 0xBFE8FF, 0.3f);
                Gfx.draw(g, Gfx.RING, cx, cy, H * 1.5f, H * 1.5f, t * 4, color, 0.18f);
                motes(g, W, H, t, color, 34, 20, 14, 0.55f);
            }
            case 2 -> {
                Gfx.draw(g, Gfx.GLOW, cx, cy, H * 1.4f, H * 1.4f, 0, color, 0.18f);
                Gfx.draw(g, Gfx.EYES, cx, cy, H * 1.3f, H * 1.3f, t * 5, color, 0.38f);
                Gfx.draw(g, Gfx.EYES, cx, cy, H * 0.8f, H * 0.8f, -t * 8, 0xC9B8FF, 0.3f);
                Gfx.draw(g, Gfx.RING, cx, cy, H * 1.0f, H * 1.0f, t * 3, color, 0.25f);
                for (int i = 0; i < 6; i++) {
                    float blink = Math.max(0f, (float) Math.sin(t * 0.8 + i * 2.1));
                    Gfx.draw(g, Gfx.EYE, rnd(i, 7) * W, rnd(i, 8) * H, 34, 34, 0, 0xE0D4FF, 0.55f * blink);
                }
                motes(g, W, H, t, color, 28, 16, 12, 0.5f);
            }
            case 3 -> {
                for (int i = 0; i < 6; i++) Gfx.draw(g, Gfx.GLOW, (rnd(i, 9) * W + t * (6 + i)) % W, H * (0.55f + 0.4f * rnd(i, 10)), H * 0.9f, H * 0.5f, 0, 0x6A2DA8, 0.16f);
                for (int i = 0; i < 12; i++) {
                    float x = rnd(i, 11) * W + (float) Math.sin(t + i) * 10, y = H - ((rnd(i, 12) * H + t * 24 * (0.5f + rnd(i, 13))) % H);
                    Gfx.draw(g, Gfx.GLOW, x, y, 18, 54, 0, color, 0.35f * (0.5f + 0.5f * (float) Math.sin(t * 1.5 + i)));
                }
                Gfx.draw(g, Gfx.RING, cx, cy, H * 1.1f, H * 1.1f, t * 3, color, 0.2f);
                motes(g, W, H, t, 0xD9B8FF, 20, 12, 10, 0.4f);
            }
            case 4 -> {
                Gfx.draw(g, Gfx.GLOW, cx, H, W * 1.3f, H * 1.0f, 0, 0xE34B55, 0.25f + 0.1f * (float) Math.sin(t * 1.5));
                for (int i = 0; i < 9; i++) Gfx.drawFrom(g, Gfx.RAY, rnd(i, 14) * W, H, 20, H * 0.5f * (0.6f + rnd(i, 15)), 180 + (rnd(i, 16) - 0.5f) * 50, 0xFF3A4A, 0.28f * (0.6f + 0.4f * (float) Math.sin(t * 2 + i)));
                Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.15f, H * 1.15f, -t * 5, 0xA0203A, 0.3f);
                motes(g, W, H, t, 0xFF6B3A, 60, 50, 12, 0.7f);
            }
            case 5 -> {
                Gfx.draw(g, Gfx.GLOW, cx, H * 0.35f, H * 1.4f, H * 1.4f, 0, 0xFF8A2A, 0.35f);
                for (int i = 0; i < 6; i++) Gfx.drawFrom(g, Gfx.RAY, cx, H * 0.35f, 56, H, t * 8 + i * 60, 0xFFC27A, 0.22f);
                Gfx.draw(g, Gfx.RING, cx, H * 0.35f, H * 0.7f, H * 0.7f, -t * 12, 0xFFD27A, 0.4f);
                Gfx.draw(g, Gfx.RUNES, cx, H * 0.35f, H * 1.1f, H * 1.1f, t * 6, color, 0.3f);
                motes(g, W, H, t, 0xFF9D35, 70, 55, 13, 0.75f);
            }
            case 6 -> {
                Gfx.draw(g, Gfx.GLOW, cx, cy, H * 1.6f, H * 1.6f, 0, 0xFFF3C4, 0.3f);
                for (int i = 0; i < 12; i++) Gfx.drawFrom(g, Gfx.RAY, cx, cy, 36, H * 0.9f, t * 4 + i * 30, 0xFFE9A0, 0.14f);
                Gfx.draw(g, Gfx.RING, cx, cy, H * 0.8f, H * 0.8f, t * 6, 0xFFE27A, 0.45f);
                Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.1f, H * 1.1f, -t * 5, color, 0.4f);
                Gfx.draw(g, Gfx.RING, cx, cy, H * 1.4f, H * 1.4f, t * 3, 0xFFFFFF, 0.25f);
                Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.7f, H * 1.7f, t * 2, color, 0.2f);
                motes(g, W, H, t, 0xFFE27A, 50, 22, 15, 0.7f);
            }
            default -> {
                for (int i = 0; i < 80; i++) {
                    float s = 3 + rnd(i, 17) * 6;
                    Gfx.draw(g, Gfx.GLOW, rnd(i, 18) * W, rnd(i, 19) * H, s, s, 0, i % 3 == 0 ? 0xFFE6A0 : 0xCFE0FF, 0.2f + 0.7f * Math.abs((float) Math.sin(t * (0.5 + rnd(i, 20)) + i)));
                }
                Gfx.draw(g, Gfx.GLOW, cx, cy, H * 1.5f, H * 1.5f, 0, 0xFFE6A0, 0.18f);
                Gfx.draw(g, Gfx.EYES, cx, cy, H * 0.7f, H * 0.7f, t * 6, color, 0.4f);
                Gfx.draw(g, Gfx.RING, cx, cy, H * 1.0f, H * 1.0f, -t * 8, 0xFFE6A0, 0.4f);
                Gfx.draw(g, Gfx.EYES, cx, cy, H * 1.3f, H * 1.3f, -t * 4, color, 0.3f);
                Gfx.draw(g, Gfx.RUNES, cx, cy, H * 1.7f, H * 1.7f, t * 3, 0xFFE6A0, 0.25f);
                float p = (t * 0.25f) % 1f;
                Gfx.draw(g, Gfx.RING, cx, cy, H * (0.3f + 1.8f * p), H * (0.3f + 1.8f * p), 0, 0xFFFFFF, 0.35f * (1 - p));
            }
        }
        Gfx.end(g);
        g.fillGradient(0, 0, W, H / 3, 0xB0000000, 0x00000000);
        g.fillGradient(0, H * 2 / 3, W, H, 0x00000000, 0xB0000000);
    }

    /** Подложка колеса способностей. */
    public static void wheel(GuiGraphics g, float cx, float cy, float R, int race) {
        float t = (Util.getMillis() % 1000000L) / 1000f;
        int color = Race.values()[race].color;
        Gfx.begin(g, false);
        Gfx.draw(g, Gfx.GLOW, cx, cy, R * 3.0f, R * 3.0f, 0, 0x000000, 0.75f);
        Gfx.end(g);
        Gfx.begin(g, true);
        Gfx.draw(g, Gfx.GLOW, cx, cy, R * 2.4f, R * 2.4f, 0, color, 0.18f);
        switch (race) {
            case 16, 17, 18, 19, 20, 21, 22, 23 -> {
                Gfx.draw(g, Gfx.RUNES, cx, cy, R * 2.3f, R * 2.3f, t * 7, color, 0.5f);
                Gfx.draw(g, Gfx.RING, cx, cy, R * 1.7f, R * 1.7f, -t * 11, color, 0.35f);
            }
            case 24, 25, 26, 27, 28, 29, 30, 31 -> {
                for (int i = 0; i < 6; i++) Gfx.drawFrom(g, Gfx.RAY, cx, cy, 22, R * 1.2f, t * 14 + i * 60, color, 0.25f);
                Gfx.draw(g, Gfx.RING, cx, cy, R * 2.3f, R * 2.3f, t * 10, color, 0.5f);
                Gfx.draw(g, Gfx.RING, cx, cy, R * 1.8f, R * 1.8f, -t * 15, 0xFFFFFF, 0.3f);
            }
            case 8, 9, 10, 11, 12, 13, 14, 15 -> {
                for (int i = 0; i < 8; i++) Gfx.drawFrom(g, Gfx.RAY, cx, cy, 24, R * (1.2f + 0.2f * (float) Math.sin(t * 3 + i)), t * 12 + i * 45, color, 0.3f);
                Gfx.draw(g, Gfx.RUNES, cx, cy, R * 2.3f, R * 2.3f, t * 10, color, 0.55f);
                Gfx.draw(g, Gfx.RUNES, cx, cy, R * 1.7f, R * 1.7f, -t * 14, color, 0.4f);
            }
            case 1, 4 -> Gfx.draw(g, Gfx.RUNES, cx, cy, R * 2.3f, R * 2.3f, t * 8, color, 0.5f);
            case 2, 7 -> Gfx.draw(g, Gfx.EYES, cx, cy, R * 2.3f, R * 2.3f, t * 8, color, 0.5f);
            case 5, 6 -> {
                for (int i = 0; i < 8; i++) Gfx.drawFrom(g, Gfx.RAY, cx, cy, 30, R * 1.3f, t * 10 + i * 45, color, 0.25f);
                Gfx.draw(g, Gfx.RUNES, cx, cy, R * 2.3f, R * 2.3f, -t * 8, color, 0.45f);
            }
            default -> Gfx.draw(g, Gfx.RING, cx, cy, R * 2.3f, R * 2.3f, t * 8, color, 0.5f);
        }
        Gfx.draw(g, Gfx.RING, cx, cy, R * 1.5f, R * 1.5f, -t * 14, 0xFFFFFF, 0.25f);
        Gfx.end(g);
    }
}
