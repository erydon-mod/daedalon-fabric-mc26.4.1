package com.oliver.daedalon.client;

import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.network.chat.Component;

import java.util.Optional;

public final class TestResourcePacks {
    private TestResourcePacks() {}

    public static PackLocationInfo info(String id) {
        return new PackLocationInfo(id, Component.literal(id), PackSource.DEFAULT, Optional.empty());
    }
}
