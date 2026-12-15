package com.angelic;

import com.angelic.client.ClientState;
import com.angelic.client.VfxRender;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.UUID;
import java.util.function.Supplier;

public final class Net {
    public static final int CAST = 0, CHARGE_START = 1, CHARGE_STOP = 2, BUY = 3, UPGRADE = 4, STAT = 5,
            RESET = 6, EXCHANGE = 7, WINGS = 8, HALO = 9, DASH = 10, FLIGHT = 11;

    private static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Angelic.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Action(int type, int arg) {}
    public record Sync(CompoundTag tag) {}
    public record Visual(UUID id, int race, boolean wings, boolean halo, boolean flight) {}
    public record Announce(int race) {}
    public record Cast(UUID id, int race, int kind) {}
    public record Vfx(int kind, int race, double x, double y, double z, float a, float b, float nx, float ny, float nz, int ticks, int follow) {}

    public static void init() {
        CH.registerMessage(0, Action.class,
                (m, b) -> { b.writeVarInt(m.type()); b.writeVarInt(m.arg()); },
                b -> new Action(b.readVarInt(), b.readVarInt()), Net::action);
        CH.registerMessage(1, Sync.class, (m, b) -> b.writeNbt(m.tag()), b -> new Sync(b.readNbt()),
                (m, s) -> client(s, () -> ClientState.data = m.tag()));
        CH.registerMessage(2, Visual.class,
                (m, b) -> { b.writeUUID(m.id()); b.writeVarInt(m.race() + 1); b.writeBoolean(m.wings()); b.writeBoolean(m.halo()); b.writeBoolean(m.flight()); },
                (FriendlyByteBuf b) -> new Visual(b.readUUID(), b.readVarInt() - 1, b.readBoolean(), b.readBoolean(), b.readBoolean()),
                (m, s) -> client(s, () -> ClientState.VISUALS.put(m.id(), m)));
        CH.registerMessage(3, Announce.class, (m, b) -> b.writeVarInt(m.race()), b -> new Announce(b.readVarInt()),
                (m, s) -> client(s, () -> ClientState.announce(m.race())));
        CH.registerMessage(4, Cast.class, (m, b) -> { b.writeUUID(m.id()); b.writeVarInt(m.race()); b.writeVarInt(m.kind()); },
                b -> new Cast(b.readUUID(), b.readVarInt(), b.readVarInt()),
                (m, s) -> client(s, () -> ClientState.onCast(m.id(), m.race(), m.kind())));
        CH.registerMessage(5, Vfx.class,
                (m, b) -> { b.writeVarInt(m.kind()); b.writeVarInt(m.race()); b.writeDouble(m.x()); b.writeDouble(m.y()); b.writeDouble(m.z());
                    b.writeFloat(m.a()); b.writeFloat(m.b()); b.writeFloat(m.nx()); b.writeFloat(m.ny()); b.writeFloat(m.nz()); b.writeVarInt(m.ticks()); b.writeVarInt(m.follow()); },
                (FriendlyByteBuf b) -> new Vfx(b.readVarInt(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(),
                        b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readVarInt(), b.readVarInt()),
                (m, s) -> client(s, () -> VfxRender.add(m)));
    }

    private static void client(Supplier<NetworkEvent.Context> s, Runnable r) {
        s.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> r::run));
        s.get().setPacketHandled(true);
    }

    private static void action(Action m, Supplier<NetworkEvent.Context> s) {
        s.get().enqueueWork(() -> {
            ServerPlayer p = s.get().getSender();
            if (p == null) return;
            CompoundTag root = PlayerData.root(p);
            switch (m.type()) {
                case CAST -> { if (m.arg() < 6) Abilities.cast(p, m.arg()); }
                case CHARGE_START -> ServerEvents.startCharge(p);
                case CHARGE_STOP -> ServerEvents.stopCharge(p);
                case BUY -> PlayerData.buy(p, m.arg());
                case UPGRADE -> PlayerData.upgrade(p, m.arg());
                case STAT -> PlayerData.stat(p, m.arg());
                case RESET -> PlayerData.reset(p);
                case EXCHANGE -> PlayerData.exchange(p);
                case WINGS -> { root.putBoolean("wings", !root.getBoolean("wings")); visual(p); }
                case DASH -> ServerEvents.dash(p, m.arg());
                case FLIGHT -> Extra.flightKey(p);
                case HALO -> { root.putBoolean("halo", !root.getBoolean("halo")); visual(p); }
                default -> {}
            }
            if (m.type() == BUY || m.type() == RESET || m.type() == WINGS) visual(p);
            sync(p);
        });
        s.get().setPacketHandled(true);
    }

    public static void vfx(ServerLevel l, Vec3 at, Vfx m) {
        CH.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(at.x, at.y, at.z, 64, l.dimension())), m);
    }

    public static void send(int type, int arg) { CH.sendToServer(new Action(type, arg)); }

    public static void sync(ServerPlayer p) {
        CompoundTag tag = PlayerData.root(p).copy();
        CompoundTag hp = new CompoundTag();
        for (String id : tag.getCompound("allies").getAllKeys()) {
            ServerPlayer a = p.server.getPlayerList().getPlayer(UUID.fromString(id));
            if (a != null) hp.putInt(id, (int) Math.ceil(a.getHealth()));
        }
        tag.put("allyHp", hp);
        ListTag req = new ListTag();
        for (String n : Commands.incoming(p)) req.add(StringTag.valueOf(n));
        tag.put("requests", req);
        CompoundTag pr = new CompoundTag();
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) pr.putInt(o.getUUID().toString(), PlayerData.race(o));
        tag.put("pr", pr);
        CH.send(PacketDistributor.PLAYER.with(() -> p), new Sync(tag));
    }

    private static Visual of(ServerPlayer p) {
        CompoundTag r = PlayerData.root(p);
        int race = r.getInt("race");
        boolean halo = race >= 0 && r.getBoolean("halo") && PlayerData.progress(r, race).getBoolean("nimbus");
        boolean fl = race >= 0 && PlayerData.progress(r, race).getBoolean("flight");
        return new Visual(p.getUUID(), race, r.getBoolean("wings"), halo, fl);
    }

    public static void visual(ServerPlayer p) { CH.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), of(p)); }
    public static void visualTo(ServerPlayer target, ServerPlayer viewer) { CH.send(PacketDistributor.PLAYER.with(() -> viewer), of(target)); }
    public static void castFx(ServerPlayer p, int race, int kind) { CH.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Cast(p.getUUID(), race, kind)); }
    public static void announce(ServerPlayer p, int race) { CH.send(PacketDistributor.PLAYER.with(() -> p), new Announce(race)); }
}
