package com.elytrastabilizer.mixin;

import com.elytrastabilizer.FlightPathRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces WorldRenderEvents (removed in 1.21.10) with a direct mixin
 * on GameRenderer.renderWorld().
 *
 * We inject AFTER the world/terrain geometry is drawn but while the
 * matrix stack is still set up for world-space rendering.
 * The TAIL of renderWorld is the safest point — all translucent geometry
 * is done, depth buffer is still valid, and no UI has been drawn yet.
 */
@Mixin(GameRenderer.class)
public class GameRendererMixin {

    @Inject(
        method = "renderWorld",
        at = @At("TAIL")
    )
    private void onRenderWorldTail(RenderTickCounter tickCounter, CallbackInfo ci) {
        FlightPathRenderer.render();
    }
}
