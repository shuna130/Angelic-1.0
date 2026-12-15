package com.angelic.client;

import com.angelic.Abilities;
import com.angelic.ClientConfig;
import com.angelic.Race;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

public final class Hud {
    public static long cooldownTicks(int slot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0;
        return Math.max(0, ClientState.progress().getLong("cd" + slot) - mc.level.getGameTime());
    }

    /** Секунды до готовности, округлённые вверх. */
    public static long cooldown(int slot) { return (cooldownTicks(slot) + 19) / 20; }

    public static boolean unlocked(int slot) {
        CompoundTag g = ClientState.progress();
        return slot == 6 ? g.getBoolean("ult") : slot < g.getInt("open");
    }

    public static int level(int slot) {
        int[] up = ClientState.progress().getIntArray("up");
        return up.length == 7 ? up[slot] : 0;
    }

    public static float damage(int race, int slot, int level) { return Abilities.DMG[race][slot] * Race.values()[race].power * (1 + 0.1f * level); }

    public static float baseCooldown(int race, int slot, int level) { return Abilities.COOLDOWN[race][slot] * (1 - 0.07f * level); }

    public static void small(GuiGraphics g, Component text, int x, int y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(Minecraft.getInstance().font, text, 0, 0, color);
        g.pose().popPose();
    }

    private static String secs(long ticks) {
        return ticks >= 200 ? Long.toString((ticks + 19) / 20) : String.format("%.1f", ticks / 20f);
    }

