package com.stiwta;

import com.mojang.logging.LogUtils;
import com.stiwta.network.ModNetwork;
import com.stiwta.registry.ModEntities;
import com.stiwta.registry.ModItems;
import com.stiwta.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import pl.atombomb.NukeExplosion;

@Mod(Stiwta.MODID)
public class Stiwta {
    public static final String MODID = "stiwta";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Stiwta(IEventBus modBus, ModContainer container) {
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        modBus.addListener(ModNetwork::register);
        NukeExplosion.init(modBus, container);
        container.registerConfig(ModConfig.Type.SERVER, StiwtaConfig.SERVER_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, StiwtaConfig.CLIENT_SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
