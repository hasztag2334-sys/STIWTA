package pl.atombomb;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import pl.atombomb.blast.NukeBlastManager;
import pl.atombomb.network.Network;

/** Jedyne wejscie do wybuchu 15 kt z innego moda. */
public final class NukeExplosion {
    /** Przestrzen nazw zasobow (assets/atombomb). To NIE musi byc id twojego moda. */
    public static final String ASSETS = "atombomb";

    /** Wywolaj raz, w konstruktorze glownej klasy moda. */
    public static void init(IEventBus modBus, ModContainer container) {
        modBus.addListener(Network::register);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC, "atombomb-common.toml");
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC, "atombomb-client.toml");
    }

    /** Detonacja 15 kt. Wywoluj po stronie serwera; blok na pozycji pos zostanie usuniety. */
    public static void detonate(ServerLevel level, BlockPos pos) {
        NukeBlastManager.start(level, pos, 15f);
    }

    private NukeExplosion() {}
}
