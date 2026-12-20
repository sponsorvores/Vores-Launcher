package net.kdt.pojavlaunch.tasks;


import static net.kdt.pojavlaunch.Architecture.archAsString;
import static net.kdt.pojavlaunch.Architecture.archAsStringAndroid;
import static net.kdt.pojavlaunch.Architecture.getDeviceArchitecture;
import static net.kdt.pojavlaunch.PojavApplication.sExecutorService;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;
import android.widget.Toast;

import com.kdt.mcgui.ProgressLayout;

import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.multirt.MultiRTUtils;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;

import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

public class AsyncAssetManager {

    private AsyncAssetManager(){}

    /**
     * Attempt to install the java 8 runtime, if necessary
     * @param am App context
     */
    public static void unpackRuntime(AssetManager am) {
        /* Check if JRE is included */
        String rt_version = null;
        String current_rt_version = MultiRTUtils.readInternalRuntimeVersion("Internal");
        try {
            rt_version = Tools.read(am.open("components/jre/version"));
        } catch (IOException e) {
            Log.e("JREAuto", "JRE was not included on this APK.", e);
        }
        String exactJREName = MultiRTUtils.getExactJreName(8);
        if(current_rt_version == null && exactJREName != null && !exactJREName.equals("Internal")/*this clause is for when the internal runtime is goofed*/) return;
        if(rt_version == null) return;
        if(rt_version.equals(current_rt_version)) return;

        // Install the runtime in an async manner, hope for the best
        String finalRt_version = rt_version;
        sExecutorService.execute(() -> {

            try {
                MultiRTUtils.installRuntimeNamedBinpack(
                        am.open("components/jre/universal.tar.xz"),
                        am.open("components/jre/bin-" + archAsString(Tools.DEVICE_ARCHITECTURE) + ".tar.xz"),
                        "Internal", finalRt_version);
                MultiRTUtils.postPrepare("Internal");
            }catch (IOException e) {
                Log.e("JREAuto", "Internal JRE unpack failed", e);
            }
        });
    }

    /** Unpack single files, with no regard to version tracking */
    public static void unpackSingleFiles(Context ctx){
        ProgressLayout.setProgress(ProgressLayout.EXTRACT_SINGLE_FILES, 0);
        sExecutorService.execute(() -> {
            try {
                unpackSingleFilesNow(ctx);
            } catch (IOException e) {
                Log.e("AsyncAssetManager", "Failed to unpack critical files", e);
                Tools.showErrorRemote(ctx.getString(R.string.global_error), e);
            }
            ProgressLayout.clearProgress(ProgressLayout.EXTRACT_SINGLE_FILES);
        });
    }

    public static void unpackStartupFiles(Context ctx, Runnable onComplete) {
        ProgressLayout.setProgress(ProgressLayout.EXTRACT_SINGLE_FILES, 0);
        ProgressLayout.setProgress(ProgressLayout.EXTRACT_COMPONENTS, 0);
        sExecutorService.execute(() -> {
            try {
                unpackSingleFilesNow(ctx);
                unpackComponentsNow(ctx);
                Tools.runOnUiThread(onComplete);
            } catch (IOException e) {
                Log.e("AsyncAssetManager", "Failed to prepare launcher files", e);
                Tools.showErrorRemote(ctx.getString(R.string.global_error), e);
            } finally {
                ProgressLayout.clearProgress(ProgressLayout.EXTRACT_SINGLE_FILES);
                ProgressLayout.clearProgress(ProgressLayout.EXTRACT_COMPONENTS);
            }
        });
    }

    private static void unpackSingleFilesNow(Context ctx) throws IOException {
        Tools.copyAssetFile(ctx, "options.txt", Tools.DIR_GAME_NEW, false);

        File defaultControlFile = new File(Tools.CTRLDEF_FILE);
        File updatedControlFile = new File(Tools.CTRLMAP_PATH, "new_default.json");
        String assetSha1;
        try (InputStream is = ctx.getAssets().open("default.json")) {
            assetSha1 = org.apache.commons.codec.binary.Hex.encodeHexString(
                    org.apache.commons.codec.digest.DigestUtils.sha1(is));
        }

        if (!defaultControlFile.isFile()) {
            Tools.copyAssetFile(ctx, "default.json", Tools.CTRLMAP_PATH, false);
        } else if (!Tools.compareSHA1(defaultControlFile, assetSha1) && !updatedControlFile.exists()) {
            Tools.copyAssetFile(ctx, "default.json", Tools.CTRLMAP_PATH, "new_default.json", false);
        }

        Tools.copyAssetFile(ctx, "launcher_profiles.json", Tools.DIR_GAME_NEW, false);
        Tools.copyAssetFile(ctx, "resolv.conf", Tools.DIR_DATA, false);
    }

