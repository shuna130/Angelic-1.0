package com.angelic.client;

import com.angelic.Angelic;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Помощники для рисования светящихся элементов интерфейса. */
public final class Gfx {
    public record Tx(ResourceLocation loc, int w, int h) {}

    private static Tx tx(String n, int w, int h) { return new Tx(new ResourceLocation(Angelic.ID, "textures/gui/" + n + ".png"), w, h); }

    public static final Tx GLOW = tx("glow", 128, 128), RING = tx("ring", 256, 256), RUNES = tx("runering", 256, 256),
            EYES = tx("eyering", 256, 256), RAY = tx("ray", 64, 256), CHAIN_A = tx("chain_a", 48, 48),
            CHAIN_B = tx("chain_b", 48, 48), EYE = tx("eye", 64, 64);
    public static final Tx FEATHER = new Tx(new ResourceLocation(Angelic.ID, "textures/entity/feather.png"), 32, 64);

    /** Включается, когда у игрока демоническая раса: окна рисуются обсидиановыми панелями с острыми углами. */
    public static boolean demon;
    /** 0 ANGELIC, 1 DEMONIC, 2 UNDEAD, 3 SPIRITUAL: у каждой стороны свой стиль окон. */
    public static int theme;

    public static void setTheme(int race) {
        theme = race < 0 ? 0 : race / 8;
        demon = theme == 1;
    }

    public static String title() { return new String[]{"✦ ANGELIC ✦", "✦ DEMONIC ✦", "✦ UNDEAD ✦", "✦ SPIRITUAL ✦"}[theme]; }
    public static int accent() { return new int[]{0xFFD75E, 0xFF5A4A, 0x9AE08A, 0x8AD8FF}[theme]; }

