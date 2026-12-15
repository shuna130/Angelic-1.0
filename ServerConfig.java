package com.angelic;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

import java.util.List;

/** Правила разрушения блоков способностью «Кровавый поток». */
public final class ServerConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue BLOOD_BREAK;
    public static final ForgeConfigSpec.DoubleValue BLOOD_MAX_HARDNESS;
    public static final ForgeConfigSpec.IntValue BLOOD_MAX_BLOCKS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLOOD_FORBIDDEN;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        BLOOD_BREAK = b.comment("Разрешить Кровавому потоку разрушать блоки").define("bloodStreamBreaksBlocks", true);
        BLOOD_MAX_HARDNESS = b.comment("Максимальная твёрдость разрушаемого блока").defineInRange("bloodStreamMaxHardness", 10.0, 0.0, 100.0);
        BLOOD_MAX_BLOCKS = b.comment("Сколько блоков можно разрушить за одно применение").defineInRange("bloodStreamMaxBlocks", 12, 0, 40);
        BLOOD_FORBIDDEN = b.comment("Блоки, которые нельзя разрушать").defineList("bloodStreamForbiddenBlocks",
                List.of("minecraft:spawner", "minecraft:obsidian", "minecraft:crying_obsidian", "minecraft:reinforced_deepslate", "minecraft:bedrock"), o -> o instanceof String);
        SPEC = b.build();
    }

    public static void register() { ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC); }
}
