package com.stiwta.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.stiwta.entity.Mig21Entity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** Flight keys. All of them can be rebound under Options, Controls, "STIWTA flight". */
public final class Keys {
    /** Active only in the plane, so these can share keys with walking. */
    private static final IKeyConflictContext FLYING = new IKeyConflictContext() {
        @Override
        public boolean isActive() {
            Minecraft minecraft = Minecraft.getInstance();
            return minecraft.screen == null && minecraft.player != null
                    && minecraft.player.getVehicle() instanceof Mig21Entity;
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return other == this;
        }
    };

    private static final List<KeyMapping> ALL = new ArrayList<>();

    public static final KeyMapping THROTTLE_UP = key("throttle_up", GLFW.GLFW_KEY_W);
    public static final KeyMapping THROTTLE_DOWN = key("throttle_down", GLFW.GLFW_KEY_S);
    public static final KeyMapping PITCH_UP = key("nose_up", GLFW.GLFW_KEY_UP);
    public static final KeyMapping PITCH_DOWN = key("nose_down", GLFW.GLFW_KEY_DOWN);
    public static final KeyMapping ROLL_LEFT = key("roll_left", GLFW.GLFW_KEY_LEFT);
    public static final KeyMapping ROLL_RIGHT = key("roll_right", GLFW.GLFW_KEY_RIGHT);
    public static final KeyMapping YAW_LEFT = key("yaw_left", GLFW.GLFW_KEY_A);
    public static final KeyMapping YAW_RIGHT = key("yaw_right", GLFW.GLFW_KEY_D);
    public static final KeyMapping GEAR = key("gear", GLFW.GLFW_KEY_G);
    public static final KeyMapping AIRBRAKE = key("airbrake", GLFW.GLFW_KEY_V);
    public static final KeyMapping AFTERBURNER = key("afterburner", GLFW.GLFW_KEY_R);
    public static final KeyMapping BOMB = key("bomb", GLFW.GLFW_KEY_B);

    private Keys() {
    }

    private static KeyMapping key(String name, int code) {
        KeyMapping mapping = new KeyMapping("key.stiwta." + name, FLYING, InputConstants.Type.KEYSYM, code,
                "key.categories.stiwta");
        ALL.add(mapping);
        return mapping;
    }

    public static void register(RegisterKeyMappingsEvent event) {
        ALL.forEach(event::register);
    }
}