    public static void render(GuiGraphics g, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        float t = (Util.getMillis() % 100000L) / 1000f;
        Gfx.setTheme(ClientState.rouletteActive() ? ClientState.rouletteRace : ClientState.race());
        if (ClientState.flashTicks > 0) {
            if (ClientConfig.FLASH.get()) g.fill(0, 0, w, h, ((int) (ClientState.flashTicks / 24f * 90) << 24) | ClientState.flashColor);
            ClientState.flashTicks--;
        }
        if (ClientState.rouletteActive()) { roulette(g, w, h, t); return; }
        if (ClientState.announceTicks > 0) announce(g, w, h, t);
        int race = ClientState.race();
        if (!ClientConfig.HUD.get() || race < 0 || mc.options.hideGui) return;
        Race r = Race.values()[race];
        int ch = 46;
        if (ClientConfig.HUD_CARD.get()) {
            int x = 8, y = 8, cw = 176;
            Gfx.panel(g, x, y, cw, ch, r.color);
            Gfx.begin(g, true);
            Gfx.draw(g, Gfx.GLOW, x + 26, y + 23, 62, 62, 0, r.color, 0.25f + 0.1f * (float) Math.sin(t * 2));
            Gfx.end(g);
            Gfx.icon(g, race, 7, x + 9, y + 9, 34);
            g.drawString(mc.font, Component.translatable("race.angelic." + race), x + 50, y + 7, 0xFF000000 | r.color);
            small(g, Component.translatable("rarity.angelic." + race).append(" · " + r.chance + "%"), x + 50, y + 19, 0.75f, 0xFFBBBBBB);
            small(g, Component.translatable("passive.angelic." + race), x + 50, y + 31, 0.75f, 0xFF9AD8FF);
            g.drawString(mc.font, "✦ " + ClientState.data.getInt("points"), x + 4, y + ch + 5, 0xFFFFD75E);
            if (race >= 24 && ClientState.progress().getBoolean("flight")) {
                float b = Math.min(1f, ClientState.data.getFloat("spirit") / 100f);
                g.fill(x + 50, y + ch - 7, x + 170, y + ch - 3, 0xFF101828);
                g.fill(x + 50, y + ch - 7, x + 50 + (int) (120 * b), y + ch - 3, b >= 1f ? 0xFFFFFFFF : 0xFF000000 | r.color);
            }
            if (race == 13) {
                float b = Math.min(1f, ClientState.data.getFloat("blood") / 30f);
                g.fill(x + 50, y + ch - 7, x + 170, y + ch - 3, 0xFF200408);
                g.fill(x + 50, y + ch - 7, x + 50 + (int) (120 * b), y + ch - 3, b >= 1f ? 0xFFFF3040 : 0xFFC4122E);
            }
        }
        if (ClientConfig.HUD_ALLIES.get()) {
            int ay = 8 + ch + 18;
            CompoundTag allies = ClientState.data.getCompound("allies"), hp = ClientState.data.getCompound("allyHp");
            for (String id : allies.getAllKeys()) {
                int wn = Gfx.nick(g, mc.font, allies.getString(id), ClientState.raceOf(id), 12, ay, t);
                g.drawString(mc.font, hp.contains(id) ? "  ♥ " + hp.getInt(id) : "  —", 12 + wn, ay, 0xFF9AB4FF);
                ay += 10;
            }
        }

        int size = 30, gap = 4, total = 6 * (size + gap) + 10 + 36;
        int bx = w - total - 8, by = h - 50;
        int sel = Math.max(0, Math.min(5, ClientState.selected));
        if (ClientConfig.HUD_BAR.get()) {
            Component name = Component.translatable("ability.angelic." + race + "." + sel);
            g.drawString(mc.font, Component.literal("[" + ClientSetup.CAST.getTranslatedKeyMessage().getString() + "] ").append(name), bx, by - 14, 0xFF000000 | r.color);
            for (int slot = 0; slot < 7; slot++) {
                boolean ult = slot == 6;
                int sz = ult ? 36 : size;
                int sx = bx + (ult ? 6 * (size + gap) + 10 : slot * (size + gap)), sy = ult ? by - 6 : by;
                boolean open = unlocked(slot), picked = slot == sel;
                g.fill(sx - 2, sy - 2, sx + sz + 2, sy + sz + 2, picked || ult ? 0xFF000000 | r.color : 0x90000000 | r.color);
                g.fill(sx, sy, sx + sz, sy + sz, 0xFF0C0C16);
                Gfx.icon(g, race, slot, sx, sy, sz);
                if (!open) {
                    g.fill(sx, sy, sx + sz, sy + sz, 0xC0202028);
                    g.fill(sx + sz / 2 - 4, sy + sz / 2 - 1, sx + sz / 2 + 4, sy + sz / 2 + 6, 0xFF888888);
                    g.fill(sx + sz / 2 - 2, sy + sz / 2 - 5, sx + sz / 2 + 2, sy + sz / 2 - 1, 0xFF888888);
                }
                long rem = cooldownTicks(slot);
                if (open && rem > 0) {
                    long tot = Math.max(1, (long) (Abilities.COOLDOWN[race][slot] * 20 * (1 - 0.07 * level(slot))));
                    g.fill(sx, sy, sx + sz, sy + (int) (sz * Math.min(1f, rem / (float) tot)), 0xC0000000);
                    g.drawCenteredString(mc.font, secs(rem), sx + sz / 2, sy + sz / 2 - 4, 0xFFFFFFFF);
                } else if (open && (picked || ult)) {
                    Gfx.begin(g, true);
                    Gfx.draw(g, Gfx.GLOW, sx + sz / 2f, sy + sz / 2f, sz * 2f, sz * 2f, 0, r.color, 0.18f + 0.1f * (float) Math.sin(t * 3));
                    Gfx.end(g);
                }
                if (ult) small(g, Component.literal(ClientSetup.ULT.getTranslatedKeyMessage().getString()), sx + 2, sy + sz - 8, 0.7f, 0xFFFFFFFF);
            }
        }
        if (ClientConfig.HUD_DASH.get() && mc.level != null) {
            long rem = Math.max(0, ClientState.dashReady - mc.level.getGameTime());
            int dx = bx, dy = by + 36, dw = total;
            g.fill(dx, dy, dx + dw, dy + 5, 0x90000000);
            g.fill(dx, dy, dx + (int) (dw * (1f - rem / 40f)), dy + 5, rem > 0 ? 0xFF000000 | (r.color & 0x7F7F7F) : 0xFF000000 | r.color);
            small(g, Component.translatable("gui.angelic.dash").append(" [" + ClientSetup.DASH.getTranslatedKeyMessage().getString() + "]"), dx, dy - 8, 0.65f, 0xFFB0B0C0);
        }
        if (ClientConfig.HUD_CHARGE.get() && ClientState.chargeTicks > 0 && unlocked(6) && cooldownTicks(6) == 0) {
            int len = Math.min(120, ClientState.chargeTicks * 120 / 60);
            g.fill(w / 2 - 62, h / 2 + 24, w / 2 + 62, h / 2 + 32, 0xA0000000);
            g.fill(w / 2 - 60, h / 2 + 26, w / 2 - 60 + len, h / 2 + 30, 0xFF000000 | r.color);
            Gfx.begin(g, true);
            Gfx.draw(g, Gfx.GLOW, w / 2f - 60 + len, h / 2f + 28, 26, 26, 0, r.color, 0.6f);
            Gfx.end(g);
            g.drawCenteredString(mc.font, Component.translatable("ability.angelic." + race + ".6"), w / 2, h / 2 + 12, 0xFF000000 | r.color);
        }
    }

