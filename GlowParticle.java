package com.angelic.client;

import com.angelic.ClientConfig;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.particles.SimpleParticleType;

/** Светящаяся частица с аддитивным смешиванием. */
public class GlowParticle extends TextureSheetParticle {
    /** Аддитивный режим: частицы складываются со светом и выглядят светящимися. */
    public static final ParticleRenderType ADDITIVE = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder b, TextureManager tm) {
            RenderSystem.depthMask(false);
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator t) {
            t.end();
            RenderSystem.defaultBlendFunc();
            RenderSystem.depthMask(true);
        }

        @Override public String toString() { return "ANGELIC_ADDITIVE"; }
    };

    private final float baseAlpha, baseSize, spin;
    private final boolean flash;
    private boolean fire;

    protected GlowParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, int color, boolean flash) {
        super(level, x, y, z);
        this.flash = flash;
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
        this.hasPhysics = false;
        this.gravity = 0;
        this.friction = 0.9f;
        float o = ClientConfig.EFFECTS.get() ? ClientConfig.OPACITY.get().floatValue() : 0f;
        if (flash) {
            this.lifetime = 7 + random.nextInt(4);
            this.baseSize = 0.55f + random.nextFloat() * 0.35f;
            this.baseAlpha = o * 0.8f;
            this.xd = this.yd = this.zd = 0;
        } else {
            this.lifetime = 20 + random.nextInt(14);
            this.baseSize = 0.16f + random.nextFloat() * 0.16f;
            this.baseAlpha = o;
        }
        this.spin = (random.nextFloat() - 0.5f) * 0.2f;
        this.roll = random.nextFloat() * 6.28f;
        this.oRoll = roll;
        this.quadSize = baseSize;
        // чуть осветляем цвет к белому, чтобы центр светился
        float r = (color >> 16 & 255) / 255f, g = (color >> 8 & 255) / 255f, b = (color & 255) / 255f;
        setColor(r + (1 - r) * 0.08f, g + (1 - g) * 0.08f, b + (1 - b) * 0.08f);
        this.alpha = baseAlpha;
    }

    @Override
    public void tick() {
        super.tick();
        oRoll = roll;
        roll += spin;
        float f = age / (float) lifetime;
        alpha = baseAlpha * Math.min(1f, (1f - f) * 1.8f);
        quadSize = flash ? baseSize * (0.5f + 0.9f * f) : baseSize * (fire ? 0.35f + 0.65f * (1f - f) : 0.55f + 0.45f * (1f - f));
    }

    /** Огненные текстуры поднимаются вверх и быстро гаснут. */
    @Override
    public void setSprite(TextureAtlasSprite s) {
        super.setSprite(s);
        if (s.contents().name().getPath().startsWith("fire")) {
            fire = true;
            this.yd += 0.03;
            this.friction = 0.95f;
        }
    }

    @Override public int getLightColor(float partialTick) { return 0xF000F0; }
    @Override public ParticleRenderType getRenderType() { return ADDITIVE; }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        /** Сколько дополнительных (демонических) текстур идёт после 7 обычных; порядок совпадает с gen_assets.py. */
        private static final int[] EXTRA = {4, 3, 6, 4, 3, 4, 3, 5};
        private final SpriteSet sprites;
        private final int color, race;
        private final boolean flash;

        public Provider(SpriteSet sprites, int color, boolean flash, int race) {
            this.sprites = sprites;
            this.color = color;
            this.flash = flash;
            this.race = race;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            float density = ClientConfig.density();
            if (density <= 0f || (density < 1f && level.random.nextFloat() > (flash ? Math.min(1f, density + 0.15f) : density))) return null;
            GlowParticle p = new GlowParticle(level, x, y, z, dx, dy, dz, color, flash);
            if (flash || race < 8 || race >= 16) p.pickSprite(sprites);
            else {
                int total = 7 + EXTRA[race - 8];
                int idx = ClientConfig.DEMON_STYLE.get() ? level.random.nextInt(total) : level.random.nextInt(7);
                p.setSprite(sprites.get(idx, total - 1));
            }
            return p;
        }
    }
}
