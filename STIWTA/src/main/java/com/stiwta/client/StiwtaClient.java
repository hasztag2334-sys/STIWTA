package com.stiwta.client;

import com.stiwta.Stiwta;
import com.stiwta.client.render.BombRenderer;
import com.stiwta.client.render.Mig21Renderer;
import com.stiwta.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only setup. Never loaded on a dedicated server. */
@Mod(value = Stiwta.MODID, dist = Dist.CLIENT)
public class StiwtaClient {
    public StiwtaClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        modBus.addListener(StiwtaClient::registerRenderers);
        modBus.addListener(Keys::register);
        modBus.addListener(StiwtaClient::registerHud);

        NeoForge.EVENT_BUS.addListener(ClientEvents::beforeTick);
        NeoForge.EVENT_BUS.addListener(EngineSounds::afterTick);
        NeoForge.EVENT_BUS.addListener(ClientEvents::cameraDistance);
        // first, so that the explosion's camera shake is added on top instead of being overwritten
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ClientEvents::cameraAngles);
        // last, so the pose is only changed for a player that will really be drawn
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ClientEvents::beforePlayerRender);
        NeoForge.EVENT_BUS.addListener(ClientEvents::afterPlayerRender);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.MIG21.get(), Mig21Renderer::new);
        event.registerEntityRenderer(ModEntities.RN24.get(), BombRenderer::new);
    }

    private static void registerHud(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Stiwta.id("flight_hud"), PlaneHud::render);
    }
}
