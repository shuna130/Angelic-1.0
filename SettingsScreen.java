package com.angelic.client;

import com.angelic.ClientConfig;
import com.angelic.Race;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.List;

/** Настройки мода: размер интерфейса, крылья, нимбы и рога, частицы, эффекты и части HUD. */
public class SettingsScreen extends ModScreen {
    private record Hit(int x, int y, int w, int h, Runnable act) {}

    private final List<Hit> hits = new ArrayList<>();
    private int scroll;

    public SettingsScreen() { super(Component.translatable("gui.angelic.settings_title")); }

    @Override public boolean isPauseScreen() { return false; }

    private void click() { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)); }

    private void toggle(ForgeConfigSpec.BooleanValue v) {
        v.set(!v.get());
        ClientConfig.SPEC.save();
        click();
    }

    private void step(ForgeConfigSpec.DoubleValue v, double d, double min, double max, boolean relayout) {
        v.set(Math.max(min, Math.min(max, Math.round((v.get() + d) * 20) / 20.0)));
        ClientConfig.SPEC.save();
        if (relayout) {
            Minecraft mc = Minecraft.getInstance();
            resize(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        }
    }

    private void rowBack(GuiGraphics g, int x, int y, int w, int color, String key) {
        g.fill(x, y, x + w, y + 19, 0x70101020);
        g.fill(x, y, x + 2, y + 19, 0xFF000000 | color);
        g.drawString(font, Component.translatable(key), x + 8, y + 6, 0xFFFFFFFF);
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my, float partial) {
        int race = ClientState.race(), theme = Math.max(0, race), color = Race.values()[theme].color;
        Backdrop.draw(g, width, height, theme);
        hits.clear();
        int pw = Math.min(width - 16, 460), ph = Math.min(height - 16, 300), px = (width - pw) / 2, py = (height - ph) / 2;
        Gfx.panel(g, px, py, pw, ph, color);
        g.drawCenteredString(font, Component.literal("⚙ ").append(title), width / 2, py + 9, 0xFF000000 | color);

        int top = py + 26, bottom = py + ph - 8, rowH = 22, rows = 21;
        scroll = Math.max(0, Math.min(Math.max(0, rows * rowH - (bottom - top)), scroll));
        g.enableScissor(px + 4, top, px + pw - 4, bottom);
        int y = top - scroll, x = px + 12, w = pw - 24, bx = x + w - 96;
        // ползунок размера интерфейса
        rowBack(g, x, y, w, color, "set.ui_scale");
        slider(g, bx, y + 2, color, (ClientConfig.UI_SCALE.get() - 0.5) / 1.5, ClientConfig.UI_SCALE, 0.1, 0.5, 2.0, true, y, top, bottom);
        g.drawString(font, String.format("%d%%", Math.round(ClientConfig.UI_SCALE.get() * 100)), bx - 34, y + 6, 0xFFFFD75E);
        y += rowH;
        ForgeConfigSpec.BooleanValue[] bools = {ClientConfig.WINGS_SELF, ClientConfig.WINGS_OTHERS, ClientConfig.HALO_SELF, ClientConfig.HALO_OTHERS,
                ClientConfig.AMBIENT, ClientConfig.EFFECTS};
        String[] bk = {"set.wings_self", "set.wings_others", "set.halo_self", "set.halo_others", "set.ambient", "set.effects"};
        for (int i = 0; i < bools.length; i++) { toggleRow(g, x, y, w, color, bk[i], bools[i], y, top, bottom); y += rowH; }
        // плотность частиц
        rowBack(g, x, y, w, color, "set.particles");
        g.fill(bx, y + 2, bx + 90, y + 17, 0xB0000000 | color);
        g.drawCenteredString(font, Component.translatable("set.dens" + ClientConfig.PARTICLES.get()), bx + 45, y + 6, 0xFFFFFFFF);
        if (y >= top - 4 && y + 18 <= bottom + 4) hits.add(new Hit(bx, y + 2, 90, 15, () -> { ClientConfig.PARTICLES.set((ClientConfig.PARTICLES.get() + 1) % 5); ClientConfig.SPEC.save(); click(); }));
        y += rowH;
        rowBack(g, x, y, w, color, "set.demon_style");
        boolean ds = ClientConfig.DEMON_STYLE.get();
        g.fill(bx, y + 2, bx + 90, y + 17, ds ? 0xB0000000 | color : 0x80303040);
        g.drawCenteredString(font, Component.translatable(ds ? "set.style_demon" : "set.style_plain"), bx + 45, y + 6, 0xFFFFFFFF);
        if (y >= top - 4 && y + 18 <= bottom + 4) hits.add(new Hit(bx, y + 2, 90, 15, () -> toggle(ClientConfig.DEMON_STYLE)));
        y += rowH;
        rowBack(g, x, y, w, color, "set.opacity");
        slider(g, bx, y + 2, color, (ClientConfig.OPACITY.get() - 0.1) / 0.9, ClientConfig.OPACITY, 0.05, 0.1, 1.0, false, y, top, bottom);
        y += rowH;
        toggleRow(g, x, y, w, color, "set.vfx", ClientConfig.VFX, y, top, bottom);
        y += rowH;
        rowBack(g, x, y, w, color, "set.vfx_opacity");
        slider(g, bx, y + 2, color, (ClientConfig.VFX_OPACITY.get() - 0.1) / 0.9, ClientConfig.VFX_OPACITY, 0.05, 0.1, 1.0, false, y, top, bottom);
        y += rowH;
        ForgeConfigSpec.BooleanValue[] more = {ClientConfig.FLASH, ClientConfig.ANNOUNCE, ClientConfig.HUD, ClientConfig.HUD_CARD, ClientConfig.HUD_BAR,
                ClientConfig.HUD_ALLIES, ClientConfig.HUD_CHARGE, ClientConfig.HUD_DASH};
        String[] mk = {"set.flash", "set.announce", "set.hud", "set.hud_card", "set.hud_bar", "set.hud_allies", "set.hud_charge", "set.hud_dash"};
        for (int i = 0; i < more.length; i++) { toggleRow(g, x, y, w, color, mk[i], more[i], y, top, bottom); y += rowH; }
        g.disableScissor();
    }

    private void toggleRow(GuiGraphics g, int x, int y, int w, int color, String key, ForgeConfigSpec.BooleanValue v, int rowY, int top, int bottom) {
        rowBack(g, x, y, w, color, key);
        int bx = x + w - 96;
        boolean on = v.get();
        g.fill(bx, y + 2, bx + 90, y + 17, on ? 0xB0000000 | color : 0x80303040);
        g.drawCenteredString(font, Component.translatable(on ? "gui.angelic.on" : "gui.angelic.off"), bx + 45, y + 6, on ? 0xFFFFFFFF : 0xFF999999);
        if (rowY >= top - 4 && rowY + 18 <= bottom + 4) hits.add(new Hit(bx, y + 2, 90, 15, () -> toggle(v)));
    }

    private void slider(GuiGraphics g, int bx, int by, int color, double frac, ForgeConfigSpec.DoubleValue v, double stepV, double min, double max, boolean relayout, int rowY, int top, int bottom) {
        g.fill(bx, by, bx + 90, by + 15, 0x80303040);
        g.fill(bx + 12, by + 5, bx + 78, by + 10, 0xFF20202C);
        g.fill(bx + 12, by + 5, bx + 12 + (int) (66 * Math.max(0, Math.min(1, frac))), by + 10, 0xFF000000 | color);
        g.drawCenteredString(font, "−", bx + 6, by + 4, 0xFFFFFFFF);
        g.drawCenteredString(font, "+", bx + 84, by + 4, 0xFFFFFFFF);
        if (rowY >= top - 4 && rowY + 18 <= bottom + 4) {
            hits.add(new Hit(bx, by, 12, 15, () -> { click(); step(v, -stepV, min, max, relayout); }));
            hits.add(new Hit(bx + 78, by, 12, 15, () -> { click(); step(v, stepV, min, max, relayout); }));
        }
    }

    @Override
    protected boolean scrolled(double mx, double my, double delta) {
        scroll -= (int) (delta * 16);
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
