package net.kdt.pojavlaunch.modloaders;

import com.kdt.mcgui.ProgressLayout;
import com.google.gson.JsonSyntaxException;

import net.kdt.pojavlaunch.JMinecraftVersionList;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.mirrors.DownloadMirror;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;
import net.kdt.pojavlaunch.utils.DownloadUtils;
import net.kdt.pojavlaunch.utils.FileUtils;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;

public class FabriclikeDownloadTask implements Runnable, Tools.DownloaderFeedback{
    private final ModloaderDownloadListener mModloaderDownloadListener;
    private final FabriclikeUtils mUtils;
    private final String mGameVersion;
    private final String mLoaderVersion;
    private final boolean mCreateProfile;
    public FabriclikeDownloadTask(ModloaderDownloadListener modloaderDownloadListener, FabriclikeUtils utils, String mGameVersion, String mLoaderVersion, boolean mCreateProfile) {
        this.mModloaderDownloadListener = modloaderDownloadListener;
        this.mUtils = utils;
        this.mGameVersion = mGameVersion;
        this.mLoaderVersion = mLoaderVersion;
        this.mCreateProfile = mCreateProfile;
    }

    @Override
    public void run() {
        ProgressKeeper.submitProgress(ProgressLayout.INSTALL_MODPACK, 0, R.string.fabric_dl_progress);
        try {
            if(runCatching()) mModloaderDownloadListener.onDownloadFinished(null);
            else mModloaderDownloadListener.onDataNotAvailable();
        }catch (IOException e) {
            mModloaderDownloadListener.onDownloadError(e);
        }
        ProgressLayout.clearProgress(ProgressLayout.INSTALL_MODPACK);
    }

    private boolean runCatching() throws IOException{
        String fabricJson = DownloadUtils.downloadString(mUtils.createJsonDownloadUrl(mGameVersion, mLoaderVersion));
        String versionId;
        String sourceVersionId;
        try {
            JSONObject fabricJsonObject = new JSONObject(fabricJson);
            versionId = fabricJsonObject.getString("id");
            sourceVersionId = fabricJsonObject.optString("inheritsFrom", "");
        }catch (JSONException e) {
            throw new IOException("Invalid " + mUtils.getName() + " version metadata", e);
        }

        if (!sourceVersionId.isEmpty() && !sourceVersionId.equals(mGameVersion)) {
            throw new IOException(mUtils.getName() + " metadata targets " + sourceVersionId
                    + " instead of Minecraft " + mGameVersion);
        }
        if (!sourceVersionId.isEmpty()) {
            ensureMinecraftVersionJson(sourceVersionId);
        }
        File versionJsonFile = getVersionJsonFile(versionId);
        File versionJsonDir = versionJsonFile.getParentFile();
        FileUtils.ensureDirectory(versionJsonDir);
        Tools.write(versionJsonFile.getAbsolutePath(), fabricJson);
        if(mCreateProfile) {
            LauncherProfiles.load();
            MinecraftProfile fabricProfile = new MinecraftProfile();
            fabricProfile.lastVersionId = versionId;
            fabricProfile.name = mUtils.getName();
            fabricProfile.icon = mUtils.getIconName();
            LauncherProfiles.insertMinecraftProfile(fabricProfile);
            LauncherProfiles.write();
        }
        return true;
    }

    public static void ensureMinecraftVersionJson(String versionId) throws IOException {
        File sourceJsonFile = getVersionJsonFile(versionId);
        if (isValidVersionJson(sourceJsonFile, versionId)) return;

        JMinecraftVersionList.Version sourceVersion = findVersion(versionId);
        if (sourceVersion == null || !Tools.isValidString(sourceVersion.url)) {
            throw new IOException("Minecraft version metadata is unavailable for " + versionId
                    + ". Refresh the version list and try again.");
        }

        if (sourceJsonFile.exists() && !sourceJsonFile.delete()) {
            throw new IOException("Unable to replace invalid Minecraft metadata for " + versionId);
        }
        FileUtils.ensureParentDirectory(sourceJsonFile);
        try {
            DownloadUtils.ensureSha1(sourceJsonFile, sourceVersion.sha1, () -> {
                DownloadMirror.downloadFileMirrored(
                        DownloadMirror.DOWNLOAD_CLASS_METADATA,
                        sourceVersion.url,
                        sourceJsonFile);
                return null;
            });
        } catch (DownloadUtils.SHA1VerificationException e) {
            throw new IOException("Minecraft version metadata verification failed for " + versionId, e);
        }

        if (!isValidVersionJson(sourceJsonFile, versionId)) {
            sourceJsonFile.delete();
            throw new IOException("Downloaded Minecraft version metadata is invalid for " + versionId);
        }
    }

    private static JMinecraftVersionList.Version findVersion(String versionId) throws IOException {
        JMinecraftVersionList versionList =
                (JMinecraftVersionList) ExtraCore.getValue(ExtraConstants.RELEASE_TABLE);
        JMinecraftVersionList.Version version = findVersion(versionList, versionId);
        if (version != null) return version;

        try {
            versionList = Tools.GLOBAL_GSON.fromJson(
                    DownloadUtils.downloadString(LauncherPreferences.PREF_VERSION_REPOS),
                    JMinecraftVersionList.class);
        } catch (JsonSyntaxException e) {
            throw new IOException("Minecraft version manifest is invalid", e);
        }
        return findVersion(versionList, versionId);
    }

    private static JMinecraftVersionList.Version findVersion(
            JMinecraftVersionList versionList, String versionId) {
        if (versionList == null || versionList.versions == null) return null;
        for (JMinecraftVersionList.Version version : versionList.versions) {
            if (versionId.equals(version.id)) return version;
        }
        return null;
    }

    private static boolean isValidVersionJson(File file, String versionId) {
        if (!file.isFile() || file.length() == 0) return false;
        try {
            JMinecraftVersionList.Version version = Tools.GLOBAL_GSON.fromJson(
                    Tools.read(file), JMinecraftVersionList.Version.class);
            return version != null && versionId.equals(version.id);
        } catch (IOException | JsonSyntaxException e) {
            return false;
        }
    }

    private static File getVersionJsonFile(String versionId) throws IOException {
        if (!Tools.isValidString(versionId)
                || !versionId.matches("[A-Za-z0-9._-]+")
                || versionId.contains("..")) {
            throw new IOException("Invalid Minecraft version identifier: " + versionId);
        }
        File versionsDirectory = new File(Tools.DIR_HOME_VERSION).getCanonicalFile();
        File versionDirectory = new File(versionsDirectory, versionId).getCanonicalFile();
        if (versionDirectory.getParentFile() == null
                || !versionDirectory.getParentFile().equals(versionsDirectory)) {
            throw new IOException("Minecraft version path is outside the versions directory");
        }
        return new File(versionDirectory, versionId + ".json");
    }

    @Override
    public void updateProgress(int curr, int max) {
        int progress100 = max <= 0 ? 0 : (int)(((float)curr / (float)max)*100f);
        ProgressKeeper.submitProgress(ProgressLayout.INSTALL_MODPACK, progress100, R.string.fabric_dl_progress, mUtils.getName());
    }
}