    public static int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));
        return (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t) << 16 | (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t) << 8 | (int) ((a & 255) * (1 - t) + (b & 255) * t);
    }

    /** Ник с маленькой иконкой расы в начале и переливом цвета расы. Возвращает ширину. */
    public static int nick(GuiGraphics g, net.minecraft.client.gui.Font font, String name, int race, int x, int y, float t) {
        int cx = x;
        if (race >= 0) { icon(g, race, 7, x, y, 8); cx += 10; }
        int base = race < 0 ? 0xCCCCCC : com.angelic.Race.values()[race].color;
        int[] second = {0xFFFFFF, 0xFFB060, 0xE0FFD8, 0xFFFFFF};
        int grp = race < 0 ? 0 : race / 8;
        for (int i = 0; i < name.length(); i++) {
            float k = 0.5f + 0.5f * (float) Math.sin(t * (grp == 1 ? 6 : 3) + i * 0.6f);
            int col = race < 0 ? base : mix(base, second[grp], k * 0.6f);
            String ch = String.valueOf(name.charAt(i));
            g.drawString(font, ch, cx, y, 0xFF000000 | col);
            cx += font.width(ch);
        }
        return cx - x;
    }

    private static void undeadPanel(GuiGraphics g, int x, int y, int w, int h, int color) {
        int c = 0xFF000000 | color, soft = 0x80000000 | color;
        g.fill(x, y, x + w, y + h, 0xE00A0F0B);
        for (int i = x; i < x + w; i += 17) { g.fill(i, y, Math.min(i + 14, x + w), y + 2, c); g.fill(i + 4, y + h - 2, Math.min(i + 18, x + w), y + h, c); }
        for (int j = y; j < y + h; j += 17) { g.fill(x, j, x + 2, Math.min(j + 14, y + h), c); g.fill(x + w - 2, j + 5, x + w, Math.min(j + 19, y + h), c); }
        for (int k = 0; k < 7; k++) { g.fill(x + 3 + k * 2, y + 3 + k * 3, x + 5 + k * 2, y + 4 + k * 3, soft); g.fill(x + w - 5 - k * 2, y + h - 4 - k * 3, x + w - 3 - k * 2, y + h - 3 - k * 3, soft); }
        g.fill(x + w / 2 - 8, y - 2, x + w / 2 + 8, y, c);
    }

    private static void diamond(GuiGraphics g, int cx, int cy, int r, int c) {
        for (int i = -r; i <= r; i++) g.fill(cx - (r - Math.abs(i)), cy + i, cx + (r - Math.abs(i)) + 1, cy + i + 1, c);
    }

    private static void spiritPanel(GuiGraphics g, int x, int y, int w, int h, int color) {
        int c = 0xFF000000 | color, soft = 0x70000000 | color;
        g.fill(x, y, x + w, y + h, 0x9A0C1424);
        g.fill(x, y, x + w, y + 1, c); g.fill(x, y + h - 1, x + w, y + h, c); g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, c);
        g.fill(x + 3, y + 3, x + w - 3, y + 4, soft); g.fill(x + 3, y + h - 4, x + w - 3, y + h - 3, soft);
        g.fill(x + 3, y + 3, x + 4, y + h - 3, soft); g.fill(x + w - 4, y + 3, x + w - 3, y + h - 3, soft);
        diamond(g, x, y, 5, c); diamond(g, x + w, y, 5, c); diamond(g, x, y + h, 5, c); diamond(g, x + w, y + h, 5, c);
        diamond(g, x + w / 2, y, 4, c); diamond(g, x + w / 2, y + h, 4, c);
    }

    private static final ResourceLocation[] ICONS = new ResourceLocation[32];

    static {
        for (int i = 0; i < 32; i++) ICONS[i] = new ResourceLocation(Angelic.ID, "textures/gui/icons_" + i + ".png");
    }

    public static void begin(GuiGraphics g, boolean additive) {
        g.flush();
        RenderSystem.enableBlend();
        if (additive) RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        else RenderSystem.defaultBlendFunc();
    }

    public static void end(GuiGraphics g) {
        g.flush();
        g.setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
    }

    /** Рисует текстуру по центру с поворотом и цветом. */
    public static void draw(GuiGraphics g, Tx t, float cx, float cy, float w, float h, float rot, int rgb, float a) {
        g.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, Math.max(0, Math.min(1, a)));
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        if (rot != 0) g.pose().mulPose(Axis.ZP.rotationDegrees(rot));
        g.blit(t.loc, Math.round(-w / 2), Math.round(-h / 2), Math.round(w), Math.round(h), 0f, 0f, t.w, t.h, t.w, t.h);
        g.pose().popPose();
    }

    /** То же, но точка вращения в верхней середине (для лучей). */
    public static void drawFrom(GuiGraphics g, Tx t, float px, float py, float w, float h, float rot, int rgb, float a) {
        g.setColor((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, Math.max(0, Math.min(1, a)));
        g.pose().pushPose();
        g.pose().translate(px, py, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(rot));
        g.blit(t.loc, Math.round(-w / 2), 0, Math.round(w), Math.round(h), 0f, 0f, t.w, t.h, t.w, t.h);
        g.pose().popPose();
    }

    public static void icon(GuiGraphics g, int race, int slot, int x, int y, int size) {
        g.blit(ICONS[race], x, y, size, size, slot * 48f, 0f, 48, 48, 480, 48);
    }

    /** Окно с рамкой цвета расы и угловыми украшениями. */
    private static void demonPanel(GuiGraphics g, int x, int y, int w, int h, int color) {
        int c = 0xFF000000 | color, soft = 0x90000000 | color, fill = 0xE0080406, cut = 9;
        g.fill(x + cut, y, x + w - cut, y + h, fill);
        g.fill(x, y + cut, x + w, y + h - cut, fill);
        for (int i = 0; i < cut; i++) {
            g.fill(x + cut - i, y + i, x + cut, y + i + 1, fill);
            g.fill(x + w - cut, y + i, x + w - cut + i, y + i + 1, fill);
            g.fill(x + cut - i, y + h - 1 - i, x + cut, y + h - i, fill);
            g.fill(x + w - cut, y + h - 1 - i, x + w - cut + i, y + h - i, fill);
            g.fill(x + cut - i - 1, y + i, x + cut - i, y + i + 1, c);
            g.fill(x + w - cut + i, y + i, x + w - cut + i + 1, y + i + 1, c);
            g.fill(x + cut - i - 1, y + h - 1 - i, x + cut - i, y + h - i, c);
            g.fill(x + w - cut + i, y + h - 1 - i, x + w - cut + i + 1, y + h - i, c);
        }
        g.fill(x + cut, y, x + w - cut, y + 1, c);
        g.fill(x + cut, y + h - 1, x + w - cut, y + h, c);
        g.fill(x, y + cut, x + 1, y + h - cut, c);
        g.fill(x + w - 1, y + cut, x + w, y + h - cut, c);
        g.fill(x + cut + 2, y + 3, x + w - cut - 2, y + 4, 0x50000000 | color);
        g.fill(x + cut + 2, y + h - 4, x + w - cut - 2, y + h - 3, 0x50000000 | color);
        g.fill(x + w / 2 - 14, y - 3, x + w / 2 + 14, y, c);
        g.fill(x + w / 2 - 6, y - 6, x + w / 2 + 6, y - 3, c);
        g.fill(x + w / 2 - 14, y + h, x + w / 2 + 14, y + h + 3, c);
        g.fill(x - 3, y + h / 2 - 8, x, y + h / 2 + 8, soft);
        g.fill(x + w, y + h / 2 - 8, x + w + 3, y + h / 2 + 8, soft);
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h, int color) {
        if (theme == 2) { undeadPanel(g, x, y, w, h, color); return; }
        if (theme == 3) { spiritPanel(g, x, y, w, h, color); return; }
        if (demon) { demonPanel(g, x, y, w, h, color); return; }
        int c = 0xFF000000 | color, soft = 0x80000000 | color;
        g.fill(x, y, x + w, y + h, 0xD0090912);
        g.fill(x, y, x + w, y + 1, soft);
        g.fill(x, y + h - 1, x + w, y + h, soft);
        g.fill(x, y, x + 1, y + h, soft);
        g.fill(x + w - 1, y, x + w, y + h, soft);
        int L = 12;
        g.fill(x - 1, y - 1, x + L, y, c); g.fill(x - 1, y - 1, x, y + L, c);
        g.fill(x + w - L, y - 1, x + w + 1, y, c); g.fill(x + w, y - 1, x + w + 1, y + L, c);
        g.fill(x - 1, y + h, x + L, y + h + 1, c); g.fill(x - 1, y + h - L, x, y + h + 1, c);
        g.fill(x + w - L, y + h, x + w + 1, y + h + 1, c); g.fill(x + w, y + h - L, x + w + 1, y + h + 1, c);
    }

    public static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
}
