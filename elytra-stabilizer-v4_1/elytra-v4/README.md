# Elytra Stabilizer — Fabric 1.21.4

Automatically stabilizes elytra flight, avoids terrain, and renders a live flight path preview line in the world.

## Features

- **Altitude stabilization** — locks to a target Y level and gently corrects pitch to hold it
- **Terrain avoidance** — raycasts ahead at multiple angles; pitches up when obstacles detected
- **Flight path preview** — renders a curved coloured line showing where you'll fly (green → cyan → red at obstacles)
- **HUD overlay** — bottom-left panel showing speed, pitch, status, altitude target
- Works on **singleplayer and multiplayer**

## HUD

```
┌────────────────────────────────────┐
│ ✈ ELYTRA STABILIZER           [ON] │
│ Status: Stable  Y=215  Target=200  │
│ Speed: 1.42 b/t   Pitch: -8.0°    │
│ Target Y: 200  Path: ON  Clear: 6  │
└────────────────────────────────────┘
```

## Path Line Colors

| Color | Meaning |
|-------|---------|
| Green → Cyan | Safe predicted path |
| Orange | Active terrain avoidance zone |
| Red | Path hits solid terrain |

## Commands

| Command | Effect |
|---------|--------|
| `/elytra` | Toggle stabilizer on/off |
| `/elytra on` / `/elytra off` | Explicit toggle |
| `/elytra altitude here` | Lock target altitude to current Y |
| `/elytra altitude <y>` | Set specific target Y (e.g. `/elytra altitude 200`) |
| `/elytra strength <0.0–2.0>` | Stabilization aggressiveness (default 0.6) |
| `/elytra clearance <blocks>` | Min blocks above terrain (default 6) |
| `/elytra lookahead <blocks>` | How far ahead to scan for terrain (default 24) |
| `/elytra path` | Toggle path preview line |
| `/elytra status` | Print current config to chat |

## Typical Usage

1. Put on elytra, jump off a cliff or use a firework
2. Get to your desired cruising altitude
3. Run `/elytra` to enable — target altitude locks to your current Y
4. Fly! The stabilizer will hold your altitude and steer around terrain
5. Run `/elytra altitude here` mid-flight to update the target Y
6. Run `/elytra off` or `/elytra` to disable and fly manually

## How It Works

**Stabilization:** Each tick, computes `altitudeError = currentY - targetY`. Applies a proportional pitch correction (clamped ±30°) smoothed with a lerp to avoid jerkiness. Dead zone of ±2 blocks prevents micro-oscillation.

**Terrain avoidance:** Casts 4 rays forward at 0°/15°/30°/45° downward angles, plus one ray straight down for clearance. If any ray hits within `lookAheadBlocks`, computes a threat level (0–1) and pitches up proportionally, overriding altitude stabilization.

**Path preview:** Every 5 ticks, simulates the next 60 ticks of elytra physics (velocity + gravity + drag) using the stabilizer's adjusted pitch. Renders as a `RenderLayer.LINES` strip in world space.

## Build

```bash
./gradlew build
# → build/libs/elytra-stabilizer-1.0.0.jar
```

Requires Fabric Loader + Fabric API in `.minecraft/mods/`.
