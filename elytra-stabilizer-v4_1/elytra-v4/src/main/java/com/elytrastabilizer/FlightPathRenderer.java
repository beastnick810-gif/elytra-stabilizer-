package com.elytrastabilizer;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders the curved flight path preview in world space.
 *
 * In 1.21.10, WorldRenderEvents was removed from Fabric API.
 * We now render via a mixin on GameRenderer.renderWorld() (TAIL),
 * manually obtaining the camera and tessellator ourselves.
 *
 * Free-look safe: simulation uses FlightDirectionHelper (body yaw + velocity),
 * not the camera look vector.
 */
public class FlightPathRenderer {

    private static final List<Vec3d> pathPoints = new ArrayList<>();
    private static final List<float[]> pathColors = new ArrayList<>();
    private static int ticksSinceRecalc = Integer.MAX_VALUE;

    /** Called from GameRendererMixin at TAIL of renderWorld. */
    public static void render() {
        if (!ElytraConfig.enabled || !ElytraConfig.showPath) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null || mc.world == null || !player.isFallFlying()) return;
        if (mc.gameRenderer == null) return;

        ticksSinceRecalc++;
        if (ticksSinceRecalc >= ElytraConfig.pathRecalcInterval || pathPoints.isEmpty()) {
            recalculatePath(player, mc);
            ticksSinceRecalc = 0;
        }

        if (pathPoints.size() < 2) return;

        // Camera position for world-space offset
        Camera camera = mc.gameRenderer.getCamera();
        Vec3d cam = camera.getPos();

        // Build matrix stack with camera translation
        MatrixStack matrices = new MatrixStack();
        matrices.translate(-cam.x, -cam.y, -cam.z);

        // Use the immediate tessellator for line rendering
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buf = tessellator.begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

        Matrix4f mat = matrices.peek().getPositionMatrix();

        for (int i = 0; i < pathPoints.size() - 1; i++) {
            Vec3d a = pathPoints.get(i);
            Vec3d b = pathPoints.get(i + 1);
            float[] col = pathColors.get(i);
            float alpha = 1.0f - (i / (float) pathPoints.size()) * 0.75f;

            buf.vertex(mat, (float) a.x, (float) a.y, (float) a.z).color(col[0], col[1], col[2], alpha);
            buf.vertex(mat, (float) b.x, (float) b.y, (float) b.z).color(col[0], col[1], col[2], alpha);
        }

        // Tick marks every 10 points
        for (int i = 0; i < pathPoints.size(); i += 10) {
            Vec3d p = pathPoints.get(i);
            buf.vertex(mat, (float) p.x, (float)(p.y - 0.4), (float) p.z).color(1f, 1f, 1f, 0.3f);
            buf.vertex(mat, (float) p.x, (float)(p.y + 0.4), (float) p.z).color(1f, 1f, 1f, 0.3f);
        }

        // Disable depth test so path shows through terrain, then draw
        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.lineWidth(2.0f);
        com.mojang.blaze3d.systems.RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);

        BufferRenderer.drawWithGlobalProgram(buf.end());

        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.systems.RenderSystem.lineWidth(1.0f);
    }

    private static void recalculatePath(ClientPlayerEntity player, MinecraftClient mc) {
        pathPoints.clear();
        pathColors.clear();

        Vec3d pos = player.getPos().add(0, player.getEyeHeight(player.getPose()), 0);
        Vec3d vel = player.getVelocity();

        float bodyYaw    = FlightDirectionHelper.getBodyYaw(player);
        float flightPitch = FlightDirectionHelper.getFlightPitch(player);
        flightPitch = (float) MathHelper.clamp(
            flightPitch + ElytraConfig.currentPitchAdjust, -55.0, 80.0);

        pathPoints.add(pos);

        int numPoints = ElytraConfig.pathPoints;

        for (int i = 0; i < numPoints; i++) {
            double pitchRad = Math.toRadians(flightPitch);
            double yawRad   = Math.toRadians(bodyYaw);
            double cosP = Math.cos(pitchRad);
            double sinP = Math.sin(pitchRad);

            Vec3d lookVec = new Vec3d(
                -Math.sin(yawRad) * cosP,
                -sinP,
                 Math.cos(yawRad) * cosP
            );

            double speed = vel.length();
            double velY  = vel.y;
            velY += (cosP * cosP * 0.3 - velY) * 0.1;
            velY -= 0.08;
            velY *= 0.98;

            vel = new Vec3d(lookVec.x * speed * 0.99, velY, lookVec.z * speed * 0.99);
            pos = pos.add(vel);

            // Update simulated pitch from new velocity
            double newSpeed = vel.length();
            if (newSpeed > 0.05) {
                flightPitch = (float) Math.toDegrees(
                    Math.asin(MathHelper.clamp(-vel.y / newSpeed, -1.0, 1.0))
                );
                flightPitch = (float) MathHelper.clamp(
                    flightPitch + ElytraConfig.currentPitchAdjust, -55.0, 80.0);
            }

            boolean hitBlock = false;
            if (mc.world != null) {
                BlockPos bp = BlockPos.ofFloored(pos);
                BlockState state = mc.world.getBlockState(bp);
                if (!state.isAir() && state.shouldSuffocate(mc.world, bp)) {
                    hitBlock = true;
                }
            }

            pathPoints.add(pos);

            float r, g, b;
            if (hitBlock) {
                r = 1f; g = 0f; b = 0f;
            } else if (ElytraConfig.avoidingTerrain && i < 12) {
                r = 1f; g = 0.45f; b = 0f;
            } else {
                float t = i / (float) numPoints;
                r = 0f;
                g = 1f - t * 0.3f;
                b = t * 0.9f;
            }
            pathColors.add(new float[]{r, g, b});

            if (hitBlock) break;
        }
    }
}
