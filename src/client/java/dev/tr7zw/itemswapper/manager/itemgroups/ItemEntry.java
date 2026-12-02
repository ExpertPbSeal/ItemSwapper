package dev.tr7zw.itemswapper.manager.itemgroups;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.*;
import net.minecraft.world.item.Item;

public record ItemEntry(Item item, ResourceLocation link, Component nameOverwride, boolean actAsLink) {

    public ItemEntry(Item item, ResourceLocation link) {
        this(item, link, null, false);
    }

    public Item getItem() {
        return item;
    }

    public ResourceLocation getLink() {
        return link;
    }

    public Component getNameOverwride() {
        return nameOverwride;
    }

    public boolean isActAsLink() {
        return actAsLink;
    }

}
