package com.angelic.client;

import com.angelic.Race;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

/** Колесо: держи R, веди мышью в сторону способности, отпусти R. Применяется кнопкой G. */
public class WheelScreen extends ModScreen {
    private int hovered = Math.max(0, Math.min(5, ClientState.selected));

    public WheelScreen() { super(Component.literal("wheel")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    protected void onInit() {
        // курсор в центр, чтобы выбор шёл по направлению движения мыши
        GLFW.glfwSetCursorPos(minecraft.getWindow().getWindow(), minecraft.getWindow().getScreenWidth() / 2.0, minecraft.getWindow().getScreenHeight() / 2.0);
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        int race = ClientState.race();
        if (race < 0) return;
        int color = Race.values()[race].color;
        float t = (Util.getMillis() % 100000L) / 1000f;
        float cx = width / 2f, cy = height / 2f - 20, R = Math.max(80, Math.min(120, Math.min(width, height) * 0.25f));
        Backdrop.wheel(g, cx, cy, R, race);

        double dx = mx - cx, dy = my - cy;
        double ang = Math.atan2(dx, -dy);
        if (ang < 0) ang += Math.PI * 2;
        if (Math.hypot(dx, dy) > 14) hovered = (int) ((ang + Math.PI / 6) / (Math.PI / 3)) % 6;

        // указатель на выбранную способность
        double selAng = hovered * Math.PI / 3;
        Gfx.begin(g, true);
        Gfx.drawFrom(g, Gfx.RAY, cx, cy, 26, R * 0.95f, (float) Math.toDegrees(selAng) + 180f, color, 0.7f);
        Gfx.end(g);

        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            float x = cx + (float) Math.sin(a) * R, y = cy - (float) Math.cos(a) * R;
            boolean sel = i == hovered, open = Hud.unlocked(i);
            int size = sel ? 52 : 42;
            if (sel) {
                Gfx.begin(g, true);
                Gfx.draw(g, Gfx.GLOW, x, y, 120, 120, 0, color, 0.55f + 0.15f * (float) Math.sin(t * 4));
                Gfx.draw(g, Gfx.RING, x, y, size + 26, size + 26, t * 40, color, 0.9f);
                Gfx.end(g);
            }
            int ix = Math.round(x) - size / 2, iy = Math.round(y) - size / 2;
            g.fill(ix - 2, iy - 2, ix + size + 2, iy + size + 2, sel ? 0xFFFFFFFF : 0xFF000000 | color);
            g.fill(ix, iy, ix + size, iy + size, 0xFF0C0C16);
            Gfx.icon(g, race, i, ix, iy, size);
            long cd = Hud.cooldownTicks(i);
            if (!open) {
                g.fill(ix, iy, ix + size, iy + size, 0xD0202028);
                g.drawCenteredString(font, "✖", Math.round(x), Math.round(y) - 4, 0xFFAAAAAA);
            } else if (cd > 0) {
                g.fill(ix, iy, ix + size, iy + size, 0xB0000000);
                g.drawCenteredString(font, Long.toString((cd + 19) / 20), Math.round(x), Math.round(y) - 4, 0xFFFFFFFF);
            }
        }

        // центр: большая иконка и название
        int ci = 36;
        Gfx.icon(g, race, hovered, Math.round(cx) - ci / 2, Math.round(cy) - ci / 2 - 6, ci);
        g.drawCenteredString(font, Component.translatable("ability.angelic." + race + "." + hovered), Math.round(cx), Math.round(cy) + 16, 0xFF000000 | color);

        // описание, урон и перезарядка выбранной способности
        int lv = Hud.level(hovered), bw = 260, bx = Math.round(cx) - bw / 2, by = Math.round(cy + R + 44);
        float dmg = Hud.damage(race, hovered, lv);
        var lines = font.split(Component.translatable("ability.angelic." + race + "." + hovered + ".desc"), bw - 20);
        int bh = 22 + lines.size() * 10 + 24;
        Gfx.panel(g, bx, by, bw, bh, color);
        g.drawString(font, Component.translatable("ability.angelic." + race + "." + hovered), bx + 10, by + 6, 0xFF000000 | color);
        int ly = by + 20;
        for (FormattedCharSequence line : lines) { g.drawString(font, line, bx + 10, ly, 0xFFE0E0F0); ly += 10; }
        Component dmgText = dmg > 0 ? Component.translatable("gui.angelic.damage", String.format("%.1f", dmg)) : Component.translatable("gui.angelic.nodamage");
        g.drawString(font, dmgText, bx + 10, ly + 4, 0xFFFF9A9A);
        Component cdText = Component.translatable("gui.angelic.cooldown", String.format("%.1f", Hud.baseCooldown(race, hovered, lv)));
        g.drawString(font, cdText, bx + bw - 10 - font.width(cdText), ly + 4, 0xFF9AD8FF);
        g.drawCenteredString(font, Component.translatable("gui.angelic.wheelhint", ClientSetup.CAST.getTranslatedKeyMessage()), Math.round(cx), by + bh + 6, 0xFF9090A0);
    }

    @Override
    public void tick() {
        int key = ClientSetup.WHEEL.getKey().getValue();
        if (!InputConstants.isKeyDown(minecraft.getWindow().getWindow(), key)) {
            if (Hud.unlocked(hovered)) ClientState.selected = hovered;
            onClose();
        }
    }
}
