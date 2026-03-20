package com.elytrastabilizer;

public class ElytraConfig {
    public static boolean enabled           = false;
    public static double  targetAltitude    = 200.0;
    public static double  stabilizeStrength = 0.6;
    public static int     lookAheadBlocks   = 24;
    public static int     clearanceBlocks   = 6;
    public static double  avoidanceStrength = 1.2;
    public static boolean showPath          = true;
    public static int     pathPoints        = 60;
    public static int     pathRecalcInterval = 5;

    // Runtime state
    public static double  currentPitchAdjust = 0.0;
    public static boolean avoidingTerrain    = false;
    public static boolean freeLookActive     = false; // NEW: set by controller each tick
    public static String  statusLine         = "";
}
