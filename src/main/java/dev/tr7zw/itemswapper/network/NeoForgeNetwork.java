//? if neoforge {
package dev.tr7zw.itemswapper.network;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

import dev.tr7zw.transition.loader.networking.CustomPacketPayloadSupport;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class NeoForgeNetwork {

    private NeoForgeNetwork() {
    }

    private record Registration(ResourceLocation id, CustomPacketPayloadSupport instance,
            Function<FriendlyByteBuf, CustomPacketPayloadSupport> factory,
            BiConsumer<CustomPacketPayloadSupport, ServerPlayer> serverHandler) {
    }

    private static final Map<ResourceLocation, Registration> SERVERBOUND = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Registration> CLIENTBOUND = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Consumer<CustomPacketPayloadSupport>> CLIENT_HANDLERS = new LinkedHashMap<>();

    public static <T extends CustomPacketPayloadSupport> void registerServerbound(ResourceLocation id, T instance,
            Function<FriendlyByteBuf, T> factory, BiConsumer<T, ServerPlayer> handler) {
        SERVERBOUND.put(id, new Registration(id, instance, buffer -> factory.apply(buffer),
                (payload, player) -> handler.accept(cast(payload), player)));
    }

    public static <T extends CustomPacketPayloadSupport> void ensureServerbound(ResourceLocation id, T instance,
            Function<FriendlyByteBuf, T> factory) {
        SERVERBOUND.putIfAbsent(id,
                new Registration(id, instance, buffer -> factory.apply(buffer), (payload, player) -> {
                }));
    }

    public static <T extends CustomPacketPayloadSupport> void registerClientbound(ResourceLocation id, T instance,
            Function<FriendlyByteBuf, T> factory) {
        CLIENTBOUND.put(id, new Registration(id, instance, buffer -> factory.apply(buffer), null));
    }

    public static <T extends CustomPacketPayloadSupport> void registerClientHandler(ResourceLocation id,
            Consumer<T> handler) {
        CLIENT_HANDLERS.put(id, payload -> handler.accept(cast(payload)));
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        for (Registration registration : SERVERBOUND.values()) {
            registrar.playToServer(type(registration.id()), codec(registration), (payload, context) -> context
                    .enqueueWork(() -> registration.serverHandler().accept(payload, (ServerPlayer) context.player())));
        }
        for (Registration registration : CLIENTBOUND.values()) {
            registrar.playToClient(type(registration.id()), codec(registration), (payload, context) -> {
                Consumer<CustomPacketPayloadSupport> handler = CLIENT_HANDLERS.get(registration.id());
                if (handler != null) {
                    context.enqueueWork(() -> handler.accept(payload));
                }
            });
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends CustomPacketPayloadSupport> T cast(CustomPacketPayloadSupport payload) {
        return (T) payload;
    }

    private static CustomPacketPayload.Type<CustomPacketPayloadSupport> type(ResourceLocation id) {
        return new CustomPacketPayload.Type<>(id);
    }

    private static StreamCodec<RegistryFriendlyByteBuf, CustomPacketPayloadSupport> codec(Registration registration) {
        return StreamCodec.of((buffer, payload) -> payload.write(buffer),
                buffer -> registration.factory().apply(buffer));
    }
}
//? }
