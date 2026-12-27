package com.stiwta.client;

import com.stiwta.entity.Mig21Entity;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/**
 * One looping engine sound that follows a plane. There are two per plane, the normal engine and the
 * afterburner, and they fade into each other.
 */
public class EngineSound extends AbstractTickableSoundInstance {
    private final Mig21Entity plane;
    private final boolean afterburner;
    /** Heard from inside: played at the listener, so it does not waver as the camera races along. */
    private final boolean aboard;

    public EngineSound(Mig21Entity plane, SoundEvent sound, boolean afterburner, boolean aboard) {
        super(sound, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.plane = plane;
        this.afterburner = afterburner;
        this.aboard = aboard;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.05f;
        this.relative = aboard;
        if (aboard) {
            this.attenuation = SoundInstance.Attenuation.NONE;
        }
        follow();
    }

    public boolean isAboard() {
        return aboard;
    }

    /** Whether this plane should be making this sound right now. */
    public static boolean wanted(Mig21Entity plane, boolean afterburner) {
        return plane.isEngineRunning() && plane.isAfterburnerOn() == afterburner;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        boolean wanted = !plane.isRemoved() && wanted(plane, afterburner);
        volume = Mth.approach(volume, wanted ? 1 : 0, 0.1f);
        if (plane.isRemoved() || volume <= 0) {
            stop();
            return;
        }
        // the normal engine note rises with the throttle
        pitch = afterburner ? 1 : 0.8f + 0.4f * plane.getThrottle();
        follow();
    }

    private void follow() {
        if (aboard) {
            x = y = z = 0;
        } else {
            x = plane.getX();
            y = plane.getY() + 1.5;
            z = plane.getZ();
        }
    }
}
