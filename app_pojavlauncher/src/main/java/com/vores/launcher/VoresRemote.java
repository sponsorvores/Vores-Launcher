package com.vores.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import net.kdt.pojavlaunch.BuildConfig;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Reads a small JSON file (see vores-config.json) from the URL in R.string.vores_config_url:
 * {"version": "1.3.0", "download": "https://...", "notes": "...", "pack": "https://.../pack.zip"}
 * Used for the update notice and the one-tap server pack.
 */
public final class VoresRemote {
    private static final String KEY_LAST_CHECK = "vores_last_update_check";
    private static final long CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L;

    private VoresRemote() {}

    private static JSONObject fetchConfig(Context context) throws Exception {
        String url = context.getString(R.string.vores_config_url).trim();
        if (!url.startsWith("https://")) return null;
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(8000);
        con.setReadTimeout(8000);
        try (InputStream in = con.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int r;
            while ((r = in.read(buf)) != -1 && out.size() < 262144) out.write(buf, 0, r);
            return new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
        } finally {
            con.disconnect();
        }
    }

    private static boolean isNewer(String latest, String current) {
        int[] a = parse(latest), b = parse(current);
        for (int i = 0; i < 3; i++) {
            if (a[i] != b[i]) return a[i] > b[i];
        }
        return false;
    }

    private static int[] parse(String version) {
        int[] result = new int[3];
        if (version == null) return result;
        String[] parts = version.split("-")[0].split("\\.");
        for (int i = 0; i < 3 && i < parts.length; i++) {
            try { result[i] = Integer.parseInt(parts[i].trim()); } catch (NumberFormatException ignored) { }
        }
        return result;
    }

    /** Background check, at most every 12 hours. Silent when offline or when no URL is set. */
    public static void checkForUpdate(AppCompatActivity activity) {
        SharedPreferences prefs = LauncherPreferences.DEFAULT_PREF;
        long now = System.currentTimeMillis();
        if (prefs == null || now - prefs.getLong(KEY_LAST_CHECK, 0L) < CHECK_INTERVAL_MS) return;
        if (!activity.getString(R.string.vores_config_url).trim().startsWith("https://")) return;
        Thread thread = new Thread(() -> {
            try {
                JSONObject config = fetchConfig(activity);
                if (config == null) return;
                prefs.edit().putLong(KEY_LAST_CHECK, now).apply();
                String latest = config.optString("version");
                String link = config.optString("download");
                if (!isNewer(latest, BuildConfig.VERSION_NAME) || !link.startsWith("https://")) return;
                String notes = config.optString("notes");
                activity.runOnUiThread(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    String message = activity.getString(R.string.update_message, latest)
                            + (notes.isEmpty() ? "" : "\n\n" + notes);
                    new AlertDialog.Builder(activity)
                            .setTitle(R.string.update_title)
                            .setMessage(message)
                            .setPositiveButton(R.string.update_download, (d, w) -> Tools.openURL(activity, link))
                            .setNegativeButton(R.string.update_later, null)
                            .show();
                });
            } catch (Exception ignored) {
                // offline or bad config: stay quiet
            }
        }, "vores-update");
        thread.setDaemon(true);
        thread.start();
    }

    /** Downloads the pack zip from the config and unpacks it into the selected profile's game folder. */
    public static void installServerPack(AppCompatActivity activity) {
        if (!activity.getString(R.string.vores_config_url).trim().startsWith("https://")) {
            Toast.makeText(activity, R.string.server_pack_not_set, Toast.LENGTH_LONG).show();
            return;
        }
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setMessage(R.string.server_pack_busy).setCancelable(false).show();
        Thread thread = new Thread(() -> {
            int result = R.string.server_pack_failed;
            File zip = new File(activity.getCacheDir(), "vores-pack.zip");
            try {
                JSONObject config = fetchConfig(activity);
                String pack = config == null ? "" : config.optString("pack");
                if (!pack.startsWith("https://")) {
                    result = R.string.server_pack_not_set;
                } else {
                    download(pack, zip);
                    LauncherProfiles.load();
                    File gameDir = Tools.getGameDirPath(LauncherProfiles.getCurrentProfile());
                    unzip(zip, gameDir);
                    result = R.string.server_pack_done;
                }
            } catch (Exception ignored) {
                result = R.string.server_pack_failed;
            } finally {
                //noinspection ResultOfMethodCallIgnored
                zip.delete();
            }
            int message = result;
            activity.runOnUiThread(() -> {
                if (dialog.isShowing()) dialog.dismiss();
                if (!activity.isFinishing()) Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
            });
        }, "vores-pack");
        thread.setDaemon(true);
        thread.start();
    }

    private static void download(String url, File target) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(10000);
        con.setReadTimeout(20000);
        try (InputStream in = con.getInputStream(); OutputStream out = new FileOutputStream(target)) {
            byte[] buf = new byte[32768];
            int r;
            while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
        } finally {
            con.disconnect();
        }
    }

    private static void unzip(File zip, File targetDir) throws IOException {
        if (!targetDir.exists() && !targetDir.mkdirs()) throw new IOException("no target dir");
        String root = targetDir.getCanonicalPath() + File.separator;
        try (ZipInputStream in = new ZipInputStream(new FileInputStream(zip))) {
            ZipEntry entry;
            byte[] buf = new byte[32768];
            while ((entry = in.getNextEntry()) != null) {
                File out = new File(targetDir, entry.getName());
                if (!out.getCanonicalPath().startsWith(root)) continue; // blocks ../ paths
                if (entry.isDirectory()) {
                    //noinspection ResultOfMethodCallIgnored
                    out.mkdirs();
                    continue;
                }
                File parent = out.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) continue;
                try (OutputStream os = new FileOutputStream(out)) {
                    int r;
                    while ((r = in.read(buf)) != -1) os.write(buf, 0, r);
                }
            }
        }
    }
}
