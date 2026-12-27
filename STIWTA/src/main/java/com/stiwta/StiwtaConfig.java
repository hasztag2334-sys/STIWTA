package com.stiwta;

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
        public final ModConfigSpec.IntValue dropPermissionLevel;
        public final ModConfigSpec.ConfigValue<List<? extends String>> allowedPlayers;
        public final ModConfigSpec.DoubleValue bombDrag;
        public final ModConfigSpec.DoubleValue topSpeed;
        public final ModConfigSpec.DoubleValue afterburnerTopSpeed;
        public final ModConfigSpec.DoubleValue stallSpeedKmh;
        public final ModConfigSpec.DoubleValue steeringSpeedKmh;
        public final ModConfigSpec.BooleanValue crashes;
        public final ModConfigSpec.DoubleValue crashPower;
        public final ModConfigSpec.BooleanValue crashDamagesBlocks;
        public final ModConfigSpec.BooleanValue ejectionSlowFalling;

        private Server(ModConfigSpec.Builder builder) {
            builder.push("nuke");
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
            stallSpeedKmh = builder.comment("Below this speed, in km/h, the nose drops and the wingtips leave trails")
                    .defineInRange("stallSpeedKmh", 160.0, 60.0, 260.0);
            steeringSpeedKmh = builder.comment("Below this speed, in km/h, the plane is very hard to steer")
                    .defineInRange("steeringSpeedKmh", 200.0, 60.0, 320.0);
            crashes = builder.comment("Bad landings and hitting anything above 50 km/h destroy the plane")
                    .define("crashes", true);
            crashPower = builder.comment("Size of the explosion in a crash (TNT is 4), 0 for none")
                    .defineInRange("crashPower", 4.0, 0.0, 20.0);
            crashDamagesBlocks = builder.comment("Whether the crash explosion breaks blocks, like TNT")
                    .define("crashDamagesBlocks", true);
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
