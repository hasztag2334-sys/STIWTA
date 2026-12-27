package com.stiwta;

import com.stiwta.nuke.NukeCommandText;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public final class StiwtaConfig {
    public static final Server SERVER;
    public static final ModConfigSpec SERVER_SPEC;
    public static final Client CLIENT;
    public static final ModConfigSpec CLIENT_SPEC;

    static {
        Pair<Server, ModConfigSpec> server = new ModConfigSpec.Builder().configure(Server::new);
        SERVER = server.getLeft();
        SERVER_SPEC = server.getRight();
        Pair<Client, ModConfigSpec> client = new ModConfigSpec.Builder().configure(Client::new);
        CLIENT = client.getLeft();
        CLIENT_SPEC = client.getRight();
    }

    private StiwtaConfig() {
    }

    /** World and gameplay settings. The server's values are synced to players. */
    public static final class Server {
        public final ModConfigSpec.DoubleValue kilotons;
        public final ModConfigSpec.ConfigValue<String> burst;
        public final ModConfigSpec.IntValue dropPermissionLevel;
        public final ModConfigSpec.ConfigValue<List<? extends String>> allowedPlayers;
        public final ModConfigSpec.DoubleValue bombDrag;
        public final ModConfigSpec.DoubleValue topSpeed;
        public final ModConfigSpec.DoubleValue afterburnerTopSpeed;
        public final ModConfigSpec.DoubleValue stallingSpeed;
        public final ModConfigSpec.BooleanValue crashes;
        public final ModConfigSpec.DoubleValue crashExplosionPower;
        public final ModConfigSpec.BooleanValue crashBreaksBlocks;
        public final ModConfigSpec.BooleanValue ejectionSlowFalling;

        private Server(ModConfigSpec.Builder builder) {
            builder.push("nuke");
            kilotons = builder.comment("Yield passed to /nuke, in kilotons")
                    .defineInRange("kilotons", 10.0, 0.001, 100000.0);
            burst = builder.comment("ground, air, high, or a burst height in metres such as 300")
                    .define("burst", "ground",
                            value -> value instanceof String text && NukeCommandText.isValidBurst(text));
            dropPermissionLevel = builder.comment(
                            "Permission level needed to drop a bomb. 0 = everyone, 2 = operators.",
                            "The owner of a single-player or LAN world is always allowed.")
                    .defineInRange("dropPermissionLevel", 2, 0, 4);
            allowedPlayers = builder.comment("Player names that may drop bombs without that permission level")
                    .defineListAllowEmpty("allowedPlayers", List.of(), () -> "",
                            value -> value instanceof String);
            bombDrag = builder.comment("Air drag on a falling bomb. Higher values leave it further behind the plane.")
                    .defineInRange("bombDrag", 0.01, 0.0, 0.2);
            builder.pop();

            builder.push("flight");
            topSpeed = builder.comment("Top speed without afterburner, blocks per tick (1.0 = 72 km/h)")
                    .defineInRange("topSpeed", 5.0, 1.0, 8.0);
            afterburnerTopSpeed = builder.comment("Top speed with afterburner, blocks per tick")
                    .defineInRange("afterburnerTopSpeed", 8.0, 1.0, 9.5);
            stallingSpeed = builder.comment("Below this speed the plane stalls, blocks per tick")
                    .defineInRange("stallingSpeed", 1.0, 0.3, 2.0);
            crashes = builder.comment("Hard landings and collisions destroy the plane")
                    .define("crashes", true);
            crashExplosionPower = builder.comment("Size of the explosion in a crash, 0 for none")
                    .defineInRange("crashExplosionPower", 3.0, 0.0, 20.0);
            crashBreaksBlocks = builder.comment("Whether the crash explosion breaks blocks")
                    .define("crashBreaksBlocks", false);
            ejectionSlowFalling = builder.comment("Give Slow Falling to a pilot who leaves the plane in mid-air")
                    .define("ejectionSlowFalling", true);
            builder.pop();
        }
    }

    public static final class Client {
        public final ModConfigSpec.BooleanValue thirdPersonOnBoard;
        public final ModConfigSpec.DoubleValue cameraDistance;
        public final ModConfigSpec.BooleanValue cockpitCameraRoll;
        public final ModConfigSpec.BooleanValue showHud;

        private Client(ModConfigSpec.Builder builder) {
            thirdPersonOnBoard = builder.comment("Switch to the third-person camera when boarding")
                    .define("thirdPersonOnBoard", true);
            cameraDistance = builder.comment("Third-person camera distance in blocks")
                    .defineInRange("cameraDistance", 18.0, 4.0, 48.0);
            cockpitCameraRoll = builder.comment("Roll the camera with the plane. Off keeps the horizon level, but it swings round in loops")
                    .define("cockpitCameraRoll", true);
            showHud = builder.comment("Show speed, altitude and throttle while flying")
                    .define("showHud", true);
        }
    }
}
