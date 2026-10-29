package com.haugen.redux.client.util;

import com.haugen.redux.entity.PlayerIllusionEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class PlayerSkinProvider {
    public static PlayerSkin getSkinTextures(PlayerIllusionEntity playerIllusion) {
        UUID uuid = playerIllusion.getPlayerUuid();

        if (uuid == null) {
            uuid = playerIllusion.getUUID();
        }

        PlayerInfo playerListEntry = getPlayerListEntry(uuid);

        if (playerListEntry != null) {
            return playerListEntry.getSkin();
        }

        return DefaultPlayerSkin.get(uuid);
    }

    @Nullable
    private static PlayerInfo getPlayerListEntry(UUID uuid) {
        var connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : connection.getPlayerInfo(uuid);
    }
}

