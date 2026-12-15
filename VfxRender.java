package com.angelic.client;

import com.angelic.Angelic;
import com.angelic.ClientConfig;
import com.angelic.Fx;
import com.angelic.Net;
import com.angelic.Race;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Полупрозрачные объёмные эффекты: купола, кольца, руны, столбы и лучи рисуются текстурами, а не частицами. */
@Mod.EventBusSubscriber(modid = Angelic.ID, value = Dist.CLIENT)
public final class VfxRender {
    private record E(Net.Vfx m, long start) {}

    private static final List<E> ACTIVE = new ArrayList<>();
    private static final ResourceLocation LATTICE = tex("vfx/lattice"), SHOCK = tex("vfx/shock"), COLUMN = tex("vfx/column"),
            RUNE = tex("gui/runering"), RING = tex("gui/ring"), EYE = tex("gui/eye");
    private static final java.util.Random RND = new java.util.Random();

    private static ResourceLocation tex(String n) { return new ResourceLocation(Angelic.ID, "textures/" + n + ".png"); }

    public static void add(Net.Vfx m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (m.kind() == Fx.V_BURST) {
            if (!ClientConfig.EFFECTS.get()) return;
            int n = (int) m.a();
            for (int i = 0; i < n; i++) {
                Vector3f d = new Vector3f((float) RND.nextGaussian(), (float) RND.nextGaussian(), (float) RND.nextGaussian());
                if (d.lengthSquared() < 1e-6f) continue;
                d.normalize(m.b() * (0.4f + RND.nextFloat() * 0.6f));
                mc.level.addParticle(Angelic.GLOW[m.race()].get(), m.x(), m.y(), m.z(), d.x, d.y, d.z);
            }
            return;
        }
        if (!ClientConfig.VFX.get()) return;
        if (ACTIVE.size() > 80) ACTIVE.remove(0);
        ACTIVE.add(new E(m, mc.level.getGameTime()));
    }

