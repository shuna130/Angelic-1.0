package com.angelic.client;

import com.angelic.ClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** База для окон мода: масштаб интерфейса меняется в настройках мода и не зависит от масштаба Minecraft. */
public abstract class ModScreen extends Screen {
    protected ModScreen(Component title) { super(title); }

    protected float scale() { return ClientConfig.UI_SCALE.get().floatValue(); }

    @Override
    protected final void init() {
        float s = scale();
        width = Math.round(width / s);
        height = Math.round(height / s);
        onInit();
    }

    protected void onInit() {}

    @Override
    public final void render(GuiGraphics g, int mx, int my, float pt) {
        float s = scale();
        Gfx.setTheme(ClientState.race());
        g.pose().pushPose();
        g.pose().scale(s, s, 1f);
        draw(g, Math.round(mx / s), Math.round(my / s), pt);
        g.pose().popPose();
    }

    protected abstract void draw(GuiGraphics g, int mx, int my, float pt);

    @Override
    public final boolean mouseClicked(double mx, double my, int btn) {
        float s = scale();
        return click(mx / s, my / s, btn);
    }

    protected boolean click(double mx, double my, int btn) { return false; }

    @Override
    public final boolean mouseScrolled(double mx, double my, double delta) {
        float s = scale();
        return scrolled(mx / s, my / s, delta);
    }

    protected boolean scrolled(double mx, double my, double delta) { return false; }
}
