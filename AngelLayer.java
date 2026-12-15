package com.angelic.client;

import com.angelic.Angelic;
import com.angelic.ClientConfig;
import com.angelic.Net;
import com.angelic.Race;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Объёмные крылья из отдельных граненых перьев в три слоя и нимбы с кольцами. */
public class AngelLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation FEATHER = new ResourceLocation(Angelic.ID, "textures/entity/feather.png");
    private static final ResourceLocation FLAME = new ResourceLocation(Angelic.ID, "textures/entity/flame.png");
    private static final ResourceLocation WHITE = new ResourceLocation(Angelic.ID, "textures/entity/white.png");
    private static final int FULL = 0xF000F0;
    private static final int[] MAIN = {0xF4F4F8, 0xCFE9FF, 0xD9CCFF, 0x4A3F5C, 0x2A141A, 0xFFB066, 0xFFFFFF, 0xF5F0FF,
            0x3A0F0F, 0x1A1426, 0x4A1A08, 0x1F3A33, 0x1A0F33, 0x4A0A14, 0x5A4824, 0x3A0A0A,
            0x808080, 0x808080, 0x808080, 0x808080, 0x808080, 0x808080, 0x808080, 0x808080,
            0xE8F6FF, 0x6FE09A, 0x5AA0FF, 0x8A6A40, 0xFFA040, 0xFFF080, 0xD8F4FF, 0xC090FF};
    private static final int[] ACC = {0xFFE9A0, 0x65CFFF, 0xA78BFA, 0xB56BFF, 0xE34B55, 0xFF7A1F, 0xFFD75E, 0xFFE6A0,
            0xE0302A, 0x8A6BE0, 0xFF6A1F, 0x3FE0B0, 0xA24BFF, 0xC4122E, 0xD9A441, 0xFF3B3B,
            0x808080, 0x808080, 0x808080, 0x808080, 0x808080, 0x808080, 0x808080, 0x808080,
            0xBFE9FF, 0x3FD97A, 0x3A8DFF, 0xA8814F, 0xFF7A2A, 0xFFE04A, 0xA8E6FF, 0xB070FF};
    private static final float[] SCALE = {0.85f, 0.95f, 1.0f, 1.05f, 1.1f, 1.0f, 1.45f, 1.35f,
            0.9f, 0.9f, 0.95f, 0.9f, 1.0f, 1.0f, 1.2f, 1.3f,
            1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f,
            0.42f, 0.42f, 0.42f, 0.4f, 0.44f, 0.42f, 0.44f, 0.44f};
    private static final int[] PAIRS = {1, 1, 2, 1, 1, 3, 2, 3, 1, 1, 1, 1, 1, 1, 1, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1};
    private static final float[][] ARM = {{0f, 0f}, {0.32f, -0.38f}, {0.72f, -0.5f}, {1.08f, -0.3f}};

    public AngelLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
                       float limbAmount, float partial, float age, float headYaw, float headPitch) {
        Net.Visual v = ClientState.VISUALS.get(player.getUUID());
        if (v == null || v.race() < 0 || player.isInvisible()) return;
        Minecraft mc = Minecraft.getInstance();
        boolean self = player == mc.player;
        if (self && ClientState.rouletteActive()) return;
        float now = player.level().getGameTime() + partial;
        float pulse = ClientState.pulseEnv(player.getUUID(), now);
        double dist = mc.player == null ? 0 : mc.player.distanceToSqr(player);
        boolean showWings = v.race() < 8 ? v.wings() : v.race() < 16 ? (v.flight() && v.wings()) : v.race() >= 24 && v.halo();
        if (showWings && (self ? ClientConfig.WINGS_SELF.get() : ClientConfig.WINGS_OTHERS.get())) wings(ps, buffers, light, v.race(), player, age, limbAmount, pulse, dist);
        if (v.halo() && (self ? ClientConfig.HALO_SELF.get() : ClientConfig.HALO_OTHERS.get())) {
            if (v.race() >= 8 && v.race() < 16) horns(ps, buffers, light, v.race(), age, pulse);
            else if (v.race() < 8) halo(ps, buffers, v.race(), age, pulse);
        }
    }

    private static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    private void wings(PoseStack ps, MultiBufferSource buffers, int light, int race, AbstractClientPlayer player, float age, float move, float pulse, double dist) {
        int rows = dist > 900 ? 2 : 3, count = dist > 900 ? 7 : 12;
        boolean glowPass = dist < 1600;
        boolean air = !player.onGround();
        float spread = 0.45f + 0.1f * (float) Math.sin(age * 0.06) + Math.min(1f, move) * 0.18f;
        float flap = (float) Math.sin(age * 0.06) * 3f;
        if (air) { spread = 0.8f + 0.1f * (float) Math.sin(age * 0.4); flap = (float) Math.sin(age * 0.4) * 14f; }
        if (player.isCrouching()) spread = 0.15f;
        spread += pulse * 0.5f;
        flap += pulse * 22f * (float) Math.sin(age * 0.8);
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(FEATHER));
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(FEATHER));
        boolean glows = race >= 2;
        float glowA = (glows ? 0.28f : 0.12f) + pulse * 0.6f;

        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        ps.translate(0, 0.02, 0.12);
        for (int pair = 0; pair < PAIRS[race]; pair++) {
            float sc = SCALE[race] * (1f - pair * 0.16f);
            for (int side = -1; side <= 1; side += 2) {
                ps.pushPose();
                ps.translate(side * 0.1, pair * 0.12, pair * 0.035);
                ps.mulPose(Axis.YP.rotationDegrees(-side * (8 + spread * 52 + pair * 7)));
                ps.mulPose(Axis.ZP.rotationDegrees(-side * (flap + 6 - pair * 16)));
                for (int row = 0; row < rows; row++) {
                    float rowLen = row == 0 ? 1f : row == 1 ? 0.66f : 0.4f, rowW = row == 0 ? 0.2f : row == 1 ? 0.18f : 0.16f;
                    int col = row == 0 ? mix(MAIN[race], ACC[race], 0.22f) : row == 1 ? MAIN[race] : mix(MAIN[race], 0xFFFFFF, 0.18f);
                    for (int i = 0; i < count; i++) {
                        float u = i / (float) (count - 1);
                        float[] pt = armPoint(u);
                        float th = 8 + 62 * u + (float) Math.sin(age * 0.1 + u * 3) * 2.5f * (1 + pulse * 2);
                        float len = sc * (0.45f + 0.62f * (float) Math.sin(Math.min(1f, u * 1.05f) * Math.PI * 0.5 + 0.15)) * rowLen;
                        float x = side * pt[0] * sc, y = pt[1] * sc, z = row * 0.02f + i * 0.0015f;
                        feather(ps, solid, x, y, z, -side * th, len, rowW * sc, col, 1f, light);
                        if (row == 0 && glowPass) feather(ps, glow, x, y, z - 0.012f, -side * th, len * 1.04f, rowW * sc * 1.15f, ACC[race], glowA, FULL);
                    }
                }
                if (race == 6 || race == 5) flames(ps, buffers, race, sc, side, age, pulse);
                ps.popPose();
            }
        }
        ps.popPose();
    }

    private static float[] armPoint(float u) {
        float f = u * 3;
        int seg = Math.min(2, (int) f);
        f -= seg;
        return new float[]{ARM[seg][0] + (ARM[seg + 1][0] - ARM[seg][0]) * f, ARM[seg][1] + (ARM[seg + 1][1] - ARM[seg][1]) * f};
    }

    /** Динамическое золотое пламя вдоль верхней кромки крыла. */
    private void flames(PoseStack ps, MultiBufferSource buffers, int race, float sc, int side, float age, float pulse) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(FLAME));
        int col = race == 6 ? 0xFFC93C : 0xFF6A1F;
        for (int i = 0; i < 14; i++) {
            float[] pt = armPoint(i / 13f);
            float f = 0.85f + 0.4f * (float) Math.sin(age * 0.7 + i * 1.7), s = (race == 6 ? 0.3f : 0.2f) * sc * f * (1 + pulse);
            ps.pushPose();
            ps.translate(side * pt[0] * sc, pt[1] * sc - s * 0.45f, -0.02f);
            quad(ps, vc, -s * 0.5f, -s, s * 0.5f, s * 0.4f, col, 0.75f + pulse * 0.25f, FULL);
            ps.mulPose(Axis.YP.rotationDegrees(90));
            quad(ps, vc, -s * 0.5f, -s, s * 0.5f, s * 0.4f, col, 0.65f + pulse * 0.25f, FULL);
            ps.popPose();
        }
    }

    /** Перо: граненая лопасть с гребнем, смотрит вниз по оси Y. */
    private void feather(PoseStack ps, VertexConsumer vc, float x, float y, float z, float rot, float len, float w, int rgb, float a, int light) {
        ps.pushPose();
        ps.translate(x, y, z);
        ps.mulPose(Axis.ZP.rotationDegrees(rot));
        PoseStack.Pose pose = ps.last();
        float h = len * 0.07f;
        float[] B = {0, 0, 0}, L = {-w / 2, len * 0.4f, 0}, R = {w / 2, len * 0.4f, 0}, M = {0, len * 0.4f, h}, T = {0, len, 0};
        tri(pose, vc, B, L, M, 0.5f, 0.02f, 0.05f, 0.4f, 0.5f, 0.4f, rgb, a, light);
        tri(pose, vc, L, T, M, 0.05f, 0.4f, 0.5f, 0.98f, 0.5f, 0.4f, rgb, a, light);
        tri(pose, vc, B, M, R, 0.5f, 0.02f, 0.5f, 0.4f, 0.95f, 0.4f, rgb, a, light);
        tri(pose, vc, M, T, R, 0.5f, 0.4f, 0.5f, 0.98f, 0.95f, 0.4f, rgb, a, light);
        ps.popPose();
    }

    private void tri(PoseStack.Pose pose, VertexConsumer vc, float[] p1, float[] p2, float[] p3, float u1, float v1, float u2, float v2, float u3, float v3, int c, float a, int light) {
        float ax = p2[0] - p1[0], ay = p2[1] - p1[1], az = p2[2] - p1[2], bx = p3[0] - p1[0], by = p3[1] - p1[1], bz = p3[2] - p1[2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-6f) return;
        nx /= l; ny /= l; nz /= l;
        if (nz < 0) { nx = -nx; ny = -ny; nz = -nz; }
        put(pose, vc, p1, u1, v1, c, a, light, nx, ny, nz);
        put(pose, vc, p2, u2, v2, c, a, light, nx, ny, nz);
        put(pose, vc, p3, u3, v3, c, a, light, nx, ny, nz);
        put(pose, vc, p3, u3, v3, c, a, light, nx, ny, nz);
    }

    private void put(PoseStack.Pose pose, VertexConsumer vc, float[] p, float u, float v, int c, float a, int light, float nx, float ny, float nz) {
        vc.vertex(pose.pose(), p[0], p[1], p[2]).color((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, a)
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), nx, ny, nz).endVertex();
    }

    private void halo(PoseStack ps, MultiBufferSource buffers, int race, float age, float pulse) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        int color = race == 0 ? 0xFFE27A : race == 1 ? 0xFFD75E : Race.values()[race].color;
        ps.pushPose();
        getParentModel().head.translateAndRotate(ps);
        ps.translate(0, -0.74 + Math.sin(age * 0.07) * 0.025, 0);
        ps.mulPose(Axis.YP.rotationDegrees(age * 1.2f));
        ring(ps, vc, 0.3f, color, race == 4);
        if (race == 1) for (int i = 0; i < 6; i++) spike(ps, vc, i * 60, 0.37f, 0.06f, 0xBFE8FF);
        if (race == 2 || race == 7) {
            ps.pushPose();
            ps.mulPose(Axis.XP.rotationDegrees((float) Math.sin(age * 0.04) * 25));
            ring(ps, vc, 0.4f, color, false);
            for (int i = 0; i < 4; i++) spike(ps, vc, i * 90, 0.4f, 0.07f, 0x7FE9FF);
            ps.popPose();
        }
        if (race == 3) for (int i = 0; i < 5; i++) spike(ps, vc, i * 72, 0.3f, 0.09f, 0x2A2035);
        if (race == 5) for (int i = 0; i < 6; i++) spike(ps, vc, i * 60, 0.4f, 0.14f + pulse * 0.1f, 0xFF7A1F);
        if (race >= 6) {
            ring(ps, vc, 0.43f, 0xFFF3C4, false);
            ring(ps, vc, 0.19f, 0xFFD75E, false);
        }
        ps.popPose();
    }

    private void ring(PoseStack ps, VertexConsumer vc, float radius, int color, boolean broken) {
        int n = 24;
        float half = (float) (radius * Math.PI / n) * 1.05f;
        for (int i = 0; i < n; i++) {
            if (broken && (i % 11 == 0 || i % 11 == 1)) continue;
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(i * 360f / n));
            ps.translate(0, 0, radius);
            quad(ps, vc, -half, -0.018f, half, 0.018f, color, 0.9f, FULL);
            ps.mulPose(Axis.XP.rotationDegrees(90));
            quad(ps, vc, -half, -0.022f, half, 0.022f, color, 0.9f, FULL);
            ps.popPose();
        }
    }

    private void spike(PoseStack ps, VertexConsumer vc, float angle, float radius, float size, int color) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(angle));
        ps.translate(0, 0, radius);
        ps.mulPose(Axis.ZP.rotationDegrees(45));
        quad(ps, vc, -size / 2, -size / 2, size / 2, size / 2, color, 0.85f, FULL);
        ps.popPose();
    }

    private void quad(PoseStack ps, VertexConsumer vc, float x0, float y0, float x1, float y1, int color, float a, int light) {
        PoseStack.Pose pose = ps.last();
        vertex(pose, vc, x0, y0, 0, 0, color, a, light);
        vertex(pose, vc, x0, y1, 0, 1, color, a, light);
        vertex(pose, vc, x1, y1, 1, 1, color, a, light);
        vertex(pose, vc, x1, y0, 1, 0, color, a, light);
    }

    private void vertex(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float u, float v, int c, float a, int light) {
        vc.vertex(pose.pose(), x, y, 0).color((c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, a)
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 0, 1).endVertex();
    }

    // ---------- Демонические рога: у каждой расы своя форма, длина, изгиб и свечение ----------
    // пары, длина, радиус основания, секции, направление (x, y, z), крен, наклон вперёд, скручивание
    private static final float[][] HS = {
            {1, 0.42f, 0.05f, 6, 0.5f, -0.85f, -0.1f, -0.12f, 0.06f, 0f},
            {2, 0.7f, 0.035f, 8, 0.35f, -0.5f, 0.8f, -0.04f, -0.02f, 0f},
            {1, 0.55f, 0.075f, 6, 0.6f, -0.8f, -0.2f, -0.15f, 0.05f, 0f},
            {3, 0.38f, 0.04f, 5, 0.4f, -0.9f, 0.0f, -0.1f, 0.08f, 0f},
            {1, 0.6f, 0.06f, 9, 0.5f, -0.8f, -0.1f, -0.3f, 0.2f, 0.5f},
            {1, 0.7f, 0.05f, 8, 0.4f, -0.9f, 0.0f, -0.1f, 0.22f, 0f},
            {1, 0.95f, 0.085f, 10, 0.95f, -0.15f, -0.05f, 0.34f, 0.12f, 0f},
            {2, 0.8f, 0.07f, 8, 0.45f, -0.9f, -0.1f, -0.1f, 0.1f, 0.15f}};
    private static final int[] H_BODY = {0x2A0A0A, 0x15101F, 0x3A0F05, 0x1A2A26, 0x120A24, 0x3A0A12, 0x4A3A1C, 0x2A0A12};
    private static final int[] H_GLOW = {0xE0302A, 0x8A6BE0, 0xFF6A1F, 0x3FE0B0, 0xA24BFF, 0xC4122E, 0xD9A441, 0xFF3B3B};

    private void horns(PoseStack ps, MultiBufferSource buffers, int light, int race, float age, float pulse) {
        int k = race - 8;
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        float[] sp = HS[k];
        float ga = 0.3f + pulse * 0.4f + 0.08f * (float) Math.sin(age * 0.1f);
        ps.pushPose();
        getParentModel().head.translateAndRotate(ps);
        for (int pair = 0; pair < (int) sp[0]; pair++) {
            float sc = 1f - pair * 0.32f;
            for (int side = -1; side <= 1; side += 2)
                horn(ps, solid, glow, light, side, new float[]{0.2f - pair * 0.05f, -0.47f, -0.06f + pair * 0.12f}, new float[]{sp[4] + pair * 0.22f, sp[5], sp[6] + pair * 0.3f},
                        sp[1] * sc, sp[2] * sc, (int) sp[3], sp[7], sp[8], sp[9], H_BODY[k], H_GLOW[k], ga);
        }
        if (race == 15) {
            for (int i = -1; i <= 1; i++)
                horn(ps, solid, glow, light, 1, new float[]{i * 0.1f, -0.5f, -0.14f}, new float[]{0f, -1f, -0.25f}, 0.3f, 0.035f, 5, 0f, 0.05f, 0f, H_BODY[k], H_GLOW[k], ga);
            ps.pushPose();
            ps.translate(0, -0.92f, 0);
            ps.mulPose(Axis.YP.rotationDegrees(age * 1.5f));
            ring(ps, glow, 0.36f, H_GLOW[k], true);
            ps.popPose();
        }
        if (race == 14) {
            ps.pushPose();
            ps.translate(0, -0.95f, 0);
            ps.mulPose(Axis.YP.rotationDegrees(-age * 1.2f));
            ring(ps, glow, 0.34f, H_GLOW[k], false);
            ps.popPose();
        }
        if (race == 12) {
            float y = -0.8f + (float) Math.sin(age * 0.08f) * 0.03f;
            ps.pushPose();
            ps.translate(0, y, -0.02f);
            quad(ps, glow, -0.07f, -0.07f, 0.07f, 0.07f, H_GLOW[k], 0.9f, FULL);
            ps.mulPose(Axis.YP.rotationDegrees(90));
            quad(ps, glow, -0.07f, -0.07f, 0.07f, 0.07f, H_GLOW[k], 0.9f, FULL);
            ps.popPose();
        }
        ps.popPose();
    }

    private static float[] norm(float[] v) {
        float l = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return l < 1e-6f ? new float[]{0, -1, 0} : new float[]{v[0] / l, v[1] / l, v[2] / l};
    }

    private static float[] cross(float[] a, float[] b) {
        return new float[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static float[] rotZ(float[] d, float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return new float[]{d[0] * c - d[1] * s, d[0] * s + d[1] * c, d[2]};
    }

    private static float[] rotX(float[] d, float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        return new float[]{d[0], d[1] * c - d[2] * s, d[1] * s + d[2] * c};
    }

    private static float[][] ringPts(float[] p, float[] d, float r, float tw) {
        float[] ref = Math.abs(d[2]) < 0.9f ? new float[]{0, 0, 1} : new float[]{1, 0, 0};
        float[] u = norm(cross(d, ref)), v = norm(cross(d, u));
        float[][] out = new float[4][];
        for (int k = 0; k < 4; k++) {
            float a = tw + k * (float) Math.PI / 2, ca = (float) Math.cos(a) * r, sa = (float) Math.sin(a) * r;
            out[k] = new float[]{p[0] + u[0] * ca + v[0] * sa, p[1] + u[1] * ca + v[1] * sa, p[2] + u[2] * ca + v[2] * sa};
        }
        return out;
    }

    /** Рог строится из сужающихся четырёхгранных секций вдоль изогнутой линии. */
    private void horn(PoseStack ps, VertexConsumer solid, VertexConsumer glow, int light, int side, float[] pos, float[] dir, float len, float r0, int segs,
                      float roll, float pitch, float twist, int body, int gcol, float ga) {
        PoseStack.Pose pose = ps.last();
        float[] d = norm(dir), p = pos.clone();
        float seg = len / segs;
        float[][] ring0 = ringPts(p, d, r0, 0);
        for (int i = 1; i <= segs; i++) {
            d = norm(rotX(rotZ(d, roll), pitch));
            p = new float[]{p[0] + d[0] * seg, p[1] + d[1] * seg, p[2] + d[2] * seg};
            float t = i / (float) segs;
            float[][] ring1 = ringPts(p, d, r0 * (1f - t * 0.88f), twist * i);
            int col = mix(body, gcol, t * t * 0.45f);
            for (int k = 0; k < 4; k++) {
                int k2 = (k + 1) % 4;
                face(pose, solid, side, ring0[k], ring0[k2], ring1[k2], ring1[k], col, 1f, light);
                face(pose, glow, side, ring0[k], ring0[k2], ring1[k2], ring1[k], gcol, ga * (0.3f + t), FULL);
            }
            ring0 = ring1;
        }
        float[] tip = {p[0] + d[0] * seg * 0.7f, p[1] + d[1] * seg * 0.7f, p[2] + d[2] * seg * 0.7f};
        for (int k = 0; k < 4; k++) {
            int k2 = (k + 1) % 4;
            face(pose, solid, side, ring0[k], ring0[k2], tip, tip, mix(body, gcol, 0.5f), 1f, light);
            face(pose, glow, side, ring0[k], ring0[k2], tip, tip, gcol, ga * 1.3f, FULL);
        }
    }

    private void face(PoseStack.Pose pose, VertexConsumer vc, int side, float[] a, float[] b, float[] c, float[] d, int col, float alpha, int light) {
        float[] A = {a[0] * side, a[1], a[2]}, B = {b[0] * side, b[1], b[2]}, C = {c[0] * side, c[1], c[2]}, D = {d[0] * side, d[1], d[2]};
        float[] n = norm(cross(new float[]{B[0] - A[0], B[1] - A[1], B[2] - A[2]}, new float[]{C[0] - A[0], C[1] - A[1], C[2] - A[2]}));
        put(pose, vc, A, 0, 0, col, alpha, light, n[0], n[1], n[2]);
        put(pose, vc, B, 0, 0, col, alpha, light, n[0], n[1], n[2]);
        put(pose, vc, C, 0, 0, col, alpha, light, n[0], n[1], n[2]);
        put(pose, vc, D, 0, 0, col, alpha, light, n[0], n[1], n[2]);
    }
}
