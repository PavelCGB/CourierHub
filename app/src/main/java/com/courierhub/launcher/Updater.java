package com.courierhub.launcher;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Build;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntConsumer;
import org.json.JSONObject;

public final class Updater {
    static final int INSTALL_PERMISSION_REQUEST = 82;
    private static final String LATEST =
            "https://api.github.com/repos/PavelCGB/CourierHub/releases/latest";
    private static final String PENDING_VERSION = "pending_version";
    private static final int MAX_RELEASE_BYTES = 1_000_000;
    private static final long CHECK_INTERVAL = TimeUnit.HOURS.toMillis(6);
    private static final AtomicBoolean CHECKING = new AtomicBoolean();
    private static final AtomicBoolean DOWNLOADING = new AtomicBoolean();
    private static long lastCheck = -CHECK_INTERVAL;

    private static File file(Context context) {
        return new File(context.getCacheDir(), "courier-verified-update.apk");
    }

    static void check(MainActivity activity, boolean manual) {
        if (!activity.updateUiVisible()) return;
        long now = SystemClock.elapsedRealtime();
        if (!manual && now - lastCheck < CHECK_INTERVAL) return;
        if (DOWNLOADING.get() || !CHECKING.compareAndSet(false, true)) {
            if (manual) toast(activity, "Проверка или загрузка обновления уже идёт");
            return;
        }
        lastCheck = now;
        Context context = activity.getApplicationContext();
        new Thread(() -> {
            UpdateRelease release = null;
            boolean failed = false;
            try {
                String version = context.getPackageManager()
                        .getPackageInfo(context.getPackageName(), 0).versionName;
                release = UpdateRelease.newerThan(fetchLatest(), version);
            } catch (Exception e) {
                failed = true;
            } finally {
                CHECKING.set(false);
            }
            UpdateRelease found = release;
            boolean checkFailed = failed;
            activity.runOnUiThread(() -> {
                if (!activity.updateUiVisible()) {
                    if (found != null) lastCheck = -CHECK_INTERVAL;
                    return;
                }
                if (checkFailed) {
                    if (manual) error(activity, "Не удалось получить данные о стабильном релизе GitHub. Проверьте подключение и повторите попытку.");
                } else if (found != null) {
                    activity.showUpdateDialog(new AlertDialog.Builder(activity)
                            .setTitle("Доступна версия " + found.versionName)
                            .setMessage("Скачайте обновление в Courier Hub и подтвердите установку в Android.")
                            .setPositiveButton("Обновить", (dialog, button) -> download(activity, found))
                            .setNegativeButton("Позже", null)
                            .create());
                } else if (manual) {
                    toast(activity, "Установлена актуальная версия");
                }
            });
        }, "CourierHub-check-update").start();
    }

