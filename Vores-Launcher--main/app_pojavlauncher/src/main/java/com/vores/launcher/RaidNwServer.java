package com.vores.launcher;

import android.util.Log;

import net.kdt.pojavlaunch.Tools;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Adds the RaidNw server to servers.dat of every game directory that launches Minecraft 1.21 or newer. */
public final class RaidNwServer {
    private static final String TAG = "RaidNwServer";
    private static final String NAME = "RaidNw";
    private static final String IP = "raidnw.mcsh.io";
    private static final Pattern OLD_STYLE = Pattern.compile("(?<![\\d.])1\\.(\\d{1,2})(?![\\d])");
    private static final Pattern NEOFORGE = Pattern.compile("(?i)neoforge-(\\d+)\\.");
    private static final Pattern YEAR_STYLE = Pattern.compile("(?<![\\d.])(2[6-9]|[3-9]\\d)\\.\\d+");
    private static final Pattern SNAPSHOT = Pattern.compile("(?<!\\d)(\\d{2})w(\\d{2})[a-z]");
    private static final Pattern INHERITS = Pattern.compile("\"inheritsFrom\"\\s*:\\s*\"([^\"]+)\"");

    private RaidNwServer() {}

    public static void ensure(File gameDir, String versionId) {
        try {
            if (gameDir == null || versionId == null || !isAtLeast121(versionId)) return;
            if (!gameDir.exists() && !gameDir.mkdirs()) return;
            addToServersDat(new File(gameDir, "servers.dat"));
        } catch (Throwable t) {
            Log.w(TAG, "Could not add server entry", t);
        }
    }

    static boolean isAtLeast121(String versionId) {
        if (matches(versionId)) return true;
        try {
            File json = new File(Tools.DIR_HOME_VERSION, versionId + "/" + versionId + ".json");
            if (json.isFile() && json.length() < 4_000_000L) {
                String text = new String(readAll(json), StandardCharsets.UTF_8);
                Matcher m = INHERITS.matcher(text);
                if (m.find()) return matches(m.group(1));
            }
        } catch (Exception e) {
            Log.w(TAG, "Version json check failed", e);
        }
        return false;
    }

    private static boolean matches(String id) {
        Matcher m = OLD_STYLE.matcher(id);
        if (m.find()) return Integer.parseInt(m.group(1)) >= 21;
        m = NEOFORGE.matcher(id);
        if (m.find()) return Integer.parseInt(m.group(1)) >= 21;
        if (YEAR_STYLE.matcher(id).find()) return true;
        m = SNAPSHOT.matcher(id);
        if (m.find()) {
            int year = Integer.parseInt(m.group(1));
            int week = Integer.parseInt(m.group(2));
            return year > 24 || (year == 24 && week >= 18);
        }
        return false;
    }

    private static byte[] entry() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeByte(8); out.writeUTF("name"); out.writeUTF(NAME);
        out.writeByte(8); out.writeUTF("ip"); out.writeUTF(IP);
        out.writeByte(0);
        return bytes.toByteArray();
    }

    private static void addToServersDat(File file) throws IOException {
        byte[] result;
        if (!file.exists()) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(10); out.writeUTF("");
            out.writeByte(9); out.writeUTF("servers");
            out.writeByte(10); out.writeInt(1);
            out.write(entry());
            out.writeByte(0);
            result = bytes.toByteArray();
        } else {
            byte[] data = readAll(file);
            if (indexOf(data, IP.getBytes(StandardCharsets.UTF_8), 0) >= 0) return;
            byte[] marker = {9, 0, 7, 's', 'e', 'r', 'v', 'e', 'r', 's'};
            int at = indexOf(data, marker, 0);
            if (at < 0 || at + marker.length + 5 > data.length) return; // unknown layout, leave it alone
            int typePos = at + marker.length;
            int type = data[typePos];
            if (type != 10 && type != 0) return;
            int count = ((data[typePos + 1] & 0xFF) << 24) | ((data[typePos + 2] & 0xFF) << 16)
                    | ((data[typePos + 3] & 0xFF) << 8) | (data[typePos + 4] & 0xFF);
            if (type == 0 && count != 0) return;
            count++;
            byte[] entry = entry();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(data.length + entry.length);
            bytes.write(data, 0, typePos);
            bytes.write(10);
            bytes.write(count >>> 24); bytes.write(count >>> 16); bytes.write(count >>> 8); bytes.write(count);
            bytes.write(entry);
            bytes.write(data, typePos + 5, data.length - typePos - 5);
            result = bytes.toByteArray();
        }
        File tmp = new File(file.getParentFile(), "servers.dat.tmp");
        try (FileOutputStream fos = new FileOutputStream(tmp)) { fos.write(result); }
        if (file.exists() && !file.delete()) { tmp.delete(); return; }
        if (!tmp.renameTo(file)) tmp.delete();
    }

    private static byte[] readAll(File f) throws IOException {
        try (FileInputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream((int) Math.max(32, f.length()));
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) != -1) out.write(buf, 0, r);
            return out.toByteArray();
        }
    }

    private static int indexOf(byte[] data, byte[] pattern, int from) {
        outer:
        for (int i = from; i <= data.length - pattern.length; i++) {
            for (int j = 0; j < pattern.length; j++) if (data[i + j] != pattern[j]) continue outer;
            return i;
        }
        return -1;
    }
}
