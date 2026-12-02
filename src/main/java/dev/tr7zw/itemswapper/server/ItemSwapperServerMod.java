//? if fabric {
package dev.tr7zw.itemswapper.server;

import java.util.function.Consumer;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

public class ItemSwapperServerMod extends ItemSwapperSharedServer implements DedicatedServerModInitializer {

    @Override
    public void onInitializeServer() {
        onLoad();
    }

    @Override
    protected void onServerStarting(Consumer<MinecraftServer> listener) {
        ServerLifecycleEvents.SERVER_STARTING.register(listener::accept);
    }

}
//? }
