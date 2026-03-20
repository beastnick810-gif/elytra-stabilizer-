package com.elytrastabilizer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main entrypoint.
 *
 * 1.21.10 change: WorldRenderEvents was removed from fabric-api.
 * World rendering is now hooked via GameRendererMixin (TAIL of renderWorld).
 * Everything else (HUD, tick, commands) unchanged.
 */
public class ElytraStabilizerMod implements ClientModInitializer {

    public static final String MOD_ID = "elytrastabilizer";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("Elytra Stabilizer loaded! Use /elytra to configure.");

        // Command registration
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            ElytraCommand.register(dispatcher)
        );

        // Stabilizer + terrain avoidance tick
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null) {
                ElytraController.tick(client);
            }
        });

        // HUD overlay (bottom-left panel)
        // NOTE: FlightPathRenderer is now called via GameRendererMixin, not here
        HudRenderCallback.EVENT.register((drawContext, tickCounter) ->
            ElytraHud.render(drawContext, tickCounter)
        );
    }
}
