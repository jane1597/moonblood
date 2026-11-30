package com.moonbound;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientKeys {
    public static final KeyMapping SHIFT = new KeyMapping("key.moonbound.shift", InputConstants.KEY_V, "key.categories.moonbound");
    public static final KeyMapping HOWL = new KeyMapping("key.moonbound.howl", InputConstants.KEY_H, "key.categories.moonbound");

    private ClientKeys() {}

    @EventBusSubscriber(modid = Moonbound.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Mod {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(SHIFT);
            e.register(HOWL);
        }
    }

    @EventBusSubscriber(modid = Moonbound.ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
    public static final class Tick {
        @SubscribeEvent
        public static void tick(ClientTickEvent.Post e) {
            while (SHIFT.consumeClick()) PacketDistributor.sendToServer(new Net.ShiftPayload());
            while (HOWL.consumeClick()) PacketDistributor.sendToServer(new Net.HowlPayload());
        }
    }
}
