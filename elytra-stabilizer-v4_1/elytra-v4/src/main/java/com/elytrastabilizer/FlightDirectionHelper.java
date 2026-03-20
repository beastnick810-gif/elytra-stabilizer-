package com.elytrastabilizer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Provides the player's actual flight direction regardless of camera mode.
 *
 * The problem with free look:
 *   - player.getRotationVector()  → uses player.getPitch() / player.getYaw()
 *   - In free look (F5, Perspective mods, Camera mods), the CAMERA yaw/pitch
 *     detach from the player body yaw/pitch.
 *   - player.bodyYaw and player.getPitch() stay tied to MOVEMENT, not the camera.
 *   - So we must use player.bodyYaw + a velocity-derived pitch instead of
 *     the camera's look vector.
 *
 * Solution:
 *   - Horizontal direction  → derived from player.bodyYaw (always movement-aligned)
 *   - Vertical direction    → derived from current velocity vector (most accurate)
 *     with a fallback to player.getPitch() if velocity is near zero
 *
 * This means terrain raycasts and path simulation always go where the player
 * is actually flying, not where they're looking with free-look.
 */
public class FlightDirectionHelper {

    /**
     * Returns the normalized flight direction vector based on actual movement.
     * Safe to call from the render thread (reads only immutable snapshot fields).
     */
    public static Vec3d getFlightDirection(ClientPlayerEntity player) {
        Vec3d vel = player.getVelocity();
        double speed = vel.length();

        if (speed > 0.05) {
            // Velocity is reliable — derive direction directly from it
            return vel.normalize();
        }

        // Fallback: construct from body yaw + pitch
        // bodyYaw is always the movement yaw, even in free look
        return bodyYawPitchToVec(player.bodyYaw, player.getPitch());
    }

    /**
     * Returns only the horizontal component of flight direction (for yaw-based logic).
     */
    public static Vec3d getFlightDirectionHorizontal(ClientPlayerEntity player) {
        Vec3d vel = player.getVelocity();
        double hSpeed = vel.horizontalLength();

        if (hSpeed > 0.05) {
            return new Vec3d(vel.x / hSpeed, 0, vel.z / hSpeed);
        }

        float yawRad = (float) Math.toRadians(player.bodyYaw);
        return new Vec3d(-MathHelper.sin(yawRad), 0, MathHelper.cos(yawRad));
    }

    /**
     * Returns the pitch angle (degrees) of actual flight, not camera.
     * Positive = descending, negative = ascending (Minecraft convention).
     */
    public static float getFlightPitch(ClientPlayerEntity player) {
        Vec3d vel = player.getVelocity();
        double speed = vel.length();

        if (speed > 0.05) {
            // atan2: angle below horizontal, converted to MC pitch convention
            double pitchRad = Math.asin(MathHelper.clamp(-vel.y / speed, -1.0, 1.0));
            return (float) Math.toDegrees(pitchRad); // negative = nose up
        }

        return player.getPitch();
    }

    /**
     * Returns the body yaw of the player — always movement-aligned,
     * unaffected by free look or perspective toggle.
     */
    public static float getBodyYaw(ClientPlayerEntity player) {
        return player.bodyYaw;
    }

    /**
     * Constructs a direction vector from body yaw + pitch angles.
     */
    public static Vec3d bodyYawPitchToVec(float yawDeg, float pitchDeg) {
        double yawRad   = Math.toRadians(yawDeg);
        double pitchRad = Math.toRadians(pitchDeg);
        double cosP = Math.cos(pitchRad);
        return new Vec3d(
            -Math.sin(yawRad) * cosP,
            -Math.sin(pitchRad),
             Math.cos(yawRad) * cosP
        ).normalize();
    }

    /**
     * True if a perspective/free-look mod or F5 has decoupled the camera
     * from the player body. Detected by comparing camera yaw to body yaw.
     */
    public static boolean isFreeLookActive(MinecraftClient mc, ClientPlayerEntity player) {
        if (mc.gameRenderer == null || mc.gameRenderer.getCamera() == null) return false;
        // Camera yaw in MC uses a different sign convention — compare magnitude
        float camYaw = mc.gameRenderer.getCamera().getYaw();
        float bodyYaw = player.bodyYaw;
        // Normalize both to [0, 360)
        camYaw  = ((camYaw  % 360) + 360) % 360;
        bodyYaw = ((bodyYaw % 360) + 360) % 360;
        float diff = Math.abs(camYaw - bodyYaw);
        if (diff > 180) diff = 360 - diff;
        return diff > 5.0f; // more than 5° difference = free look is active
    }
}
