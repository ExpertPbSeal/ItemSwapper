//? if neoforge {
package dev.tr7zw.itemswapper;

import dev.tr7zw.itemswapper.compat.*;
import dev.tr7zw.itemswapper.manager.*;
import dev.tr7zw.itemswapper.network.ClientNetworkUtil;
import dev.tr7zw.itemswapper.overlay.*;
import dev.tr7zw.itemswapper.packets.clientbound.*;
import dev.tr7zw.itemswapper.packets.serverbound.*;
import dev.tr7zw.transition.loader.ModLoaderEventUtil;
import dev.tr7zw.transition.loader.ModLoaderUtil;
import dev.tr7zw.transition.mc.GeneralUtil;

public class ItemSwapperNeoForgeClient extends ItemSwapperSharedMod {

    private static ItemSwapperNeoForgeClient instance;

    public static void initializeClient() {
        if (instance == null) {
            instance = new ItemSwapperNeoForgeClient();
            instance.init();
        }
    }

    @Override
    public void initModloader() {
        ModLoaderEventUtil.registerClientTickStartListener(this::clientTick);
        clientUiManager.initModloader();

        if (ModLoaderUtil.isModLoaded("vivecraft") && !ModLoaderUtil.isModLoaded("midnightcontrols")) {
            ItemSwapperBase.LOGGER.info("Adding ViveCraft support...");
            ViveCraftSupport.getInstance().init();
        }

        if (ModLoaderUtil.isModLoaded("amecsapi")) {
            ItemSwapperBase.LOGGER.info("Adding Amecs-API support!");
            AmecsAPISupport.getInstance().init();
        }

        ClientNetworkUtil.registerPackets(handle -> {
            // Server packets
            handle.registerServerCustomPacket(SwapItemPayload.INSTANCE);
            handle.registerServerCustomPacket(RefillItemPayload.INSTANCE);
            handle.registerServerCustomPacket(RequestAvailability.INSTANCE);
            handle.registerServerCustomPacket(EmptySlotPayload.INSTANCE);
            handle.registerServerCustomPacket(SwitchToItemPayload.INSTANCE);
            handle.registerServerCustomPacket(RequestAnyItemPayload.INSTANCE);
            // Client packets
            handle.registerClientCustomPacket(ShulkerSupportPayload.INSTANCE, payload -> {
                ItemSwapperSharedMod.instance.getSessionSettings().setEnableShulkers(payload.enabled());
            });
            handle.registerClientCustomPacket(RefillSupportPayload.INSTANCE, payload -> {
                ItemSwapperSharedMod.instance.getSessionSettings().setEnableRefill(payload.enabled());
            });
            handle.registerClientCustomPacket(DisableModPayload.INSTANCE, payload -> {
                ItemSwapperSharedMod.instance.getSessionSettings().setModDisabled(payload.enabled());
            });
            handle.registerClientCustomPacket(ItemAvailability.INSTANCE, payload -> {
                ItemSwapperSharedMod.instance.getSessionSettings().updateItemInfo(payload.items());
                if (GeneralUtil.getScreen() instanceof ItemSwapperUIAbstractInput overlay) {
                    overlay.processRemoteUpdate();
                }
            });
        });
    }

}
//? }
