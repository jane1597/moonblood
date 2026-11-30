package com.moonbound;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Net {
    private Net() {}

    public record ShiftPayload() implements CustomPacketPayload {
        public static final Type<ShiftPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Moonbound.ID, "shift"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ShiftPayload> CODEC = StreamCodec.unit(new ShiftPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record HowlPayload() implements CustomPacketPayload {
        public static final Type<HowlPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Moonbound.ID, "howl"));
        public static final StreamCodec<RegistryFriendlyByteBuf, HowlPayload> CODEC = StreamCodec.unit(new HowlPayload());
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent e) {
        PayloadRegistrar r = e.registrar("1");
        r.playToServer(ShiftPayload.TYPE, ShiftPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) WereLogic.toggleShift(sp);
        }));
        r.playToServer(HowlPayload.TYPE, HowlPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer sp) WereLogic.howl(sp);
        }));
    }
}