    /** Рулетка: карточки рас плавно прокручиваются и замедляются, пока не остановится выпавшая. */
    private static void roulette(GuiGraphics g, int w, int h, float t) {
        Minecraft mc = Minecraft.getInstance();
        float elapsed = ClientState.ROULETTE - ClientState.rouletteTicks + mc.getFrameTime();
        float p = Math.min(1f, elapsed / 90f);
        float ease = 1f - (float) Math.pow(1f - p, 4);
        g.fill(0, 0, w, h, (int) (Math.min(1f, elapsed / 10f) * 150) << 24);
        int cw = 76, gap = 8, step = cw + gap, ch = 104, cy = h / 2 - 10;
        float cx = w / 2f;
        int stripW = Math.min(w - 30, 560), res = ClientState.ROULETTE_RESULT;
        Race win = Race.values()[ClientState.rouletteRace];
        if (p >= 1f) {
            Gfx.begin(g, true);
            float k = Math.min(1f, (elapsed - 90f) / 12f);
            Gfx.draw(g, Gfx.GLOW, cx, cy, 120 + 260 * k, 120 + 260 * k, 0, win.color, 0.5f * (1f - 0.3f * k));
            for (int i = 0; i < 8; i++) Gfx.drawFrom(g, Gfx.RAY, cx, cy, 34, 160 * k, t * 25 + i * 45, win.color, 0.35f);
            Gfx.end(g);
        }
        g.enableScissor(w / 2 - stripW / 2, cy - ch / 2 - 24, w / 2 + stripW / 2, cy + ch / 2 + 24);
        for (int i = 0; i < ClientState.deck.length; i++) {
            float x = cx + (i - ease * res) * step;
            if (Math.abs(x - cx) > stripW / 2f + cw) continue;
            Race r = Race.values()[ClientState.deck[i]];
            boolean winner = i == res && p >= 1f;
            float scale = 1f + (winner ? 0.2f + 0.04f * (float) Math.sin(t * 6) : Math.max(0f, 0.15f * (1f - Math.abs(x - cx) / step)));
            g.pose().pushPose();
            g.pose().translate(x, cy, 0);
            g.pose().scale(scale, scale, 1);
            g.fill(-cw / 2 - 2, -ch / 2 - 2, cw / 2 + 2, ch / 2 + 2, winner ? 0xFFFFFFFF : 0xFF000000 | r.color);
            g.fill(-cw / 2, -ch / 2, cw / 2, ch / 2, 0xFF0C0C16);
            Gfx.icon(g, ClientState.deck[i], 7, -20, -ch / 2 + 8, 40);
            g.pose().scale(0.7f, 0.7f, 1);
            g.drawCenteredString(mc.font, Component.translatable("race.angelic." + ClientState.deck[i]), 0, 22, 0xFF000000 | r.color);
            g.drawCenteredString(mc.font, Component.translatable("rarity.angelic." + ClientState.deck[i]), 0, 36, 0xFFAAAAAA);
            g.pose().popPose();
        }
        g.disableScissor();
        g.fill((int) cx - 1, cy - ch / 2 - 18, (int) cx + 1, cy - ch / 2 - 4, 0xFFFFFFFF);
        g.fill((int) cx - 1, cy + ch / 2 + 4, (int) cx + 1, cy + ch / 2 + 18, 0xFFFFFFFF);
        int idx = (int) Math.floor(ease * res + 0.5f);
        if (p < 1f && idx != ClientState.lastTickIdx) {
            ClientState.lastTickIdx = idx;
            mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.1f + 0.9f * p, 0.6f));
        }
        g.drawCenteredString(mc.font, Gfx.title(), w / 2, cy - ch / 2 - 40, 0xFFFFD75E);
    }

    private static void announce(GuiGraphics g, int w, int h, float t) {
        Minecraft mc = Minecraft.getInstance();
        int race = ClientState.announceRace;
        Race r = Race.values()[race];
        int left = ClientState.announceTicks;
        float f = 1f - left / 100f;
        if (race == 7 || race == 15) g.fill(0, 0, w, h, Math.min(170, left * 4) << 24);
        float cx = w / 2f, cy = h / 3f;
        Gfx.begin(g, true);
        Gfx.draw(g, Gfx.GLOW, cx, cy, 260 + 200 * f, 260 + 200 * f, 0, r.color, Math.min(0.7f, left / 40f));
        for (int i = 0; i < 6 + race * 2; i++) Gfx.drawFrom(g, Gfx.RAY, cx, cy, 40, 180 + race * 20, t * 20 + i * (360f / (6 + race * 2)), r.color, Math.min(0.5f, left / 50f));
        Gfx.draw(g, Gfx.RUNES, cx, cy, 200 + 100 * f, 200 + 100 * f, t * 30, r.color, Math.min(0.6f, left / 40f));
        if (race == 6 || race == 7) Gfx.draw(g, Gfx.EYES, cx, cy, 300, 300, -t * 20, 0xFFE27A, Math.min(0.6f, left / 40f));
        Gfx.end(g);
        int alpha = Math.min(255, left * 8);
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.drawCenteredString(mc.font, Gfx.title(), 0, -34, (alpha << 24) | Gfx.accent());
        g.pose().scale(2f, 2f, 1);
        g.drawCenteredString(mc.font, Component.translatable("announce.angelic", Component.translatable("race.angelic." + race)), 0, -8, (alpha << 24) | r.color);
        g.pose().scale(0.5f, 0.5f, 1);
        g.drawCenteredString(mc.font, Component.translatable("rarity.angelic." + race).append(" — " + r.chance + "%"), 0, 28, (alpha << 24) | 0xDDDDDD);
        g.pose().popPose();
    }
}
