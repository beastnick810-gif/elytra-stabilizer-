package com.elytrastabilizer;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.*;

/**
 * /elytra command interface.
 *
 *   /elytra                    toggle on/off
 *   /elytra on                 enable
 *   /elytra off                disable
 *   /elytra altitude <y>       set target altitude (or 'here' to use current Y)
 *   /elytra altitude here      lock to current Y
 *   /elytra strength <0-2>     set stabilization aggressiveness
 *   /elytra clearance <blk>    set terrain clearance in blocks
 *   /elytra lookahead <blk>    set how far ahead to scan for terrain
 *   /elytra path               toggle path preview line
 *   /elytra status             print current config
 */
public class ElytraCommand {

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(
            literal("elytra")
                // bare /elytra = toggle
                .executes(ctx -> toggle(ctx.getSource()))

                .then(literal("on").executes(ctx -> setEnabled(ctx.getSource(), true)))
                .then(literal("off").executes(ctx -> setEnabled(ctx.getSource(), false)))
                .then(literal("path").executes(ctx -> togglePath(ctx.getSource())))
                .then(literal("status").executes(ctx -> printStatus(ctx.getSource())))

                .then(literal("altitude")
                    .then(literal("here").executes(ctx -> setAltitudeHere(ctx.getSource())))
                    .then(argument("y", DoubleArgumentType.doubleArg(-64, 320))
                        .executes(ctx -> {
                            ElytraConfig.targetAltitude = DoubleArgumentType.getDouble(ctx, "y");
                            ctx.getSource().sendFeedback(Text.literal(
                                "\u00a7a[Elytra] Target altitude set to Y=" + ElytraConfig.targetAltitude));
                            return 1;
                        }))
                )

                .then(literal("strength")
                    .then(argument("value", DoubleArgumentType.doubleArg(0.0, 2.0))
                        .executes(ctx -> {
                            ElytraConfig.stabilizeStrength = DoubleArgumentType.getDouble(ctx, "value");
                            ctx.getSource().sendFeedback(Text.literal(
                                "\u00a7a[Elytra] Stabilize strength: " + ElytraConfig.stabilizeStrength));
                            return 1;
                        }))
                )

                .then(literal("clearance")
                    .then(argument("blocks", IntegerArgumentType.integer(2, 32))
                        .executes(ctx -> {
                            ElytraConfig.clearanceBlocks = IntegerArgumentType.getInteger(ctx, "blocks");
                            ctx.getSource().sendFeedback(Text.literal(
                                "\u00a7a[Elytra] Clearance: " + ElytraConfig.clearanceBlocks + " blocks"));
                            return 1;
                        }))
                )

                .then(literal("lookahead")
                    .then(argument("blocks", IntegerArgumentType.integer(4, 64))
                        .executes(ctx -> {
                            ElytraConfig.lookAheadBlocks = IntegerArgumentType.getInteger(ctx, "blocks");
                            ctx.getSource().sendFeedback(Text.literal(
                                "\u00a7a[Elytra] Look-ahead: " + ElytraConfig.lookAheadBlocks + " blocks"));
                            return 1;
                        }))
                )
        );
    }

    private static int toggle(FabricClientCommandSource source) {
        return setEnabled(source, !ElytraConfig.enabled);
    }

    private static int setEnabled(FabricClientCommandSource source, boolean on) {
        ElytraConfig.enabled = on;
        if (on) {
            // Lock altitude to current Y on enable
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                ElytraConfig.targetAltitude = mc.player.getY();
                source.sendFeedback(Text.literal(
                    "\u00a7a[Elytra] Stabilizer ON. Target altitude locked to Y=" +
                    String.format("%.1f", ElytraConfig.targetAltitude) +
                    ". Use \u00a7e/elytra altitude <y>\u00a7a to change."));
            }
        } else {
            source.sendFeedback(Text.literal("\u00a7c[Elytra] Stabilizer OFF."));
        }
        return 1;
    }

    private static int setAltitudeHere(FabricClientCommandSource source) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            ElytraConfig.targetAltitude = mc.player.getY();
            source.sendFeedback(Text.literal(
                "\u00a7a[Elytra] Target altitude locked to current Y=" +
                String.format("%.1f", ElytraConfig.targetAltitude)));
        }
        return 1;
    }

    private static int togglePath(FabricClientCommandSource source) {
        ElytraConfig.showPath = !ElytraConfig.showPath;
        source.sendFeedback(Text.literal(
            "\u00a7a[Elytra] Path preview: " + (ElytraConfig.showPath ? "\u00a7aON" : "\u00a7cOFF")));
        return 1;
    }

    private static int printStatus(FabricClientCommandSource source) {
        source.sendFeedback(Text.literal("\u00a76--- Elytra Stabilizer Config ---"));
        source.sendFeedback(Text.literal("\u00a77Enabled:      \u00a7f" + ElytraConfig.enabled));
        source.sendFeedback(Text.literal("\u00a77Target Y:     \u00a7f" + ElytraConfig.targetAltitude));
        source.sendFeedback(Text.literal("\u00a77Strength:     \u00a7f" + ElytraConfig.stabilizeStrength));
        source.sendFeedback(Text.literal("\u00a77Clearance:    \u00a7f" + ElytraConfig.clearanceBlocks + " blocks"));
        source.sendFeedback(Text.literal("\u00a77Look-ahead:   \u00a7f" + ElytraConfig.lookAheadBlocks + " blocks"));
        source.sendFeedback(Text.literal("\u00a77Path preview: \u00a7f" + ElytraConfig.showPath));
        return 1;
    }
}
