package com.achudh.hnesscompanion.export;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import com.achudh.hnesscompanion.BuildConfig;
import com.achudh.hnesscompanion.data.db.AppDatabase;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Module O13/O14: Creates and restores .zip backups of the Room database with validation & safety backup.
 */
public final class BackupHelper {

    public static final int CURRENT_SCHEMA_VERSION = 6;
    private static final String DB_NAME = "hness_companion.db";
    private static final String META_NAME = "metadata.json";

    public static final class BackupSummary {
        public int schemaVersion;
        public String appVersion = "";
        public long timestampMillis;
        public long dbSizeBytes;
    }

    private BackupHelper() {
    }

    public static void createBackupToStream(Context ctx, OutputStream dest) throws Exception {
        AppDatabase db = AppDatabase.getInstance(ctx);
        // Checkpoint WAL so the main db file has all committed transactions
        try (Cursor c = db.getOpenHelper().getWritableDatabase().query("PRAGMA wal_checkpoint(FULL)")) {
            c.moveToFirst();
        }
        File dbFile = ctx.getDatabasePath(DB_NAME);
        JSONObject meta = new JSONObject();
        meta.put("schemaVersion", CURRENT_SCHEMA_VERSION);
        meta.put("appVersion", BuildConfig.VERSION_NAME);
        meta.put("timestampMillis", System.currentTimeMillis());
        meta.put("dbSizeBytes", dbFile.exists() ? dbFile.length() : 0L);

        try (ZipOutputStream zos = new ZipOutputStream(dest)) {
            zos.putNextEntry(new ZipEntry(META_NAME));
            zos.write(meta.toString().getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            if (dbFile.exists()) {
                zos.putNextEntry(new ZipEntry(DB_NAME));
                try (FileInputStream fis = new FileInputStream(dbFile)) {
                    byte[] buf = new byte[8192];
                    int r;
                    while ((r = fis.read(buf)) != -1) {
                        zos.write(buf, 0, r);
                    }
                }
                zos.closeEntry();
            }
        }
    }

    public static BackupSummary inspectBackup(Context ctx, Uri uri) throws Exception {
        BackupSummary summary = new BackupSummary();
        boolean foundDb = false;
        boolean foundMeta = false;

        try (InputStream is = ctx.getContentResolver().openInputStream(uri);
             ZipInputStream zis = new ZipInputStream(is)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (META_NAME.equals(entry.getName())) {
                    foundMeta = true;
                    String json = new String(readAll(zis), StandardCharsets.UTF_8);
                    JSONObject obj = new JSONObject(json);
                    summary.schemaVersion = obj.optInt("schemaVersion", 0);
                    summary.appVersion = obj.optString("appVersion", "");
                    summary.timestampMillis = obj.optLong("timestampMillis", 0L);
                    summary.dbSizeBytes = obj.optLong("dbSizeBytes", 0L);
                } else if (DB_NAME.equals(entry.getName())) {
                    foundDb = true;
                }
                zis.closeEntry();
            }
        }
        if (!foundDb || !foundMeta) {
            throw new IllegalArgumentException("Invalid backup archive");
        }
        if (summary.schemaVersion > CURRENT_SCHEMA_VERSION || summary.schemaVersion <= 0) {
            throw new IllegalArgumentException("Incompatible schema version: " + summary.schemaVersion);
        }
        return summary;
    }

    public static void restoreBackup(Context ctx, Uri uri) throws Exception {
        // 1. Automatic safety backup first
        File safetyFile = new File(ctx.getFilesDir(), "safety_backup_before_restore.zip");
        try (FileOutputStream fos = new FileOutputStream(safetyFile)) {
            createBackupToStream(ctx, fos);
        }

        // 2. Extract DB bytes to temp file first
        File tempDb = new File(ctx.getCacheDir(), "restore_temp.db");
        boolean extracted = false;
        try (InputStream is = ctx.getContentResolver().openInputStream(uri);
             ZipInputStream zis = new ZipInputStream(is)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (DB_NAME.equals(entry.getName())) {
                    try (FileOutputStream fos = new FileOutputStream(tempDb)) {
                        byte[] buf = new byte[8192];
                        int r;
                        while ((r = zis.read(buf)) != -1) {
                            fos.write(buf, 0, r);
                        }
                    }
                    extracted = true;
                }
                zis.closeEntry();
            }
        }
        if (!extracted || tempDb.length() == 0) {
            throw new IllegalStateException("Backup DB missing or empty");
        }

        // 3. Close Room, remove WAL/SHM, copy tempDb into place
        AppDatabase.getInstance(ctx).close();
        File targetDb = ctx.getDatabasePath(DB_NAME);
        File wal = new File(targetDb.getAbsolutePath() + "-wal");
        File shm = new File(targetDb.getAbsolutePath() + "-shm");
        //noinspection ResultOfMethodCallIgnored
        if (wal.exists()) wal.delete();
        //noinspection ResultOfMethodCallIgnored
        if (shm.exists()) shm.delete();

        try (FileInputStream fis = new FileInputStream(tempDb);
             FileOutputStream fos = new FileOutputStream(targetDb)) {
            byte[] buf = new byte[8192];
            int r;
            while ((r = fis.read(buf)) != -1) {
                fos.write(buf, 0, r);
            }
        }
        //noinspection ResultOfMethodCallIgnored
        tempDb.delete();
    }

    private static byte[] readAll(InputStream is) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int r;
        while ((r = is.read(buf)) != -1) {
            bos.write(buf, 0, r);
        }
        return bos.toByteArray();
    }
}
