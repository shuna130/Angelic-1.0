package com.angelic.client;

import com.angelic.Angelic;
import com.angelic.Net;
import com.angelic.PlayerData;
import com.angelic.Race;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** Меню развития: дерево сверху вниз, улучшения и прокачка игрока списками. */
public class AngelScreen extends ModScreen {
    private record Hit(int x, int y, int w, int h, Runnable act) {}

    private final List<Hit> hits = new ArrayList<>();
    private final long[] unlockTime = new long[9], upTime = new long[7];
    private final boolean[] prevUnlocked = new boolean[9];
    private final int[] prevUp = new int[7];
    private int tab, sel, scroll, px, py, pw, ph;
    private long tabTime = Util.getMillis(), waveStart = -99999;
    private boolean init, confirmReset;

    public AngelScreen() { super(Component.literal("ANGELIC")); }

    @Override public boolean isPauseScreen() { return false; }

    private static boolean has(int slot) {
        return slot == 8 ? ClientState.progress().getBoolean("flight") : slot == 7 ? ClientState.progress().getBoolean("nimbus") : Hud.unlocked(slot);
    }

    private void click() { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)); }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, int h, Component label, boolean enabled, int color, Runnable act) {
        boolean hover = enabled && Gfx.in(mx, my, x, y, w, h);
        g.fill(x, y, x + w, y + h, enabled ? (hover ? 0xB0000000 | color : 0x70000000 | color) : 0x80202028);
        g.fill(x, y, x + w, y + 1, enabled ? 0xFF000000 | color : 0xFF444455);
        g.fill(x, y + h - 1, x + w, y + h, enabled ? 0xFF000000 | color : 0xFF444455);
        g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, enabled ? 0xFFFFFFFF : 0xFF888899);
        if (enabled) hits.add(new Hit(x, y, w, h, () -> { click(); act.run(); }));
    }

    private void pips(GuiGraphics g, int x, int y, int count, int filled, int color) {
        for (int i = 0; i < count; i++) {
            g.fill(x + i * 11, y, x + i * 11 + 9, y + 9, 0xFF14141E);
            g.fill(x + i * 11 + 1, y + 1, x + i * 11 + 8, y + 8, i < filled ? 0xFF000000 | color : 0xFF30303C);
        }
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        long now = Util.getMillis();
        int race = ClientState.race();
        int theme = Math.max(0, race), color = Race.values()[theme].color;
        Backdrop.draw(g, width, height, theme);
        pw = Math.min(width - 16, 480);
        ph = Math.min(height - 16, 300);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        hits.clear();
        Gfx.panel(g, px, py, pw, ph, color);
        if (race < 0) {
            g.drawCenteredString(font, Component.translatable("gui.angelic.norace"), width / 2, height / 2, 0xFFFFFFFF);
            return;
        }

        // смена состояния: анимации покупки и улучшения
        for (int i = 0; i < 9; i++) {
            boolean u = has(i);
            if (init && u && !prevUnlocked[i]) {
                unlockTime[i] = now;
                waveStart = now;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Angelic.UI_BUY.get(), 1f));
            }
            prevUnlocked[i] = u;
        }
        int[] up = ClientState.progress().getIntArray("up");
        for (int i = 0; i < 7; i++) {
            int lv = up.length == 7 ? up[i] : 0;
            if (init && lv > prevUp[i]) {
                upTime[i] = now;
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Angelic.UI_UP.get(), 1f));
            }
            prevUp[i] = lv;
        }
        init = true;

        // шапка
        g.pose().pushPose();
        g.pose().translate(px + 14, py + 9, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.drawString(font, Component.translatable("race.angelic." + race), 0, 0, 0xFF000000 | color);
        g.pose().popPose();
        Hud.small(g, Component.translatable("rarity.angelic." + race).append(" · " + Race.values()[race].chance + "%  ·  ").append(Component.translatable("passive.angelic." + race)).append(" — ").append(Component.translatable("passive.angelic." + race + ".desc")), px + 14, py + 27, 0.8f, 0xFFB8B8C8);
        g.drawString(font, "✦ " + ClientState.data.getInt("points"), px + pw - 14 - font.width("✦ " + ClientState.data.getInt("points")), py + 12, 0xFFFFD75E);

        button(g, mx, my, px + pw - 14 - 90, py + 26, 90, 12, Component.translatable("gui.angelic.settings"), true, color, () -> Minecraft.getInstance().setScreen(new SettingsScreen()));
        int tabW = (pw - 28 - 8) / 3;
        for (int i = 0; i < 3; i++) {
            int tx = px + 14 + i * (tabW + 4), ty = py + 40;
            boolean on = tab == i;
            g.fill(tx, ty, tx + tabW, ty + 16, on ? 0xB0000000 | color : 0x80202030);
            g.fill(tx, ty + 15, tx + tabW, ty + 16, on ? 0xFFFFFFFF : 0xFF000000 | color);
            g.drawCenteredString(font, Component.translatable("gui.angelic.tab" + i), tx + tabW / 2, ty + 4, 0xFFFFFFFF);
            int ti = i;
            hits.add(new Hit(tx, ty, tabW, 16, () -> { click(); tab = ti; tabTime = Util.getMillis(); scroll = 0; }));
        }

        int cy0 = py + 62, cy1 = py + ph - 30;
        g.enableScissor(px + 4, cy0, px + pw - 4, cy1);
        if (tab == 0) tree(g, mx, my, color, race, cy0, cy1, now);
        else if (tab == 1) upgrades(g, mx, my, color, race, cy0, cy1, now);
        else stats(g, mx, my, color, cy0, cy1);
        g.disableScissor();

        float fade = Math.min(1f, (now - tabTime) / 300f);
        if (fade < 1f) g.fill(px + 4, cy0, px + pw - 4, cy1, ((int) ((1 - fade) * 230) << 24) | 0x090912);

        // низ окна
        int by = py + ph - 24;
        button(g, mx, my, px + 14, by, 130, 18, Component.translatable("gui.angelic.exchange"), true, color, () -> Net.send(Net.EXCHANGE, 0));
        button(g, mx, my, px + pw - 144, by, 130, 18, Component.translatable(confirmReset ? "gui.angelic.confirm" : "gui.angelic.reset"), true, confirmReset ? 0xE34B55 : color, () -> {
            if (confirmReset) Net.send(Net.RESET, 0);
            confirmReset = !confirmReset;
        });
        Hud.small(g, Component.translatable("gui.angelic.keys"), px + 154, by + 6, 0.75f, 0xFF9090A0);
    }

    private void tree(GuiGraphics g, int mx, int my, int color, int race, int cy0, int cy1, long now) {
        int tx = px + 14, tw = Math.max(150, (int) (pw * 0.38f)), mid = tx + tw / 2;
        int n = com.angelic.Race.canFly(race) ? 9 : 8;
        float step = Math.max(20f, Math.min(30f, (cy1 - cy0 - 40) / 8f));
        float[] nx = new float[9], ny = new float[9];
        for (int i = 0; i < n; i++) {
            nx[i] = i >= 6 ? mid : mid + (i % 2 == 0 ? -30 : 30);
            ny[i] = cy0 + 20 + i * step + (i >= 6 ? 8 : 0) + (i == 7 ? 10 : 0) + (i == 8 ? 20 : 0);
        }
        // линии между узлами
        Gfx.begin(g, true);
        for (int i = 0; i < n - 1; i++) {
            boolean lit = has(i + 1);
            int segments = 7;
            for (int k = 1; k < segments; k++) {
                float f = k / (float) segments;
                Gfx.draw(g, Gfx.GLOW, nx[i] + (nx[i + 1] - nx[i]) * f, ny[i] + (ny[i + 1] - ny[i]) * f, 8, 8, 0, lit ? color : 0x667788, lit ? 0.9f : 0.5f);
            }
        }
        long wave = now - waveStart;
        if (wave >= 0 && wave < 900) Gfx.draw(g, Gfx.GLOW, mid, cy0 + wave / 900f * (cy1 - cy0), tw, 46, 0, color, 0.6f * (1 - wave / 900f));
        Gfx.end(g);

        int hover = -1;
        for (int i = 0; i < n; i++) {
            int size = i == 6 ? 34 : 30;
            int x = Math.round(nx[i]) - size / 2, y = Math.round(ny[i]) - size / 2;
            boolean h = Gfx.in(mx, my, x, y, size, size) && my >= cy0 && my < cy1;
            if (h) hover = i;
            boolean open = has(i);
            int draw = h ? size + 4 : size;
            int dx = Math.round(nx[i]) - draw / 2, dy = Math.round(ny[i]) - draw / 2;
            g.fill(dx - 2, dy - 2, dx + draw + 2, dy + draw + 2, i == sel ? 0xFFFFFFFF : (open ? 0xFF000000 | color : 0xFF555566));
            g.fill(dx, dy, dx + draw, dy + draw, 0xFF0C0C16);
            Gfx.icon(g, race, i == 7 ? 8 : i == 8 ? 9 : i, dx, dy, draw);
            if (h || i == sel || (open && i < 7)) {
                Gfx.begin(g, true);
                Gfx.draw(g, Gfx.GLOW, nx[i], ny[i], draw * (h ? 2.4f : 1.8f), draw * (h ? 2.4f : 1.8f), 0, color, h ? 0.5f : 0.2f + 0.08f * (float) Math.sin(now / 400.0 + i));
                Gfx.end(g);
            }
            long since = now - unlockTime[i];
            float chain = open ? Math.max(0f, 1f - since / 700f) : 1f;
            if (chain > 0f) {
                g.fill(dx, dy, dx + draw, dy + draw, ((int) (chain * 150) << 24) | 0x101018);
                Gfx.begin(g, false);
                boolean thorn = race == 3 || race == 4 || race == 5 || (race >= 8 && race < 24);
                Gfx.draw(g, thorn ? Gfx.CHAIN_B : Gfx.CHAIN_A, nx[i], ny[i], draw, draw, open ? since / 6f : 0, color, chain * (open ? 1f : (h ? 1f : 0.85f)));
                Gfx.end(g);
            } else if (since < 700 + 400) {
                Gfx.begin(g, true);
                Gfx.draw(g, Gfx.GLOW, nx[i], ny[i], draw * 3f, draw * 3f, 0, 0xFFFFFF, 0.5f * (1 - (since - 700) / 400f));
                Gfx.end(g);
            }
            int idx = i;
            if (h) hits.add(new Hit(x, y, size, size, () -> { click(); sel = idx; }));
        }

        // описание справа
        int shown = hover >= 0 ? hover : sel, dx = tx + tw + 10, dw = px + pw - 14 - dx;
        boolean nim = shown == 7, fl = shown == 8;
        int iconSlot = nim ? 8 : fl ? 9 : shown;
        int grp = com.angelic.Race.group(race);
        String[] TYPE = {"gui.angelic.type_nimbus", "gui.angelic.type_horns", "gui.angelic.type_pass", "gui.angelic.type_wings"};
        String[] HAVE = {"gui.angelic.nimbus_have", "gui.angelic.horns_have", "gui.angelic.pass_have", "gui.angelic.wings_have"};
        Gfx.icon(g, race, iconSlot, dx, cy0 + 4, 40);
        Component name = fl ? Component.translatable("gui.angelic.flight") : nim ? Component.translatable("nimbus.angelic." + race) : Component.translatable("ability.angelic." + race + "." + shown);
        g.drawString(font, name, dx + 48, cy0 + 8, 0xFF000000 | color);
        Hud.small(g, Component.translatable(fl ? "gui.angelic.type_flight" : nim ? TYPE[grp] : shown == 6 ? "gui.angelic.type_ult" : "gui.angelic.type_active"), dx + 48, cy0 + 22, 0.75f, 0xFFA0A0B8);
        Component desc = Component.translatable(fl ? "gui.angelic.flight_desc" + (grp == 3 ? 3 : 0) : nim ? "nimbus.angelic." + race + ".desc" : "ability.angelic." + race + "." + shown + ".desc");
        int ly = cy0 + 50;
        for (FormattedCharSequence line : font.split(desc, (int) (dw / 0.9f))) {
            g.pose().pushPose();
            g.pose().translate(dx, ly, 0);
            g.pose().scale(0.9f, 0.9f, 1);
            g.drawString(font, line, 0, 0, 0xFFE0E0F0);
            g.pose().popPose();
            ly += 10;
        }
        ly += 4;
        if (!nim && !fl) {
            int lv = Hud.level(shown);
            float dmg = Hud.damage(race, shown, lv);
            if (dmg > 0) { g.drawString(font, Component.translatable("gui.angelic.damage", String.format("%.1f", dmg)), dx, ly, 0xFFFF9A9A); ly += 11; }
            g.drawString(font, Component.translatable("gui.angelic.cooldown", String.format("%.1f", Hud.baseCooldown(race, shown, lv))), dx, ly, 0xFF9AD8FF);
            ly += 11;
            g.drawString(font, Component.translatable("gui.angelic.level", lv, lv * 10), dx, ly, 0xFFFFD75E);
            ly += 11;
            if (lv < 3) Hud.small(g, Component.translatable("gui.angelic.next", (lv + 1) * 10, (lv + 1) * 7), dx, ly, 0.8f, 0xFFB0B0C0);
        }
        // кнопка покупки
        int open = ClientState.progress().getInt("open"), points = ClientState.data.getInt("points");
        Component label;
        boolean can = false;
        int cost = 0;
        if (has(shown)) label = Component.translatable(fl ? "gui.angelic.flight_have" : nim ? HAVE[grp] : "gui.angelic.open");
        else if (shown < 6 && shown != open) label = Component.translatable("gui.angelic.need_prev");
        else if (shown == 6 && open < 6) label = Component.translatable("gui.angelic.need_six");
        else {
            cost = shown == 8 ? PlayerData.FLIGHT_COST : shown == 7 ? PlayerData.HALO_COST : shown == 6 ? PlayerData.ULT_COST : PlayerData.COSTS[shown];
            can = points >= cost;
            label = Component.translatable("gui.angelic.buy", cost);
        }
        int slot = shown;
        button(g, mx, my, dx, cy1 - 22, dw, 18, label, can, color, () -> Net.send(Net.BUY, slot));
    }

    private void upgrades(GuiGraphics g, int mx, int my, int color, int race, int cy0, int cy1, long now) {
        int points = ClientState.data.getInt("points");
        int rowH = 30, total = 7 * rowH;
        scroll = Math.max(0, Math.min(Math.max(0, total - (cy1 - cy0)), scroll));
        for (int i = 0; i < 7; i++) {
            int y = cy0 + i * rowH - scroll, x = px + 14, w = pw - 28;
            if (y + rowH < cy0 || y > cy1) continue;
            boolean open = has(i);
            int lv = Hud.level(i);
            g.fill(x, y, x + w, y + rowH - 3, 0x70101020);
            g.fill(x, y, x + 2, y + rowH - 3, 0xFF000000 | color);
            long since = now - upTime[i];
            if (since < 600) {
                Gfx.begin(g, true);
                Gfx.draw(g, Gfx.GLOW, x + 18, y + 12, 70, 70, 0, color, 0.7f * (1 - since / 600f));
                Gfx.end(g);
            }
            Gfx.icon(g, race, i, x + 6, y + 2, 24);
            if (!open) g.fill(x + 6, y + 2, x + 30, y + 26, 0xB0202028);
            g.drawString(font, Component.translatable("ability.angelic." + race + "." + i), x + 38, y + 4, open ? 0xFFFFFFFF : 0xFF888899);
            Hud.small(g, Component.translatable("gui.angelic.upinfo"), x + 38, y + 16, 0.7f, 0xFF9090A0);
            pips(g, x + w - 190, y + 8, 3, lv, color);
            int cost = 2 * (lv + 1), ii = i;
            Component label = !open ? Component.translatable("gui.angelic.locked") : lv >= 3 ? Component.translatable("gui.angelic.max") : Component.translatable("gui.angelic.upgrade", cost);
            boolean can = open && lv < 3 && points >= cost && y >= cy0 - 4 && y + 20 <= cy1 + 4;
            button(g, mx, my, x + w - 140, y + 4, 134, 18, label, can, color, () -> Net.send(Net.UPGRADE, ii));
        }
    }

    private void stats(GuiGraphics g, int mx, int my, int color, int cy0, int cy1) {
        int points = ClientState.data.getInt("points");
        int[] st = ClientState.progress().getIntArray("stats");
        String[] sym = {"❤", "➤", "⚔", "◎", "▲"};
        int rowH = 40, total = 5 * rowH;
        scroll = Math.max(0, Math.min(Math.max(0, total - (cy1 - cy0)), scroll));
        for (int i = 0; i < 5; i++) {
            int y = cy0 + i * rowH - scroll, x = px + 14, w = pw - 28;
            if (y + 36 < cy0 || y > cy1) continue;
            int lv = st.length == 5 ? st[i] : 0, max = i == 4 ? 13 : 5, cost = i == 4 ? 3 + 2 * lv : 2 * (lv + 1);
            g.fill(x, y, x + w, y + 36, 0x70101020);
            g.fill(x, y, x + 2, y + 36, 0xFF000000 | color);
            g.pose().pushPose();
            g.pose().translate(x + 10, y + 8, 0);
            g.pose().scale(2f, 2f, 1);
            g.drawString(font, sym[i], 0, 0, 0xFF000000 | color);
            g.pose().popPose();
            g.drawString(font, Component.translatable("gui.angelic.stat" + i), x + 40, y + 6, 0xFFFFFFFF);
            Hud.small(g, Component.translatable("gui.angelic.stat" + i + ".desc"), x + 40, y + 20, 0.75f, 0xFF9090A0);
            if (i == 4) {
                g.fill(x + w - 262, y + 14, x + w - 152, y + 22, 0xFF14141E);
                g.fill(x + w - 261, y + 15, x + w - 261 + (int) (108 * lv / 13f), y + 21, 0xFF000000 | color);
                Hud.small(g, Component.literal("−" + lv * 5 + "%"), x + w - 262, y + 24, 0.75f, 0xFFFFD75E);
            } else pips(g, x + w - 200, y + 14, 5, lv, color);
            int ii = i;
            boolean can = lv < max && points >= cost && y >= cy0 - 4 && y + 24 <= cy1 + 4;
            button(g, mx, my, x + w - 140, y + 9, 134, 18, lv >= max ? Component.translatable("gui.angelic.max") : Component.translatable("gui.angelic.upgrade", cost), can, color, () -> Net.send(Net.STAT, ii));
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        scroll -= (int) (delta * 14);
        return true;
    }

    @Override
    protected boolean click(double mx, double my, int btn) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (Gfx.in(mx, my, h.x, h.y, h.w, h.h)) { h.act.run(); return true; }
        }
        return false;
    }
}
