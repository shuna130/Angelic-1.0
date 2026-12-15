package com.angelic;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

public final class ClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue HUD, HUD_CARD, HUD_BAR, HUD_ALLIES, HUD_CHARGE, HUD_DASH, ANNOUNCE, EFFECTS, VFX, FLASH,
            WINGS_SELF, WINGS_OTHERS, HALO_SELF, HALO_OTHERS, AMBIENT;
    public static final ForgeConfigSpec.BooleanValue DEMON_STYLE;
    public static final ForgeConfigSpec.IntValue PARTICLES;
    public static final ForgeConfigSpec.DoubleValue UI_SCALE;
    public static final ForgeConfigSpec.DoubleValue OPACITY, VFX_OPACITY;
    public static final float[] DENSITY = {0f, 0.2f, 0.4f, 0.65f, 1f};

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        HUD = b.define("hud", true);
        HUD_CARD = b.define("hudCard", true);
        HUD_BAR = b.define("hudAbilityBar", true);
        HUD_ALLIES = b.define("hudAllies", true);
        HUD_CHARGE = b.define("hudChargeBar", true);
        HUD_DASH = b.define("hudDash", true);
        ANNOUNCE = b.define("raceAnimation", true);
        EFFECTS = b.define("particles", true);
        VFX = b.define("volumetricEffects", true);
        FLASH = b.define("ultimateFlash", true);
        WINGS_SELF = b.define("wingsSelf", true);
        WINGS_OTHERS = b.define("wingsOthers", true);
        HALO_SELF = b.define("haloSelf", true);
        HALO_OTHERS = b.define("haloOthers", true);
        AMBIENT = b.define("ambientParticles", true);
        DEMON_STYLE = b.comment("true: демонический вид частиц демонов, false: обычный").define("demonParticleStyle", true);
        PARTICLES = b.comment("0 выкл, 1 минимум, 2 мало, 3 средне, 4 много").defineInRange("particleAmount", 3, 0, 4);
        OPACITY = b.defineInRange("particleBrightness", 0.5, 0.1, 1.0);
        VFX_OPACITY = b.defineInRange("volumetricOpacity", 0.6, 0.1, 1.0);
        UI_SCALE = b.comment("Размер интерфейса мода (меню, HUD)").defineInRange("uiScale", 1.0, 0.5, 2.0);
        SPEC = b.build();
    }

    public static float density() { return DENSITY[PARTICLES.get()]; }

    public static void register() { ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SPEC); }
}
