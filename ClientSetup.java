package com.angelic.client;

import com.angelic.Angelic;
import com.angelic.ClientConfig;
import com.angelic.Race;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = Angelic.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static final KeyMapping WHEEL = key("wheel", GLFW.GLFW_KEY_R);
    public static final KeyMapping CAST = key("cast", GLFW.GLFW_KEY_G);
    public static final KeyMapping ULT = key("ultimate", GLFW.GLFW_KEY_V);
    public static final KeyMapping MENU = key("menu", GLFW.GLFW_KEY_K);
    public static final KeyMapping FRIENDS = key("friends", GLFW.GLFW_KEY_L);
    public static final KeyMapping WINGS = key("wings", GLFW.GLFW_KEY_H);
    public static final KeyMapping HALO = key("halo", GLFW.GLFW_KEY_J);
    public static final KeyMapping HUD = key("hud", GLFW.GLFW_KEY_F8);
    public static final KeyMapping DASH = key("dash", GLFW.GLFW_KEY_LEFT_ALT);
    public static final KeyMapping FLIGHT = key("flight", GLFW.GLFW_KEY_X);
    public static final KeyMapping SETTINGS = key("settings", GLFW.GLFW_KEY_O);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.angelic." + name, InputConstants.Type.KEYSYM, code, "key.categories.angelic");
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        for (KeyMapping k : new KeyMapping[]{WHEEL, CAST, ULT, MENU, FRIENDS, WINGS, HALO, HUD, DASH, SETTINGS, FLIGHT}) e.register(k);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent e) {
        for (int i = 0; i < 32; i++) {
            int idx = i;
            int color = i == 0 ? 0xFFF1B0 : Race.values()[i].color;
            e.registerSpriteSet(Angelic.GLOW[i].get(), sprites -> new GlowParticle.Provider(sprites, color, false, idx));
            e.registerSpriteSet(Angelic.FLASH[i].get(), sprites -> new GlowParticle.Provider(sprites, color, true, idx));
        }
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            PlayerRenderer renderer = e.getSkin(skin);
            if (renderer != null) renderer.addLayer(new AngelLayer(renderer));
        }
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("hud", (gui, g, partial, w, h) -> {
            float s = ClientConfig.UI_SCALE.get().floatValue();
            g.pose().pushPose();
            g.pose().scale(s, s, 1f);
            Hud.render(g, Math.round(w / s), Math.round(h / s));
            g.pose().popPose();
        });
    }
}
