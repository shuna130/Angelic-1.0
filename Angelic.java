package com.angelic;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Angelic.ID)
public class Angelic {
    public static final String ID = "angelic";
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);

    @SuppressWarnings("unchecked")
    public static final RegistryObject<SimpleParticleType>[] GLOW = new RegistryObject[32];
    @SuppressWarnings("unchecked")
    public static final RegistryObject<SimpleParticleType>[] FLASH = new RegistryObject[32];
    @SuppressWarnings("unchecked")
    public static final RegistryObject<SoundEvent>[][] VOICE = new RegistryObject[32][4];
    public static final RegistryObject<SoundEvent> UI_BUY, UI_UP;

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ID, name)));
    }

    static {
        String[] kinds = {"cast", "hit", "charge", "ult"};
        for (int i = 0; i < 32; i++) {
            GLOW[i] = PARTICLES.register("glow_" + i, () -> new SimpleParticleType(false));
            FLASH[i] = PARTICLES.register("flash_" + i, () -> new SimpleParticleType(false));
            for (int k = 0; k < 4; k++) VOICE[i][k] = sound("r" + i + "_" + kinds[k]);
        }
        UI_BUY = sound("ui_buy");
        UI_UP = sound("ui_up");
    }

    public static final RegistryObject<Item> ESSENCE = ITEMS.register("golden_essence", EssenceItem::new);
    public static final RegistryObject<Item> HEART = ITEMS.register("demon_heart", DemonHeartItem::new);
    public static final RegistryObject<Item> SEAL = ITEMS.register("undead_seal", () -> new RaceItem(2, true));
    public static final RegistryObject<Item> SPIRIT = ITEMS.register("spirit_bottle", () -> new RaceItem(3, false));
    public static final RegistryObject<Item> PURIFIER = ITEMS.register("race_purifier", PurifierItem::new);
    public static final RegistryObject<Item> LUCK = ITEMS.register("heavenly_luck", LuckItem::new);

    public Angelic() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        PARTICLES.register(bus);
        SOUNDS.register(bus);
        bus.addListener(this::tabs);
        Net.init();
        ClientConfig.register();
        MinecraftForge.EVENT_BUS.register(Extra.class);
        ServerConfig.register();
        MinecraftForge.EVENT_BUS.register(ServerEvents.class);
    }

    private void tabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            e.accept(ESSENCE.get());
            e.accept(HEART.get());
            e.accept(SEAL.get());
            e.accept(SPIRIT.get());
            e.accept(PURIFIER.get());
            e.accept(LUCK.get());
        }
    }

    static class EssenceItem extends Item {
        EssenceItem() { super(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer sp) {
                if (ServerEvents.isLocked(sp)) return InteractionResultHolder.fail(stack);
                ServerEvents.roll(sp, 0);
                if (!sp.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    static class DemonHeartItem extends Item {
        DemonHeartItem() { super(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer sp) {
                if (ServerEvents.isLocked(sp)) return InteractionResultHolder.fail(stack);
                ServerEvents.roll(sp, 1);
                if (!sp.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    /** Предметы получения рас нежити и духов: запускают рулетку своей стороны. */
    static class RaceItem extends Item {
        final int group;

        RaceItem(int group, boolean fire) { super(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)); this.group = group; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer sp) {
                if (ServerEvents.isLocked(sp)) return InteractionResultHolder.fail(stack);
                ServerEvents.roll(sp, group);
                if (!sp.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    static class PurifierItem extends Item {
        PurifierItem() { super(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer sp) {
                if (PlayerData.race(sp) < 0 || ServerEvents.isLocked(sp)) return InteractionResultHolder.fail(stack);
                ServerEvents.setRace(sp, -1);
                sp.displayClientMessage(Component.translatable("msg.angelic.purified"), true);
                if (!sp.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }

    static class LuckItem extends Item {
        LuckItem() { super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)); }

        @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.DRINK; }
        @Override public int getUseDuration(ItemStack s) { return 32; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(player.getItemInHand(hand));
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
            if (user instanceof ServerPlayer sp) {
                // Время задаётся заново, бонус не суммируется
                PlayerData.root(sp).putLong("luck", sp.level().getGameTime() + 200);
                sp.displayClientMessage(Component.translatable("msg.angelic.luck"), true);
                if (!sp.getAbilities().instabuild) stack.shrink(1);
            }
            return stack;
        }
    }
}
