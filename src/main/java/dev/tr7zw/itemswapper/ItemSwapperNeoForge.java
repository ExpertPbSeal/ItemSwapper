//? if neoforge {
package dev.tr7zw.itemswapper;

import java.util.function.Consumer;

import dev.tr7zw.itemswapper.network.NeoForgeNetwork;
import dev.tr7zw.itemswapper.server.ItemSwapperSharedServer;
import dev.tr7zw.itemswapper.util.LevelProvider;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

@Mod(ItemSwapperBase.MODID)
public class ItemSwapperNeoForge extends ItemSwapperSharedServer {

    public ItemSwapperNeoForge(IEventBus modEventBus) {
        onLoad();
        modEventBus.addListener(NeoForgeNetwork::register);
    }

    @Override
    protected void onServerStarting(Consumer<MinecraftServer> listener) {
        NeoForge.EVENT_BUS.addListener((ServerStartingEvent event) -> listener.accept(event.getServer()));
    }

}
//? }
