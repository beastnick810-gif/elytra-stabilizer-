package com.elytrastabilizer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * Core elytra stabilizer & terrain avoidance.
 *
 * Free-look fix:
 *   ALL direction queries go through FlightDirectionHelper, which reads
 *   player.bodyYaw and velocity instead of the camera look vector.
 *   This means raycasts and pitch corrections always track actual movement,
 *   not where the camera is pointed in free-look mode.
 *
 * Pitch correction works by adjusting player.setPitch(), which controls
 * the BODY pitch (movement pitch), not the camera pitch.
 * So it's safe even when camera is detached.
 */
public class ElytraController {

    private static double smoothedPitchDelta = 0.0;
    private static final double SMOOTH_FACTOR = 0.22;

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || !ElytraConfig.enabled) return;

        if (!player.isFallFlying()) {
            ElytraConfig.avoidingTerrain = false;
            ElytraConfig.statusLine = "Not gliding";
            ElytraConfig.freeLookActive = false;
            smoothedPitchDelta = 0.0;
            return;
        }

        // Detect free look state for HUD indicator
        ElytraConfig.freeLookActive = FlightDirectionHelper.isFreeLookActive(client, player);

        Vec3d pos = player.getPos();

        // ── Terrain avoidance using body direction, not camera ───────────────
        double terrainThreat = checkTerrainAhead(client, player, pos);

        double targetPitchDelta;

        if (terrainThreat > 0.0) {
            targetPitchDelta = -ElytraConfig.avoidanceStrength * terrainThreat * 45.0;
            ElytraConfig.avoidingTerrain = true;
            ElytraConfig.statusLine = String.format("\u26a0 Terrain! (%.0f%%)", terrainThreat * 100);
        } else {
            ElytraConfig.avoidingTerrain = false;
            double altError = pos.y - ElytraConfig.targetAltitude;

            if (Math.abs(altError) < 2.0) {
                targetPitchDelta = 0.0;
                ElytraConfig.statusLine = String.format("Stable  Y=%.1f  T=%.0f", pos.y, ElytraConfig.targetAltitude);
            } else {
                double correction = altError * ElytraConfig.stabilizeStrength * 0.8;
                correction = Math.max(-30.0, Math.min(30.0, correction));
                targetPitchDelta = correction;
                ElytraConfig.statusLine = String.format("%s  Y=%.1f  T=%.0f",
                    altError > 0 ? "\u2193 Descending" : "\u2191 Climbing",
                    pos.y, ElytraConfig.targetAltitude);
            }
        }

        // Smooth and apply
        smoothedPitchDelta = lerp(smoothedPitchDelta, targetPitchDelta, SMOOTH_FACTOR);
        ElytraConfig.currentPitchAdjust = smoothedPitchDelta;

        // setPitch() modifies body pitch — safe under free look
        float newPitch = player.getPitch() + (float) smoothedPitchDelta;
        newPitch = Math.max(-55.0f, Math.min(80.0f, newPitch));
        player.setPitch(newPitch);
    }

    private static double checkTerrainAhead(MinecraftClient client,
                                             ClientPlayerEntity player,
                                             Vec3d pos) {
        if (client.world == null) return 0.0;

        // Use body-direction vectors — ignores camera in free look
        Vec3d flightDir = FlightDirectionHelper.getFlightDirection(player);
        int lookAhead   = ElytraConfig.lookAheadBlocks;
        int clearance   = ElytraConfig.clearanceBlocks;

        double maxThreat = 0.0;
        Vec3d eyePos = pos.add(0, player.getEyeHeight(player.getPose()), 0);

        // Forward rays at 4 downward angles
        double[] checkAngles = { 0.0, 15.0, 30.0, 45.0 };
        for (double angleDeg : checkAngles) {
            double rad  = Math.toRadians(angleDeg);
            double cosA = Math.cos(rad);
            double sinA = Math.sin(rad);

            // Rotate flightDir downward by angleDeg around its horizontal perpendicular
            Vec3d rayDir = new Vec3d(
                flightDir.x * cosA,
                flightDir.y * cosA - sinA,
                flightDir.z * cosA
            ).normalize();

            Vec3d rayEnd = eyePos.add(rayDir.multiply(lookAhead + clearance));
            BlockHitResult hit = client.world.raycast(new RaycastContext(
                eyePos, rayEnd,
                RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,
                player
            ));

            if (hit.getType() == HitResult.Type.BLOCK) {
                double hitDist = hit.getPos().distanceTo(pos);
                double threat  = 1.0 - (hitDist / (lookAhead + clearance));
                threat *= (1.0 - angleDeg / 90.0);
                maxThreat = Math.max(maxThreat, threat);
            }
        }

        // Ground clearance ray straight down
        Vec3d belowEnd = pos.add(0, -(clearance + 2), 0);
        BlockHitResult belowHit = client.world.raycast(new RaycastContext(
            pos, belowEnd,
            RaycastContext.ShapeType.COLLIDER,
            RaycastContext.FluidHandling.NONE,
            player
        ));
        if (belowHit.getType() == HitResult.Type.BLOCK) {
            double belowDist = pos.y - belowHit.getPos().y;
            if (belowDist < clearance) {
                maxThreat = Math.max(maxThreat, (1.0 - belowDist / clearance) * 0.7);
            }
        }

        return Math.min(1.0, maxThreat);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
