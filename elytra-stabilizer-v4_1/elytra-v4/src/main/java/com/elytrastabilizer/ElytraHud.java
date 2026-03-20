package com.elytrastabilizer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

/**
 * Bottom-left HUD. Now also shows a FREE LOOK indicator so the player
 * knows the stabilizer is tracking body direction, not camera direction.
 */
public class ElytraHud {

    private static final int PADDING    = 4;
    private static final int LINE_H     = 10;
    private static final int PANEL_W    = 220;

    private static final int COL_BG     = 0xBB000000;
    private static final int COL_HEADER = 0xDD1A2A1A;
    private static final int COL_ACCENT = 0xFF44CC44;
    private static final int COL_TITLE  = 0xFFCCFFCC;
    private static final int COL_VALUE  = 0xFFEEEEEE;
    private static final int COL_WARN   = 0xFFFF8844;
    private static final int COL_OK     = 0xFF44FF88;
    private static final int COL_HINT   = 0xFF888888;
    private static final int COL_FREE   = 0xFF88DDFF; // free-look indicator color

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        if (!ElytraConfig.enabled && !mc.player.isFallFlying()) return;

        ClientPlayerEntity player = mc.player;
        TextRenderer tr = mc.textRenderer;

        int screenH  = mc.getWindow().getScaledHeight();
        int rows     = 4;
        int panelH   = PADDING + rows * LINE_H + PADDING + 2;
        int panelX   = 6;
        int panelY   = screenH - panelH - 40;

        // Background
        ctx.fill(panelX, panelY, panelX + PANEL_W, panelY + panelH, COL_BG);
        ctx.fill(panelX, panelY, panelX + PANEL_W, panelY + PADDING + LINE_H + PADDING, COL_HEADER);
        ctx.fill(panelX, panelY, panelX + 2, panelY + panelH, COL_ACCENT);

        int x = panelX + PADDING + 2;
        int y = panelY + PADDING;

        // ── Header ──────────────────────────────────────────────────────────
        ctx.drawText(tr, Text.literal("\u2708 ELYTRA STABILIZER"), x, y, COL_TITLE, true);
        String toggle = ElytraConfig.enabled ? "\u00a7a[ON]" : "\u00a7c[OFF]";
        ctx.drawText(tr, Text.literal(toggle),
            panelX + PANEL_W - tr.getWidth("[ON]") - PADDING, y, COL_VALUE, true);
        y += LINE_H + 2;

        // ── Status + free-look indicator ─────────────────────────────────────
        String freeLookTag = ElytraConfig.freeLookActive ? " \u00a7b[FREE LOOK]" : "";
        if (!player.isFallFlying()) {
            ctx.drawText(tr, Text.literal("\u00a77Not gliding" + freeLookTag), x, y, COL_VALUE, false);
        } else if (ElytraConfig.avoidingTerrain) {
            ctx.drawText(tr, Text.literal("\u00a7c" + ElytraConfig.statusLine + freeLookTag), x, y, COL_WARN, true);
        } else {
            ctx.drawText(tr, Text.literal("\u00a7a" + ElytraConfig.statusLine + freeLookTag), x, y, COL_OK, false);
        }
        y += LINE_H;

        // ── Speed & pitch ────────────────────────────────────────────────────
        Vec3d vel = player.getVelocity();
        float flightPitch = FlightDirectionHelper.getFlightPitch(player);
        double hSpeed = vel.horizontalLength();
        ctx.drawText(tr, Text.literal(String.format(
            "\u00a77Speed: \u00a7e%.2f b/t  \u00a77Pitch: \u00a7e%.1f\u00b0  \u00a77Body\u2192",
            hSpeed, flightPitch)), x, y, COL_VALUE, false);
        y += LINE_H;

        // ── Target altitude & path ───────────────────────────────────────────
        ctx.drawText(tr, Text.literal(String.format(
            "\u00a77Target Y: \u00a7b%.0f  \u00a77Path: %s  \u00a77Clear: \u00a7b%d blk",
            ElytraConfig.targetAltitude,
            ElytraConfig.showPath ? "\u00a7aON" : "\u00a7cOFF",
            ElytraConfig.clearanceBlocks)), x, y, COL_VALUE, false);
    }
}
