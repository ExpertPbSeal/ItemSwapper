//? if neoforge {
package dev.tr7zw.itemswapper;

import dev.tr7zw.itemswapper.manager.SwapperResourceLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@EventBusSubscriber(modid = ItemSwapperBase.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ItemSwapperNeoForgeClientEvents {

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        ItemSwapperNeoForgeClient.initializeClient();
        ModList.get().getModContainerById(ItemSwapperBase.MODID)
                .ifPresent(container -> container.registerExtensionPoint(IConfigScreenFactory.class,
                        (modContainer, parent) -> ConfigScreenProvider.createConfigScreen(parent)));
    }

    @SubscribeEvent
    public static void addReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SwapperResourceLoader());
    }

    @SubscribeEvent
    public static void addPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        event.addPackFinders(ResourceLocation.fromNamespaceAndPath(ItemSwapperBase.MODID, "resourcepacks/default"),
                PackType.CLIENT_RESOURCES, Component.translatable("text.itemswapper.resourcepack.default"),
                PackSource.BUILT_IN, false, Pack.Position.TOP);
    }

}
//? }