    private static JSONObject fetchLatest() throws Exception {
        HttpURLConnection connection = open(new URL(LATEST));
        connection.setRequestProperty("Accept", "application/vnd.github+json");
        try {
            if (connection.getResponseCode() != 200) throw new IOException("GitHub release unavailable");
            try (InputStream input = connection.getInputStream()) {
                ByteArrayOutputStream data = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (data.size() + count > MAX_RELEASE_BYTES) throw new IOException("Release metadata too large");
                    data.write(buffer, 0, count);
                }
                return new JSONObject(new String(data.toByteArray(), StandardCharsets.UTF_8));
            }
        } finally {
            connection.disconnect();
        }
    }

    static void download(MainActivity activity, UpdateRelease release) {
        if (!activity.updateUiVisible()) return;
        if (!DOWNLOADING.compareAndSet(false, true)) {
            toast(activity, "Обновление уже скачивается");
            return;
        }
        AtomicBoolean canceled = new AtomicBoolean();
        ProgressDialog dialog = new ProgressDialog(activity);
        dialog.setTitle("Скачивание обновления");
        dialog.setMessage("Подключение к GitHub…");
        dialog.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL);
        dialog.setMax(100);
        dialog.setIndeterminate(true);
        dialog.setCancelable(false);
        dialog.setButton(DialogInterface.BUTTON_NEGATIVE, "Отмена", (ignored, button) -> canceled.set(true));
        activity.showUpdateDialog(dialog);

        Context context = activity.getApplicationContext();
        new Thread(() -> {
            String failure = null;
            File target = file(context);
            File part = new File(context.getCacheDir(), "courier-update-part.apk");
            try {
                if (!matchesCache(target, release)) {
                    downloadFile(part, release, canceled, percent -> activity.runOnUiThread(() -> {
                        if (dialog.isShowing()) {
                            dialog.setIndeterminate(false);
                            dialog.setMessage("Загрузка APK");
                            dialog.setProgress(percent);
                        }
                    }));
                    validate(context, part, release.versionName);
                    if (!canceled.get()) {
                        Files.move(part.toPath(), target.toPath(),
                                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    }
                } else {
                    validate(context, target, release.versionName);
                }
            } catch (SecurityException e) {
                failure = e.getMessage() == null ? "Не удалось проверить APK." : e.getMessage();
            } catch (Exception e) {
                failure = "Не удалось скачать или проверить APK. Попробуйте ещё раз.";
            } finally {
                part.delete();
                DOWNLOADING.set(false);
            }
            String message = failure;
            activity.runOnUiThread(() -> {
                dialog.dismiss();
                if (canceled.get() || !activity.updateUiVisible()) return;
                if (message != null) error(activity, message);
                else ready(activity, release.versionName);
            });
        }, "CourierHub-download-update").start();
    }

    private static boolean matchesCache(File target, UpdateRelease release) throws Exception {
        if (!target.isFile() || target.length() != release.size) return false;
        try (InputStream input = new FileInputStream(target)) {
            copyVerified(input, null, release, new AtomicBoolean(), percent -> {});
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    private static void downloadFile(File part, UpdateRelease release, AtomicBoolean canceled,
            IntConsumer progress) throws Exception {
        HttpURLConnection connection = connectAsset(release.url);
        try {
            long size = connection.getContentLengthLong();
            if (size >= 0 && size != release.size) throw new SecurityException("Размер APK отличается от указанного GitHub.");
            try (InputStream input = connection.getInputStream();
                    OutputStream output = new FileOutputStream(part)) {
                copyVerified(input, output, release, canceled, progress);
            }
        } finally {
            connection.disconnect();
        }
    }

    static void copyVerified(InputStream input, OutputStream output, UpdateRelease release,
            AtomicBoolean canceled, IntConsumer progress) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] buffer = new byte[16384];
        long received = 0;
        int lastPercent = -1;
        int count;
        while (!canceled.get() && (count = input.read(buffer)) != -1) {
            received += count;
            if (received > release.size) throw new SecurityException("Размер APK отличается от указанного GitHub.");
            digest.update(buffer, 0, count);
            if (output != null) output.write(buffer, 0, count);
            int percent = (int) (received * 100 / release.size);
            if (percent != lastPercent) {
                lastPercent = percent;
                progress.accept(percent);
            }
        }
        if (canceled.get()) throw new IOException("Download canceled");
        if (received != release.size) throw new IOException("Incomplete APK");
        StringBuilder hex = new StringBuilder(64);
        for (byte value : digest.digest()) {
            hex.append(Character.forDigit((value & 0xff) >>> 4, 16));
            hex.append(Character.forDigit(value & 0xf, 16));
        }
        if (!release.sha256.contentEquals(hex)) throw new SecurityException("Контрольная сумма APK не совпала. Попробуйте скачать обновление ещё раз.");
    }

    private static HttpURLConnection open(URL url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(15000);
        connection.setRequestProperty("User-Agent", "CourierHub");
        connection.setRequestProperty("Accept-Encoding", "identity");
        return connection;
    }

    private static HttpURLConnection connectAsset(URL url) throws IOException {
        for (int i = 0; i < 6; i++) {
            String host = url.getHost().toLowerCase(Locale.ROOT);
            if (!"https".equals(url.getProtocol()) || url.getUserInfo() != null
                    || (url.getPort() != -1 && url.getPort() != 443)
                    || !(host.equals("github.com") || host.equals("release-assets.githubusercontent.com")
                    || host.equals("objects.githubusercontent.com") || host.equals("github-releases.githubusercontent.com"))) {
                throw new IOException("Unexpected asset host");
            }
            HttpURLConnection connection = open(url);
            boolean connected = false;
            try {
                int status = connection.getResponseCode();
                if (status == HttpURLConnection.HTTP_OK) {
                    connected = true;
                    return connection;
                }
                String next = connection.getHeaderField("Location");
                if (status < 300 || status >= 400 || next == null) throw new IOException("HTTP " + status);
                url = new URL(url, next);
            } finally {
                if (!connected) connection.disconnect();
            }
        }
        throw new IOException("Too many redirects");
    }

    private static long version(PackageInfo info) {
        return Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
    }

    private static Signature[] signatures(PackageInfo info) {
        if (Build.VERSION.SDK_INT < 28) return info.signatures;
        return info.signingInfo == null ? null : info.signingInfo.getApkContentsSigners();
    }

    static void validate(Context context, File apk, String expectedVersion) throws Exception {
        PackageManager manager = context.getPackageManager();
        int flags = Build.VERSION.SDK_INT >= 28
                ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo installed = manager.getPackageInfo(context.getPackageName(), flags);
        PackageInfo update = manager.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
        if (update == null || !context.getPackageName().equals(update.packageName)) {
            throw new SecurityException("Загруженный APK не соответствует Courier Hub.");
        }
        if (!expectedVersion.equals(update.versionName) || version(update) <= version(installed)) {
            throw new SecurityException("Версия APK не соответствует релизу или уже установлена.");
        }
        Signature[] previous = signatures(installed);
        Signature[] next = signatures(update);
        if (previous == null || next == null || previous.length == 0
                || !new HashSet<>(Arrays.asList(previous)).equals(new HashSet<>(Arrays.asList(next)))) {
            throw new SecurityException("У установленной версии и обновления разные подписи. Android не сможет обновить приложение поверх текущей версии.");
        }
    }

    private static void ready(MainActivity activity, String version) {
        activity.showUpdateDialog(new AlertDialog.Builder(activity)
                .setTitle("Обновление скачано")
                .setMessage("Подтвердите установку новой версии в системном окне Android.")
                .setPositiveButton("Установить", (dialog, button) -> install(activity, version))
                .setNegativeButton("Позже", null)
                .create());
    }

    static void resumeInstall(MainActivity activity) {
        SharedPreferences preferences = activity.getSharedPreferences("updates", Context.MODE_PRIVATE);
        String version = preferences.getString(PENDING_VERSION, null);
        if (version == null) return;
        preferences.edit().remove(PENDING_VERSION).apply();
        if (activity.getPackageManager().canRequestPackageInstalls()) {
            install(activity, version);
        } else {
            error(activity, "Разрешение на установку для Courier Hub не выдано. Повторите проверку, чтобы продолжить.");
        }
    }

    private static void install(MainActivity activity, String version) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        SharedPreferences preferences = activity.getSharedPreferences("updates", Context.MODE_PRIVATE);
        try {
            validate(activity, file(activity), version);
            if (!activity.getPackageManager().canRequestPackageInstalls()) {
                preferences.edit().putString(PENDING_VERSION, version).apply();
                Intent settings = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.fromParts("package", activity.getPackageName(), null));
                activity.startActivityForResult(settings, INSTALL_PERMISSION_REQUEST);
                return;
            }
            Uri uri = new Uri.Builder().scheme("content")
                    .authority(activity.getPackageName() + ".updates")
                    .appendPath(UpdateRelease.APK_NAME).build();
            Intent installer = new Intent(Intent.ACTION_INSTALL_PACKAGE, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(installer);
        } catch (SecurityException e) {
            preferences.edit().remove(PENDING_VERSION).apply();
            error(activity, e.getMessage());
        } catch (Exception e) {
            preferences.edit().remove(PENDING_VERSION).apply();
            error(activity, "Не удалось открыть установщик Android. Повторите проверку обновлений.");
        }
    }

    private static void error(MainActivity activity, String message) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        activity.showUpdateDialog(new AlertDialog.Builder(activity)
                .setTitle("Обновление").setMessage(message).setPositiveButton("OK", null).create());
    }

    private static void toast(Context context, String message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }

    public static class ApkProvider extends ContentProvider {
        @Override public boolean onCreate() {
            return true;
        }

        private File checked(Uri uri) {
            if (!("/" + UpdateRelease.APK_NAME).equals(uri.getEncodedPath())) throw new SecurityException();
            return file(getContext());
        }

        @Override public String getType(Uri uri) {
            checked(uri);
            return "application/vnd.android.package-archive";
        }

        @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
            if (!"r".equals(mode)) throw new SecurityException();
            return ParcelFileDescriptor.open(checked(uri), ParcelFileDescriptor.MODE_READ_ONLY);
        }

        @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
            File apk = checked(uri);
            String[] columns = projection == null
                    ? new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE} : projection;
            MatrixCursor cursor = new MatrixCursor(columns);
            Object[] values = new Object[columns.length];
            for (int i = 0; i < columns.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(columns[i])) values[i] = UpdateRelease.APK_NAME;
                else if (OpenableColumns.SIZE.equals(columns[i])) values[i] = apk.length();
            }
            cursor.addRow(values);
            return cursor;
        }

        @Override public Uri insert(Uri uri, ContentValues values) {
            throw new UnsupportedOperationException();
        }

        @Override public int update(Uri uri, ContentValues values, String selection, String[] args) {
            throw new UnsupportedOperationException();
        }

        @Override public int delete(Uri uri, String selection, String[] args) {
            throw new UnsupportedOperationException();
        }
    }
}