    public static void clear() { ACTIVE.clear(); }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = e.getPartialTick();
        float now = mc.level.getGameTime() + pt;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        ACTIVE.removeIf(x -> now - x.start > x.m.ticks() + 1);
        float vo = ClientConfig.VFX_OPACITY.get().floatValue();
        for (E x : ACTIVE) {
            Net.Vfx m = x.m;
            double px = m.x(), py = m.y(), pz = m.z();
            if (m.follow() != 0) {
                Entity en = mc.level.getEntity(m.follow());
                if (en == null) continue;
                Vec3 ip = en.getPosition(pt);
                px = ip.x + m.x(); py = ip.y + m.y(); pz = ip.z + m.z();
            }
            double dx = px - cam.x, dy = py - cam.y, dz = pz - cam.z;
            if (dx * dx + dy * dy + dz * dz > 6400) continue;
            float age = now - x.start, f = Math.min(1f, age / Math.max(1, m.ticks()));
            float env = Math.max(0f, Math.min(Math.min(1f, f / 0.15f), Math.min(1f, (1 - f) / 0.3f)));
            float alpha = env * vo;
            if (alpha < 0.01f) continue;
            int col = m.race() == 0 ? 0xFFF1B0 : Race.values()[m.race()].color;
            ps.pushPose();
            ps.translate(dx, dy, dz);
            switch (m.kind()) {
                case Fx.V_DOME -> {
                    float radius = m.b() > 0 ? m.a() + (m.b() - m.a()) * f : m.a();
                    ps.mulPose(Axis.YP.rotationDegrees(age * 1.5f));
                    sphere(ps, buf.getBuffer(RenderType.entityTranslucentEmissive(LATTICE)), radius, col, alpha * 0.85f, age * 0.01f);
                }
                case Fx.V_SHOCK -> {
                    float r = m.a() * (1 - (1 - f) * (1 - f));
                    float a = (1 - f) * vo * Math.min(1f, f / 0.05f);
                    flat(ps, buf.getBuffer(RenderType.entityTranslucentEmissive(SHOCK)), r / 0.9f, col, a);
                }
                case Fx.V_RUNE -> {
                    ps.mulPose(Axis.YP.rotationDegrees(age * 2f));
                    flat(ps, buf.getBuffer(RenderType.entityTranslucentEmissive(RUNE)), m.a() / 0.93f, col, alpha);
                }
                case Fx.V_RING -> {
                    ps.mulPose(new Quaternionf().rotateTo(new Vector3f(0, 1, 0), new Vector3f(m.nx(), m.ny(), m.nz())));
                    ps.mulPose(Axis.YP.rotationDegrees(age * 3f));
                    flat(ps, buf.getBuffer(RenderType.entityTranslucentEmissive(RING)), m.a() / 0.93f * (0.9f + 0.1f * f), col, alpha);
                }
                case Fx.V_WHEEL -> {
                    float phi = m.nx() + age * m.b();
                    Vector3f n = new Vector3f((float) Math.cos(phi) * 0.9f, m.ny(), (float) Math.sin(phi) * 0.9f).normalize();
                    ps.mulPose(new Quaternionf().rotateTo(new Vector3f(0, 1, 0), n));
                    ps.mulPose(Axis.YP.rotationDegrees(age * 4f));
                    flat(ps, buf.getBuffer(RenderType.entityTranslucentEmissive(RING)), m.a() / 0.93f, col, alpha);
                }
                case Fx.V_PILLAR -> {
                    float h = m.b() * Math.min(1f, f / 0.25f);
                    tube(ps, buf.getBuffer(RenderType.entityTranslucentEmissive(COLUMN)), m.a(), m.a() * 0.7f, h, col, alpha, -age * 0.04f);
                }
                case Fx.V_BEAM -> {
                    ps.mulPose(new Quaternionf().rotateTo(new Vector3f(0, 1, 0), new Vector3f(m.nx(), m.ny(), m.nz())));
                    ps.mulPose(Axis.YP.rotationDegrees(age * 12f));
                    tube(ps, buf.getBuffer(RenderType.entityTranslucentEmissive(COLUMN)), m.a(), m.a(), m.b(), col, alpha, -age * 0.15f);
                }
                case Fx.V_EYE -> {
                    ps.mulPose(mc.gameRenderer.getMainCamera().rotation());
                    float blink = 0.5f + 0.5f * (float) Math.sin(age * 0.3);
                    quad(ps, buf.getBuffer(RenderType.entityTranslucentEmissive(EYE)), m.a(), col, alpha * (0.6f + 0.4f * blink), true);
                }
                default -> {}
            }
            ps.popPose();
        }
        buf.endBatch();
    }

    private static void v(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float w, int col, float a, float nx, float ny, float nz) {
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        vc.vertex(m, x, y, z).color((col >> 16 & 255) / 255f, (col >> 8 & 255) / 255f, (col & 255) / 255f, a)
                .uv(u, w).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(n, nx, ny, nz).endVertex();
    }

    /** Горизонтальный квадрат (в плоскости XZ). */
    private static void flat(PoseStack ps, VertexConsumer vc, float half, int col, float a) {
        PoseStack.Pose p = ps.last();
        v(vc, p, -half, 0, -half, 0, 0, col, a, 0, 1, 0);
        v(vc, p, -half, 0, half, 0, 1, col, a, 0, 1, 0);
        v(vc, p, half, 0, half, 1, 1, col, a, 0, 1, 0);
        v(vc, p, half, 0, -half, 1, 0, col, a, 0, 1, 0);
    }

    /** Квадрат в плоскости XY (для спрайта, повёрнутого к камере). */
    private static void quad(PoseStack ps, VertexConsumer vc, float half, int col, float a, boolean unused) {
        PoseStack.Pose p = ps.last();
        v(vc, p, -half, -half, 0, 0, 1, col, a, 0, 0, 1);
        v(vc, p, half, -half, 0, 1, 1, col, a, 0, 0, 1);
        v(vc, p, half, half, 0, 1, 0, col, a, 0, 0, 1);
        v(vc, p, -half, half, 0, 0, 0, col, a, 0, 0, 1);
    }

    private static void sphere(PoseStack ps, VertexConsumer vc, float R, int col, float a, float scroll) {
        PoseStack.Pose p = ps.last();
        int LAT = 10, LON = 18;
        for (int i = 0; i < LAT; i++) {
            float t0 = (float) Math.PI * i / LAT, t1 = (float) Math.PI * (i + 1) / LAT;
            for (int j = 0; j < LON; j++) {
                float p0 = (float) (Math.PI * 2 * j / LON), p1 = (float) (Math.PI * 2 * (j + 1) / LON);
                float u0 = j / (float) LON * 6 + scroll, u1 = (j + 1) / (float) LON * 6 + scroll, v0 = i / (float) LAT * 3, v1 = (i + 1) / (float) LAT * 3;
                vert(vc, p, R, t0, p0, u0, v0, col, a);
                vert(vc, p, R, t1, p0, u0, v1, col, a);
                vert(vc, p, R, t1, p1, u1, v1, col, a);
                vert(vc, p, R, t0, p1, u1, v0, col, a);
            }
        }
    }

    private static void vert(VertexConsumer vc, PoseStack.Pose p, float R, float t, float ph, float u, float w, int col, float a) {
        float nx = (float) (Math.sin(t) * Math.cos(ph)), ny = (float) Math.cos(t), nz = (float) (Math.sin(t) * Math.sin(ph));
        v(vc, p, nx * R, ny * R, nz * R, u, w, col, a, nx, ny, nz);
    }

    private static void tube(PoseStack ps, VertexConsumer vc, float r0, float r1, float h, int col, float a, float scroll) {
        if (h < 0.05f) return;
        PoseStack.Pose p = ps.last();
        int N = 14;
        for (int k = 0; k < N; k++) {
            float a0 = (float) (Math.PI * 2 * k / N), a1 = (float) (Math.PI * 2 * (k + 1) / N);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float u0 = k / (float) N * 2, u1 = (k + 1) / (float) N * 2, vb = scroll, vt = scroll + h * 0.35f;
            v(vc, p, c0 * r0, 0, s0 * r0, u0, vb, col, a, c0, 0, s0);
            v(vc, p, c0 * r1, h, s0 * r1, u0, vt, col, a * 0.6f, c0, 0, s0);
            v(vc, p, c1 * r1, h, s1 * r1, u1, vt, col, a * 0.6f, c1, 0, s1);
            v(vc, p, c1 * r0, 0, s1 * r0, u1, vb, col, a, c1, 0, s1);
        }
    }
}
