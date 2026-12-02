package dev.tr7zw.itemswapper.network;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

import dev.tr7zw.transition.loader.networking.CustomPacketPayloadSupport;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class ServerNetworkUtil {

    private ServerNetworkUtil() {
    }

    public interface RegisterHander {
        default <T extends CustomPacketPayloadSupport> void registerClientCustomPacket(T payload) {
            @SuppressWarnings("unchecked")
            Class<T> type = (Class<T>) payload.getClass();
            registerClientCustomPacket(type, payload.id(), buffer -> (T) payload.read(buffer), payload);
        }

        <T extends CustomPacketPayloadSupport> void registerClientCustomPacket(Class<T> type, ResourceLocation id,
                Function<FriendlyByteBuf, T> factory, T instance);

        default <T extends CustomPacketPayloadSupport> void registerServerCustomPacket(T payload,
                BiConsumer<T, ServerPlayer> handler) {
            @SuppressWarnings("unchecked")
            Class<T> type = (Class<T>) payload.getClass();
            registerServerCustomPacket(type, payload.id(), buffer -> (T) payload.read(buffer), payload, handler);
        }

        <T extends CustomPacketPayloadSupport> void registerServerCustomPacket(Class<T> type, ResourceLocation id,
                Function<FriendlyByteBuf, T> factory, T instance, BiConsumer<T, ServerPlayer> handler);
    }

    public static void sendPacket(ServerPlayer player, CustomPacketPayloadSupport payload) {
        //? if fabric {
        dev.tr7zw.transition.loader.networking.ServerNetworkUtil.sendPacket(player, payload);
        //? } else {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, payload);
        //? }
    }

    public static void registerPackets(Consumer<RegisterHander> consumer) {
        //? if fabric {
        dev.tr7zw.transition.loader.networking.ServerNetworkUtil
                .registerPackets(transitionHandler -> consumer.accept(new RegisterHander() {
                    @Override
                    public <T extends CustomPacketPayloadSupport> void registerClientCustomPacket(Class<T> type,
                            ResourceLocation id, Function<FriendlyByteBuf, T> factory, T instance) {
                        transitionHandler.registerClientCustomPacket(type, id, factory);
                    }

                    @Override
                    public <T extends CustomPacketPayloadSupport> void registerServerCustomPacket(Class<T> type,
                            ResourceLocation id, Function<FriendlyByteBuf, T> factory, T instance,
                            BiConsumer<T, ServerPlayer> handler) {
                        transitionHandler.registerServerCustomPacket(type, id, factory, handler);
                    }
                }));
        //? } else {
        consumer.accept(new RegisterHander() {
            @Override
            public <T extends CustomPacketPayloadSupport> void registerClientCustomPacket(Class<T> type,
                    ResourceLocation id, Function<FriendlyByteBuf, T> factory, T instance) {
                NeoForgeNetwork.registerClientbound(id, instance, factory);
            }

            @Override
            public <T extends CustomPacketPayloadSupport> void registerServerCustomPacket(Class<T> type,
                    ResourceLocation id, Function<FriendlyByteBuf, T> factory, T instance,
                    BiConsumer<T, ServerPlayer> handler) {
                NeoForgeNetwork.registerServerbound(id, instance, factory, handler);
            }
        });
        //? }
    }
}
