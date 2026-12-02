package dev.tr7zw.itemswapper.network;

import java.util.function.Consumer;
import java.util.function.Function;

import dev.tr7zw.transition.loader.networking.CustomPacketPayloadSupport;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class ClientNetworkUtil {

    private ClientNetworkUtil() {
    }

    public interface RegisterHander {
        default <T extends CustomPacketPayloadSupport> void registerServerCustomPacket(T payload) {
            @SuppressWarnings("unchecked")
            Class<T> type = (Class<T>) payload.getClass();
            registerServerCustomPacket(type, payload.id(), buffer -> (T) payload.read(buffer), payload);
        }

        <T extends CustomPacketPayloadSupport> void registerServerCustomPacket(Class<T> type, ResourceLocation id,
                Function<FriendlyByteBuf, T> factory, T instance);

        default <T extends CustomPacketPayloadSupport> void registerClientCustomPacket(T payload, Consumer<T> handler) {
            @SuppressWarnings("unchecked")
            Class<T> type = (Class<T>) payload.getClass();
            registerClientCustomPacket(type, payload.id(), buffer -> (T) payload.read(buffer), payload, handler);
        }

        <T extends CustomPacketPayloadSupport> void registerClientCustomPacket(Class<T> type, ResourceLocation id,
                Function<FriendlyByteBuf, T> factory, T instance, Consumer<T> handler);
    }

    public static void sendPacket(CustomPacketPayloadSupport payload) {
        //? if fabric {
        dev.tr7zw.transition.loader.networking.ClientNetworkUtil.sendPacket(payload);
        //? } else {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(payload);
        //? }
    }

    public static void registerPackets(Consumer<RegisterHander> consumer) {
        //? if fabric {
        dev.tr7zw.transition.loader.networking.ClientNetworkUtil
                .registerPackets(transitionHandler -> consumer.accept(new RegisterHander() {
                    @Override
                    public <T extends CustomPacketPayloadSupport> void registerServerCustomPacket(Class<T> type,
                            ResourceLocation id, Function<FriendlyByteBuf, T> factory, T instance) {
                        transitionHandler.registerServerCustomPacket(type, id, factory);
                    }

                    @Override
                    public <T extends CustomPacketPayloadSupport> void registerClientCustomPacket(Class<T> type,
                            ResourceLocation id, Function<FriendlyByteBuf, T> factory, T instance,
                            Consumer<T> handler) {
                        transitionHandler.registerClientCustomPacket(type, id, factory, handler);
                    }
                }));
        //? } else {
        consumer.accept(new RegisterHander() {
            @Override
            public <T extends CustomPacketPayloadSupport> void registerServerCustomPacket(Class<T> type,
                    ResourceLocation id, Function<FriendlyByteBuf, T> factory, T instance) {
                NeoForgeNetwork.ensureServerbound(id, instance, factory);
            }

            @Override
            public <T extends CustomPacketPayloadSupport> void registerClientCustomPacket(Class<T> type,
                    ResourceLocation id, Function<FriendlyByteBuf, T> factory, T instance, Consumer<T> handler) {
                NeoForgeNetwork.registerClientbound(id, instance, factory);
                NeoForgeNetwork.registerClientHandler(id, handler);
            }
        });
        //? }
    }
}
