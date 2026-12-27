package com.stiwta.nuke;

import com.stiwta.Stiwta;
import com.stiwta.StiwtaConfig;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** Hands the impact over to the Kiloton mod through its /nuke command. */
public final class Nuke {
    private Nuke() {
    }

    public static boolean isAvailable(MinecraftServer server) {
        return server.getCommands().getDispatcher().getRoot().getChild("nuke") != null;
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

    public static void detonate(ServerLevel level, Vec3 impact, ServerPlayer pilot) {
        MinecraftServer server = level.getServer();
        if (!isAvailable(server)) {
            Stiwta.LOGGER.warn("A bomb hit at {} but there is no /nuke command. Is Kiloton installed?", impact);
            tell(pilot, Component.translatable("message.stiwta.no_kiloton"));
            return;
        }

        BlockPos pos = BlockPos.containing(impact);
        String command = NukeCommandText.build(StiwtaConfig.SERVER.kilotons.get(),
                pos.getX(), pos.getY(), pos.getZ(), StiwtaConfig.SERVER.burst.get());

        // Run as the server with full permission, in the bomb's dimension.
        // Whatever Kiloton answers is passed on to the pilot and the log.
        CommandSource relay = new CommandSource() {
            @Override
            public void sendSystemMessage(Component message) {
                Stiwta.LOGGER.info("[Kiloton] {}", message.getString());
                tellChat(pilot, message);
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return true;
            }
        };
        CommandSourceStack source = new CommandSourceStack(relay, impact, Vec2.ZERO, level, 4,
                "STIWTA", Component.literal("STIWTA"), server, pilot);

        Stiwta.LOGGER.info("Running /{} in {}", command, level.dimension().location());
        server.getCommands().performPrefixedCommand(source, command);
    }

    private static void tell(ServerPlayer player, Component message) {
        if (player != null) {
            player.displayClientMessage(message, true);
        }
    }

    private static void tellChat(ServerPlayer player, Component message) {
        if (player != null) {
            player.sendSystemMessage(message);
        }
    }
}
