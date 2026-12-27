package com.stiwta.registry;

import com.stiwta.Stiwta;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, Stiwta.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE = sound("engine");
    public static final DeferredHolder<SoundEvent, SoundEvent> AFTERBURNER = sound("afterburner");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Stiwta.id(name)));
    }
}
