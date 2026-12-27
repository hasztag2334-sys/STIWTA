package com.stiwta.client;

import com.stiwta.entity.Mig21Entity;
import com.stiwta.registry.ModSounds;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Starts the engine sounds of every plane this client can see. */
public final class EngineSounds {
    private static final Map<Mig21Entity, EngineSound> NORMAL = new HashMap<>();
    private static final Map<Mig21Entity, EngineSound> AFTERBURNER = new HashMap<>();

    private EngineSounds() {
    }

    public static void afterTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        NORMAL.keySet().removeIf(plane -> plane.isRemoved() || plane.level() != minecraft.level);
        AFTERBURNER.keySet().removeIf(plane -> plane.isRemoved() || plane.level() != minecraft.level);
        if (minecraft.level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof Mig21Entity plane) {
                boolean aboard = minecraft.player.getVehicle() == plane;
                update(minecraft, NORMAL, plane, false, aboard);
                update(minecraft, AFTERBURNER, plane, true, aboard);
            }
        }
    }

    private static void update(Minecraft minecraft, Map<Mig21Entity, EngineSound> sounds, Mig21Entity plane,
                               boolean afterburner, boolean aboard) {
        EngineSound playing = sounds.get(plane);
        if (playing != null && playing.isAboard() != aboard) {
            minecraft.getSoundManager().stop(playing);
            playing = null;
        }
        if (EngineSound.wanted(plane, afterburner)
                && (playing == null || playing.isStopped() || !minecraft.getSoundManager().isActive(playing))) {
            EngineSound sound = new EngineSound(plane, (afterburner ? ModSounds.AFTERBURNER : ModSounds.ENGINE).get(),
                    afterburner, aboard);
            sounds.put(plane, sound);
            minecraft.getSoundManager().play(sound);
        }
    }
}
