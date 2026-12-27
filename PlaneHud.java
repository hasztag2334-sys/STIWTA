package com.stiwta.client;

import com.stiwta.StiwtaConfig;
import com.stiwta.entity.Mig21Entity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;

/** Speed, altitude and throttle, plus the state of the gear, air brakes and bomb. */
public final class PlaneHud {
    private static final int WHITE = 0xFFE8E8E8;
    private static final int GREEN = 0xFF66FF66;
    private static final int AMBER = 0xFFFFB84D;
    private static final int RED = 0xFFFF4444;
    private static final int BACKGROUND = 0x80000000;
    private static final int LINE = 11;

    private PlaneHud() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || !StiwtaConfig.CLIENT.showHud.get() || minecraft.player == null
                || minecraft.level == null || !(minecraft.player.getVehicle() instanceof Mig21Entity plane)) {
            return;
        }

        int speed = (int) Math.round(plane.getAirspeed() * 72); // blocks per tick to km/h
        int altitude = Mth.floor(plane.getY());
        int ground = minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING,
                plane.getBlockX(), plane.getBlockZ());
        int height = Math.max(0, altitude - ground);
        int throttle = Math.round(plane.getThrottle() * 100);

        int x = 8;
        int y = graphics.guiHeight() / 2 - 45;
        graphics.fill(x - 4, y - 4, x + 116, y + 8 * LINE + 2, BACKGROUND);

        y = line(graphics, x, y, WHITE, Component.translatable("hud.stiwta.speed", speed));
        y = line(graphics, x, y, WHITE, Component.translatable("hud.stiwta.altitude", altitude));
        y = line(graphics, x, y, WHITE, Component.translatable("hud.stiwta.height", height));
        y = line(graphics, x, y, plane.isAfterburnerOn() ? AMBER : WHITE, Component.translatable(
                plane.isAfterburnerOn() ? "hud.stiwta.afterburner" : "hud.stiwta.throttle", throttle));

        // throttle bar
        graphics.fill(x, y, x + 102, y + 5, BACKGROUND);
        graphics.fill(x + 1, y + 1, x + 1 + throttle, y + 4, plane.isAfterburnerOn() ? AMBER : GREEN);
        y += 8;

        y = line(graphics, x, y, plane.isGearDown() ? GREEN : WHITE, Component.translatable(
                plane.isGearDown() ? "hud.stiwta.gear_down" : "hud.stiwta.gear_up"));
        y = line(graphics, x, y, plane.isAirbrakeOut() ? AMBER : WHITE, Component.translatable(
                plane.isAirbrakeOut() ? "hud.stiwta.airbrake_out" : "hud.stiwta.airbrake_in"));
        line(graphics, x, y, plane.isBombLoaded() ? RED : WHITE, Component.translatable(
                plane.isBombLoaded() ? "hud.stiwta.bomb_ready" : "hud.stiwta.bomb_none"));

        if (plane.isStalled() && (plane.tickCount / 5) % 2 == 0) {
            Component warning = Component.translatable("hud.stiwta.stall");
            graphics.drawCenteredString(minecraft.font, warning, graphics.guiWidth() / 2,
                    graphics.guiHeight() / 3, RED);
        }
    }

    private static int line(GuiGraphics graphics, int x, int y, int color, Component text) {
        graphics.drawString(Minecraft.getInstance().font, text, x, y, color);
        return y + LINE;
    }
}
