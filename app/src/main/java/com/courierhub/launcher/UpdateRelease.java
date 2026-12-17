package com.courierhub.launcher;

import java.io.IOException;
import java.net.URL;
import java.util.Locale;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class UpdateRelease {
    static final String APK_NAME = "CourierHub.apk";
    static final long MAX_APK_BYTES = 100L * 1024 * 1024;
    private static final String PREFIX = "https://github.com/PavelCGB/CourierHub/releases/download/";
    private static final Pattern TAG = Pattern.compile("v?[0-9]{1,9}(\\.[0-9]{1,9}){0,7}");
    private static final Pattern DIGEST = Pattern.compile("sha256:[0-9a-f]{64}", Pattern.CASE_INSENSITIVE);

    final String versionName;
    final URL url;
    final long size;
    final String sha256;

    private UpdateRelease(String versionName, URL url, long size, String sha256) {
        this.versionName = versionName;
        this.url = url;
        this.size = size;
        this.sha256 = sha256;
    }

    static UpdateRelease newerThan(JSONObject release, String installedVersion)
            throws JSONException, IOException {
        String tag = release.getString("tag_name");
        if (release.getBoolean("draft") || release.getBoolean("prerelease")
                || !TAG.matcher(tag).matches() || !TAG.matcher(installedVersion).matches()) {
            throw new IOException("Некорректная версия стабильного релиза.");
        }
        String remote = withoutPrefix(tag);
        if (compareVersions(remote, withoutPrefix(installedVersion)) <= 0) return null;

        String address = PREFIX + tag + "/" + APK_NAME;
        JSONArray assets = release.getJSONArray("assets");
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.getJSONObject(i);
            if (!APK_NAME.equals(asset.optString("name"))) continue;

            long size = asset.optLong("size", -1);
            String digest = asset.optString("digest");
            if (!"uploaded".equals(asset.optString("state"))
                    || !address.equals(asset.optString("browser_download_url"))
                    || size <= 0 || size > MAX_APK_BYTES || !DIGEST.matcher(digest).matches()) {
                throw new IOException("GitHub вернул неполные данные для проверки APK.");
            }
            return new UpdateRelease(remote, new URL(address), size,
                    digest.substring("sha256:".length()).toLowerCase(Locale.ROOT));
        }
        throw new IOException("В стабильном релизе пока нет CourierHub.apk.");
    }

    private static String withoutPrefix(String value) {
        return value.startsWith("v") ? value.substring(1) : value;
    }

    static int compareVersions(String first, String second) {
        String[] a = first.split("\\.");
        String[] b = second.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? Integer.parseInt(a[i]) : 0;
            int y = i < b.length ? Integer.parseInt(b[i]) : 0;
            if (x != y) return Integer.compare(x, y);
        }
        return 0;
    }
}
