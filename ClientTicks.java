package com.angelic.client;

import com.angelic.Angelic;
import com.angelic.ClientConfig;
import com.angelic.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Angelic.ID, value = Dist.CLIENT)
public final class ClientTicks {
    private static boolean charging;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (ClientState.announceTicks > 0) ClientState.announceTicks--;
        if (ClientState.rouletteTicks > 0 && --ClientState.rouletteTicks == 0) {
            ClientState.announceRace = ClientState.rouletteRace;
            ClientState.announceTicks = 100;
        }

        boolean hold = ClientSetup.ULT.isDown() && mc.screen == null && mc.player.isAlive();
        if (hold && !charging) Net.send(Net.CHARGE_START, 0);
        if (!hold && charging) Net.send(Net.CHARGE_STOP, 0);
        charging = hold;
        ClientState.chargeTicks = hold ? ClientState.chargeTicks + 1 : 0;

        while (ClientSetup.WHEEL.consumeClick()) if (mc.screen == null && ClientState.race() >= 0) mc.setScreen(new WheelScreen());
        while (ClientSetup.CAST.consumeClick()) if (mc.screen == null) Net.send(Net.CAST, ClientState.selected);
        while (ClientSetup.MENU.consumeClick()) if (mc.screen == null) mc.setScreen(new AngelScreen());
        while (ClientSetup.FRIENDS.consumeClick()) if (mc.screen == null) mc.setScreen(new FriendsScreen());
        while (ClientSetup.WINGS.consumeClick()) Net.send(Net.WINGS, 0);
        while (ClientSetup.HALO.consumeClick()) Net.send(Net.HALO, 0);
        while (ClientSetup.HUD.consumeClick()) ClientConfig.HUD.set(!ClientConfig.HUD.get());
        while (ClientSetup.FLIGHT.consumeClick()) if (mc.screen == null && ClientState.race() >= 0) Net.send(Net.FLIGHT, 0);
        while (ClientSetup.SETTINGS.consumeClick()) if (mc.screen == null) mc.setScreen(new SettingsScreen());
        while (ClientSetup.DASH.consumeClick()) {
            if (mc.screen != null || ClientState.race() < 0 || mc.level == null || mc.level.getGameTime() < ClientState.dashReady) continue;
            int keys = (mc.options.keyUp.isDown() ? 1 : 0) | (mc.options.keyDown.isDown() ? 2 : 0) | (mc.options.keyLeft.isDown() ? 4 : 0) | (mc.options.keyRight.isDown() ? 8 : 0);
            Net.send(Net.DASH, keys);
            ClientState.dashReady = mc.level.getGameTime() + 40;
        }
        if (mc.player.tickCount % 3 == 0) {
            ambient(mc);
            if (mc.level != null && ClientConfig.EFFECTS.get() && mc.player.getMainHandItem().is(Angelic.HEART.get())) {
                var rn = mc.level.random;
                var look = mc.player.getLookAngle();
                mc.level.addParticle(Angelic.GLOW[13].get(), mc.player.getX() + look.x * 0.6 + (rn.nextDouble() - 0.5) * 0.4, mc.player.getEyeY() - 0.4 + (rn.nextDouble() - 0.5) * 0.3,
                        mc.player.getZ() + look.z * 0.6 + (rn.nextDouble() - 0.5) * 0.4, 0, 0.02, 0);
            }
        }
    }

    /** Лёгкие частицы вокруг крыльев и нимба: у каждой расы свои. */
    private static void ambient(Minecraft mc) {
        ClientLevel lvl = mc.level;
        if (lvl == null || !ClientConfig.EFFECTS.get() || !ClientConfig.AMBIENT.get() || ClientState.rouletteActive()) return;
        for (Player pl : lvl.players()) {
            Net.Visual v = ClientState.VISUALS.get(pl.getUUID());
            if (v == null || v.race() < 0 || pl.isInvisible() || mc.player.distanceToSqr(pl) > 900) continue;
            int r = v.race();
            double yaw = Math.toRadians(pl.yBodyRot), fx = -Math.sin(yaw), fz = Math.cos(yaw), rx = Math.cos(yaw), rz = Math.sin(yaw);
            var rnd = lvl.random;
            if (v.wings() && r < 8) {
                int n = r == 6 ? 2 : 1;
                for (int i = 0; i < n; i++) {
                    double side = rnd.nextBoolean() ? 1 : -1, x = 0.25 + rnd.nextDouble() * (r >= 6 ? 1.6 : 1.1);
                    double y = 1.2 + rnd.nextDouble() * (r >= 6 ? 1.0 : 0.7), back = 0.3 + rnd.nextDouble() * 0.25;
                    double px = pl.getX() + rx * side * x - fx * back, pz = pl.getZ() + rz * side * x - fz * back, py = pl.getY() + y;
                    double vy = switch (r) { case 6, 5, 4 -> 0.04 + rnd.nextDouble() * 0.03; case 3 -> 0.02; default -> -0.01; };
                    lvl.addParticle(Angelic.GLOW[r].get(), px, py, pz, (rnd.nextDouble() - 0.5) * 0.01, vy, (rnd.nextDouble() - 0.5) * 0.01);
                }
            }
            if (v.halo() && rnd.nextInt(r >= 8 ? 4 : 6) == 0) {
                double a = rnd.nextDouble() * Math.PI * 2;
                lvl.addParticle(Angelic.GLOW[r].get(), pl.getX() + Math.cos(a) * 0.35, pl.getY() + pl.getBbHeight() + 0.2, pl.getZ() + Math.sin(a) * 0.35, 0, 0.01, 0);
            }
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientState.VISUALS.clear();
        ClientState.PULSE.clear();
        ClientState.rouletteTicks = 0;
        VfxRender.clear();
        ClientState.data = new CompoundTag();
        ClientState.announceTicks = 0;
        ClientState.flashTicks = 0;
    }
}
