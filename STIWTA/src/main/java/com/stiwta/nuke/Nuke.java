package com.stiwta.nuke;

import com.stiwta.StiwtaConfig;
import net.minecraft.server.level.ServerPlayer;

/** Who may drop the bomb. The explosion itself is in {@code pl.atombomb}. */
public final class Nuke {
    private Nuke() {
    }

    public static boolean mayDrop(ServerPlayer player) {
        if (player.getServer().isSingleplayerOwner(player.getGameProfile())) {
            return true;
        }
        if (player.hasPermissions(StiwtaConfig.SERVER.dropPermissionLevel.get())) {
            return true;
        }
        String name = player.getGameProfile().getName();
        return StiwtaConfig.SERVER.allowedPlayers.get().stream().anyMatch(name::equalsIgnoreCase);
    }
}
