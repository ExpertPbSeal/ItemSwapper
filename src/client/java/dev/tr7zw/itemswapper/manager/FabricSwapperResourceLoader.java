//? if fabric {
package dev.tr7zw.itemswapper.manager;

import static dev.tr7zw.transition.mc.GeneralUtil.getResourceLocation;

import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;

public class FabricSwapperResourceLoader extends SwapperResourceLoader
        implements SimpleSynchronousResourceReloadListener {

    @Override
    public ResourceLocation getFabricId() {
        return getResourceLocation("itemswapper", "itemgroups");
    }

}
//? }
