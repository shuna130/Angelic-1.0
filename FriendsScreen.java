package com.angelic.client;

import com.angelic.Race;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.*;

/** Союзники, входящие запросы и список игроков для приглашения. */
public class FriendsScreen extends ModScreen {
    private record Hit(int x, int y, int w, int h, Runnable act) {}

    private static final Set<String> SENT = new HashSet<>();
    private final List<Hit> hits = new ArrayList<>();
    private int scrollL, scrollR;

    public FriendsScreen() { super(Component.translatable("gui.angelic.friends")); }

    @Override public boolean isPauseScreen() { return false; }

    private void cmd(String c) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.connection.sendCommand(c);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, Component label, int color, boolean enabled, Runnable act) {
        boolean hover = enabled && Gfx.in(mx, my, x, y, w, 14);
        g.fill(x, y, x + w, y + 14, enabled ? (hover ? 0xC0000000 | color : 0x70000000 | color) : 0x70202028);
        g.drawCenteredString(font, label, x + w / 2, y + 3, enabled ? 0xFFFFFFFF : 0xFF888899);
        if (enabled) hits.add(new Hit(x, y, w, 14, act));
    }

    private void head(GuiGraphics g, UUID id, int x, int y) {
        Minecraft mc = Minecraft.getInstance();
        PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(id);
        if (info != null) PlayerFaceRenderer.draw(g, info.getSkinLocation(), x, y, 16);
        else g.fill(x, y, x + 16, y + 16, 0xFF30303C);
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        Minecraft mc = Minecraft.getInstance();
        int race = ClientState.race();
        int theme = Math.max(0, race), color = Race.values()[theme].color;
        Backdrop.draw(g, width, height, theme);
        hits.clear();
        int pw = Math.min(width - 16, 460), ph = Math.min(height - 16, 280), px = (width - pw) / 2, py = (height - ph) / 2;
        Gfx.panel(g, px, py, pw, ph, color);
        g.drawCenteredString(font, Component.literal("✦ ").append(title).append(" ✦"), width / 2, py + 9, 0xFF000000 | color);

        int colW = (pw - 36) / 2, lx = px + 12, rx = px + 24 + colW, top = py + 28, bottom = py + ph - 22;
        CompoundTag allies = ClientState.data.getCompound("allies"), hp = ClientState.data.getCompound("allyHp");
        List<String> reqs = new ArrayList<>();
        for (Tag t : ClientState.data.getList("requests", Tag.TAG_STRING)) reqs.add(t.getAsString());

        // левая колонка: союзники
        g.drawString(font, Component.translatable("gui.angelic.allies_title"), lx, top, 0xFFFFD75E);
        g.enableScissor(lx, top + 12, lx + colW, bottom);
        int y = top + 14 - scrollL;
        if (allies.getAllKeys().isEmpty()) Hud.small(g, Component.translatable("gui.angelic.no_allies"), lx + 2, y + 2, 0.85f, 0xFF9090A0);
        for (String id : allies.getAllKeys()) {
            String name = allies.getString(id);
            g.fill(lx, y, lx + colW, y + 22, 0x70101020);
            head(g, UUID.fromString(id), lx + 3, y + 3);
            Gfx.nick(g, font, font.plainSubstrByWidth(name, colW - 120), ClientState.raceOf(id), lx + 24, y + 3, (Util.getMillis() % 100000L) / 1000f);
            Component state = hp.contains(id) ? Component.literal("♥ " + hp.getInt(id)) : Component.translatable("gui.angelic.offline");
            Hud.small(g, state, lx + 24, y + 13, 0.8f, hp.contains(id) ? 0xFFFF7A8A : 0xFF777788);
            button(g, mx, my, lx + colW - 64, y + 4, 60, Component.translatable("gui.angelic.remove"), 0xE34B55, true, () -> cmd("angel ally remove " + name));
            y += 25;
        }
        g.disableScissor();

        // правая колонка: запросы и игроки
        g.enableScissor(rx, top, rx + colW, bottom);
        int ry = top - scrollR;
        if (!reqs.isEmpty()) {
            g.drawString(font, Component.translatable("gui.angelic.requests"), rx, ry, 0xFF7ADFFF);
            ry += 14;
            for (String name : reqs) {
                g.fill(rx, ry, rx + colW, ry + 20, 0x70102030);
                g.drawString(font, font.plainSubstrByWidth(name, colW - 100), rx + 5, ry + 6, 0xFFFFFFFF);
                button(g, mx, my, rx + colW - 90, ry + 3, 44, Component.translatable("gui.angelic.accept"), 0x55DD77, true, () -> cmd("angel ally accept " + name));
                button(g, mx, my, rx + colW - 43, ry + 3, 40, Component.translatable("gui.angelic.deny"), 0xE34B55, true, () -> cmd("angel ally deny " + name));
                ry += 23;
            }
            ry += 4;
        }
        g.drawString(font, Component.translatable("gui.angelic.players"), rx, ry, 0xFFFFD75E);
        ry += 14;
        List<PlayerInfo> online = new ArrayList<>();
        if (mc.getConnection() != null) for (PlayerInfo i : mc.getConnection().getOnlinePlayers()) if (mc.player == null || !i.getProfile().getId().equals(mc.player.getUUID())) online.add(i);
        online.sort(Comparator.comparing(i -> i.getProfile().getName().toLowerCase(Locale.ROOT)));
        if (online.isEmpty()) Hud.small(g, Component.translatable("gui.angelic.no_players"), rx + 2, ry + 2, 0.85f, 0xFF9090A0);
        for (PlayerInfo info : online) {
            String name = info.getProfile().getName();
            boolean ally = allies.contains(info.getProfile().getId().toString());
            boolean sent = SENT.contains(name);
            g.fill(rx, ry, rx + colW, ry + 22, 0x70101020);
            PlayerFaceRenderer.draw(g, info.getSkinLocation(), rx + 3, ry + 3, 16);
            Gfx.nick(g, font, font.plainSubstrByWidth(name, colW - 110), ClientState.raceOf(info.getProfile().getId().toString()), rx + 24, ry + 7, (Util.getMillis() % 100000L) / 1000f);
            Component label = Component.translatable(ally ? "gui.angelic.is_ally" : sent ? "gui.angelic.sent" : "gui.angelic.add");
            button(g, mx, my, rx + colW - 70, ry + 4, 66, label, color, !ally && !sent, () -> { SENT.add(name); cmd("angel ally add " + name); });
            ry += 25;
        }
        g.disableScissor();
        g.drawCenteredString(font, Component.translatable("gui.angelic.friends_hint"), width / 2, py + ph - 14, 0xFF9090A0);
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        int pw = Math.min(width - 16, 460), px = (width - pw) / 2, colW = (pw - 36) / 2;
        if (mx < px + 12 + colW + 6) scrollL = Math.max(0, scrollL - (int) (delta * 16));
        else scrollR = Math.max(0, scrollR - (int) (delta * 16));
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