    public static void unpackComponents(Context ctx){
        ProgressLayout.setProgress(ProgressLayout.EXTRACT_COMPONENTS, 0);
        sExecutorService.execute(() -> {
            try {
                unpackComponentsNow(ctx);
            } catch (IOException e) {
                Log.e("AsyncAssetManager", "Failed to unpack components !",e );
                Tools.showErrorRemote(ctx.getString(R.string.global_error), e);
            }
            ProgressLayout.clearProgress(ProgressLayout.EXTRACT_COMPONENTS);
        });
    }

    private static void unpackComponentsNow(Context ctx) throws IOException {
        unpackComponent(ctx, "caciocavallo", false);
        unpackComponent(ctx, "caciocavallo17", false);
        unpackLwjglNatives(ctx);
        unpackComponent(ctx, "lwjgl3/3.3.3", false);
        unpackComponent(ctx, "lwjgl3/3.4.1", false);
        unpackComponent(ctx, "security", true);
        unpackComponent(ctx, "arc_dns_injector", true);
        unpackComponent(ctx, "MioLibPatcher", true);
        unpackComponent(ctx, "forge_installer", true);
    }
    // Piggybacks off of the java modules extracting later to use their version files for update checks
    // This is indeed prone to breaking.
    private static void unpackLwjglNatives(Context ctx) throws IOException {
        AssetManager am = ctx.getAssets();
        String rootDir = Tools.DIR_DATA;
        String sArch = archAsStringAndroid(getDeviceArchitecture());

        String[] lwjglVersions = {"3.3.3", "3.4.1"};
        for (String lwjglVer : lwjglVersions) {
            File versionFile = new File(Tools.DIR_GAME_HOME + String.format("/lwjgl3/%s/version", lwjglVer));
            String pathToLwjglNatives = String.format("lwjgl-%s-natives/", lwjglVer) + sArch;

            boolean shouldUpdate = true;
            try (InputStream is = am.open("components/lwjgl3/" + lwjglVer + "/version")) {
                if (versionFile.exists()) {
                    try (FileInputStream fis = new FileInputStream(versionFile)) {
                        String release1 = Tools.read(is);
                        String release2 = Tools.read(fis);
                        if (release1.equals(release2)) shouldUpdate = false;
                    }
                }
            }

            if (shouldUpdate) {
                Log.i("UnpackLwjgl", lwjglVer + " was installed manually, or does not exist, unpacking new...");
                String[] fileList = am.list("components/" + pathToLwjglNatives);
                for (String fileName : fileList) {
                    Tools.copyAssetFile(ctx, "components/" + pathToLwjglNatives + "/" + fileName, rootDir + "/" + pathToLwjglNatives, true);
                }
            } else {
                Log.i("UnpackLwjgl", lwjglVer + " is up-to-date with the launcher, continuing...");
            }
        }
    }

    private static void unpackComponent(Context ctx, String component, boolean privateDirectory) throws IOException {
        AssetManager am = ctx.getAssets();
        String rootDir = privateDirectory ? Tools.DIR_DATA : Tools.DIR_GAME_HOME;

        File versionFile = new File(rootDir + "/" + component + "/version");
        try (InputStream is = am.open("components/" + component + "/version")) {
            if(!versionFile.exists()) {
                if (versionFile.getParentFile().exists() && versionFile.getParentFile().isDirectory()) {
                    FileUtils.deleteDirectory(versionFile.getParentFile());
                }
                versionFile.getParentFile().mkdir();

                Log.i("UnpackPrep", component + ": Pack was installed manually, or does not exist, unpacking new...");
                String[] fileList = am.list("components/" + component);
                for(String s : fileList) {
                    Tools.copyAssetFile(ctx, "components/" + component + "/" + s, rootDir + "/" + component, true);
                }
            } else {
                String release1 = Tools.read(is);
                String release2;
                try (FileInputStream fis = new FileInputStream(versionFile)) {
                    release2 = Tools.read(fis);
                }
                if (!release1.equals(release2)) {
                    if (versionFile.getParentFile().exists() && versionFile.getParentFile().isDirectory()) {
                        FileUtils.deleteDirectory(versionFile.getParentFile());
                    }
                    versionFile.getParentFile().mkdir();

                    String[] fileList = am.list("components/" + component);
                    for (String fileName : fileList) {
                        Tools.copyAssetFile(ctx, "components/" + component + "/" + fileName, rootDir + "/" + component, true);
                    }
                } else {
                    Log.i("UnpackPrep", component + ": Pack is up-to-date with the launcher, continuing...");
                }
            }
        }
    }
}
