package com.vores.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import net.kdt.pojavlaunch.Architecture;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.utils.MCOptionUtils;

import java.io.File;

/** Performance presets. "auto" picks a preset from the device's RAM and CPU core count. */
public final class PerformanceProfile {
    public static final String KEY = "perf_profile";
    private static final String TAG = "PerformanceProfile";

    private PerformanceProfile() {}

    /** Turns "auto" into low / balanced / high for this device. */
    public static String resolve(Context context, String profile) {
        if (!"auto".equals(profile)) return profile;
        int ram = Tools.getTotalDeviceMemory(context);
        int cores = Runtime.getRuntime().availableProcessors();
        if (ram < 4500 || cores < 6 || Architecture.is32BitsDevice()) return "low";
        if (ram >= 7500 && cores >= 8) return "high";
        return "balanced";
    }

    /** Saves the preset into the launcher settings. Returns {ramMb, resolutionPercent}. */
    public static int[] apply(Context context, String profile) {
        String tier = resolve(context, profile);
        int total = Tools.getTotalDeviceMemory(context);
        double share; int min, max, resolution; boolean sustained;
        switch (tier) {
            case "low":  share = 0.30; min = 768;  max = 1280; resolution = 60;  sustained = true;  break;
            case "high": share = 0.40; min = 1536; max = 3072; resolution = 100; sustained = false; break;
            default:     share = 0.35; min = 1024; max = 2048; resolution = 80;  sustained = true;  break;
        }
        if (Architecture.is32BitsDevice()) max = Math.min(max, 696);
        int ram = (int) Math.max(Math.min(min, 696), Math.min(max, total * share));
        ram = ram / 64 * 64;

        int increment = context.getResources().getInteger(R.integer.resolution_seekbar_increment);
        int minRes = context.getResources().getInteger(R.integer.resolution_seekbar_min);
        resolution = Math.max(minRes, Math.round(resolution / (float) increment) * increment);

        SharedPreferences prefs = LauncherPreferences.DEFAULT_PREF;
        prefs.edit().putString(KEY, profile).putInt("allocation", ram)
                .putInt("resolutionRatio", resolution).putBoolean("sustainedPerformance", sustained).apply();
        LauncherPreferences.PREF_RAM_ALLOCATION = ram;
        LauncherPreferences.PREF_SCALE_FACTOR = resolution / 100f;
        LauncherPreferences.PREF_SUSTAINED_PERFORMANCE = sustained;
        return new int[]{ram, resolution};
    }

    /** First start: choose the automatic preset unless the user already tuned RAM by hand. */
    public static void applyFirstRun(Context context) {
        SharedPreferences prefs = LauncherPreferences.DEFAULT_PREF;
        if (prefs == null || prefs.contains(KEY)) return;
        if (!prefs.contains("allocation")) apply(context, "auto");
        else prefs.edit().putString(KEY, "auto").apply();
    }

    /** Writes render distance etc. into options.txt once per game folder and preset. */
    public static void applyGameOptions(Context context, File gameDir) {
        try {
            SharedPreferences prefs = LauncherPreferences.DEFAULT_PREF;
            String tier = resolve(context, prefs.getString(KEY, "auto"));
            String marker = "perfOpts:" + gameDir.getAbsolutePath();
            if (tier.equals(prefs.getString(marker, null))) return;
            if (!gameDir.exists() && !gameDir.mkdirs()) return;
            MCOptionUtils.load(gameDir.getAbsolutePath());
            switch (tier) {
                case "low":
                    MCOptionUtils.set("renderDistance", "6");
                    MCOptionUtils.set("simulationDistance", "5");
                    MCOptionUtils.set("particles", "1");
                    MCOptionUtils.set("entityShadows", "false");
                    break;
                case "high":
                    MCOptionUtils.set("renderDistance", "12");
                    MCOptionUtils.set("simulationDistance", "8");
                    break;
                default:
                    MCOptionUtils.set("renderDistance", "8");
                    MCOptionUtils.set("simulationDistance", "6");
                    break;
            }
            MCOptionUtils.save();
            prefs.edit().putString(marker, tier).apply();
        } catch (Throwable t) {
            Log.w(TAG, "Could not apply game options", t);
        }
    }
}
