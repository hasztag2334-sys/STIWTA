package pl.atombomb;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
    public static final SoundEvent BLAST_NEAR = own("blast_near");
    public static final SoundEvent BLAST_FAR = own("blast_far");
    public static final SoundEvent WIND = own("wind");
    public static final SoundEvent TREMOR = own("tremor");

    private static SoundEvent own(String path) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(NukeExplosion.ASSETS, path));
    }

    private ModSounds() {}
}
