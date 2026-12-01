package com.achudh.hnesscompanion.data.repository;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import androidx.lifecycle.LiveData;

import com.achudh.hnesscompanion.data.dao.DocumentDao;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.DocumentRecord;
import com.achudh.hnesscompanion.documents.DocumentCryptoHelper;
import com.achudh.hnesscompanion.util.AppExecutors;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

public class DocumentRepository {

    public interface Callback<T> {
        void onResult(T value);
    }

    private final Context appContext;
    private final DocumentDao docDao;
    private final AppExecutors executors;

    public DocumentRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.docDao = AppDatabase.getInstance(appContext).documentDao();
        this.executors = AppExecutors.getInstance();
    }

    public LiveData<List<DocumentRecord>> observeAll() {
        return docDao.observeAll();
    }

    private File docsDir() {
        File d = new File(appContext.getFilesDir(), "docs");
        if (!d.exists()) {
            //noinspection ResultOfMethodCallIgnored
            d.mkdirs();
        }
        return d;
    }

    private File previewCacheDir() {
        File d = new File(appContext.getCacheDir(), "doc_preview");
        if (!d.exists()) {
            //noinspection ResultOfMethodCallIgnored
            d.mkdirs();
        }
        return d;
    }

    public void clearPreviewCache() {
        executors.diskIO().execute(() -> {
            File[] files = previewCacheDir().listFiles();
            if (files != null) {
                for (File f : files) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                }
            }
        });
    }

    public void importDocument(Uri uri, String title, String category, long expiryMillis,
                               String notes, boolean isImportant, Runnable onSuccess, Runnable onError) {
        executors.diskIO().execute(() -> {
            try (InputStream is = appContext.getContentResolver().openInputStream(uri);
                 ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
                if (is == null) {
                    if (onError != null) executors.mainThread().execute(onError);
                    return;
                }
                byte[] buf = new byte[8192];
                int r;
                while ((r = is.read(buf)) != -1) {
                    bos.write(buf, 0, r);
                }
                byte[] plain = bos.toByteArray();

                String encName = UUID.randomUUID().toString() + ".enc";
                File dest = new File(docsDir(), encName);
                DocumentCryptoHelper.encryptToFile(plain, dest);

                String mime = appContext.getContentResolver().getType(uri);
                String origName = queryFileName(uri);

                DocumentRecord rec = new DocumentRecord();
                rec.title = title;
                rec.category = category;
                rec.expiryDateMillis = expiryMillis;
                rec.notes = notes != null ? notes.trim() : "";
                rec.encryptedFileName = encName;
                rec.originalFileName = origName;
                rec.mimeType = mime != null ? mime : "application/octet-stream";
                rec.sizeBytes = plain.length;
                rec.addedDateMillis = System.currentTimeMillis();
                rec.isImportant = isImportant;
                docDao.insert(rec);

                if (onSuccess != null) executors.mainThread().execute(onSuccess);
            } catch (Exception e) {
                if (onError != null) executors.mainThread().execute(onError);
            }
        });
    }

    public void decryptToTempFile(DocumentRecord rec, Callback<File> onSuccess, Runnable onError) {
        executors.diskIO().execute(() -> {
            try {
                File src = new File(docsDir(), rec.encryptedFileName);
                byte[] plain = DocumentCryptoHelper.decryptFromFile(src);
                String ext = rec.mimeType.contains("pdf") ? ".pdf" : ".jpg";
                File out = new File(previewCacheDir(), "preview_" + rec.id + ext);
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    fos.write(plain);
                }
                executors.mainThread().execute(() -> onSuccess.onResult(out));
            } catch (Exception e) {
                if (onError != null) executors.mainThread().execute(onError);
            }
        });
    }

    public void deleteDocument(DocumentRecord rec, Runnable onDone) {
        executors.diskIO().execute(() -> {
            File f = new File(docsDir(), rec.encryptedFileName);
            if (f.exists()) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
            docDao.deleteById(rec.id);
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    public void deleteAllDocuments(Runnable onDone) {
        executors.diskIO().execute(() -> {
            File[] files = docsDir().listFiles();
            if (files != null) {
                for (File f : files) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete();
                }
            }
            docDao.deleteAll();
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    private String queryFileName(Uri uri) {
        try (Cursor c = appContext.getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) return c.getString(idx);
            }
        } catch (Exception ignored) {
        }
        return "document";
    }
}
