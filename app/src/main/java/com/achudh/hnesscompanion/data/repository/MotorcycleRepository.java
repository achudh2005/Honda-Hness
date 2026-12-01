package com.achudh.hnesscompanion.data.repository;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import androidx.lifecycle.LiveData;

import com.achudh.hnesscompanion.data.dao.MotorcycleProfileDao;
import com.achudh.hnesscompanion.data.dao.OdometerEntryDao;
import com.achudh.hnesscompanion.data.db.AppDatabase;
import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.entity.OdometerEntry;
import com.achudh.hnesscompanion.util.AppExecutors;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

/**
 * Repository for MotorcycleProfile and manual OdometerEntry history.
 */
public class MotorcycleRepository {

    private static final String BIKE_PHOTO_FILENAME = "bike_profile_photo.jpg";
    private static final int MAX_PHOTO_DIMENSION = 1024;

    private final Context appContext;
    private final MotorcycleProfileDao profileDao;
    private final OdometerEntryDao odometerDao;
    private final AppExecutors executors;

    public MotorcycleRepository(Context context) {
        this.appContext = context.getApplicationContext();
        AppDatabase db = AppDatabase.getInstance(appContext);
        this.profileDao = db.motorcycleProfileDao();
        this.odometerDao = db.odometerEntryDao();
        this.executors = AppExecutors.getInstance();
    }

    public LiveData<MotorcycleProfile> observeProfile() {
        return profileDao.observeProfile();
    }

    public LiveData<List<OdometerEntry>> observeOdometerHistory() {
        return odometerDao.observeAll();
    }

    public LiveData<List<OdometerEntry>> observeRecentOdometerHistory() {
        return odometerDao.observeRecent();
    }

    public void saveProfile(MotorcycleProfile profile, Runnable onDone) {
        executors.diskIO().execute(() -> {
            profile.id = 1;
            profileDao.upsert(profile);
            if (onDone != null) {
                executors.mainThread().execute(onDone);
            }
        });
    }

    public void updateOdometer(long newTenthsKm, boolean isCorrection, String note, Runnable onDone) {
        executors.diskIO().execute(() -> {
            long now = System.currentTimeMillis();
            MotorcycleProfile profile = profileDao.getProfileSync();
            if (profile == null) {
                profile = new MotorcycleProfile();
            }
            profile.currentOdometerTenthsKm = newTenthsKm;
            profile.odometerUpdatedMillis = now;
            profileDao.upsert(profile);

            OdometerEntry entry = new OdometerEntry();
            entry.odometerTenthsKm = newTenthsKm;
            entry.timestampMillis = now;
            entry.isCorrection = isCorrection;
            entry.note = note != null ? note.trim() : "";
            odometerDao.insert(entry);

            if (onDone != null) {
                executors.mainThread().execute(onDone);
            }
        });
    }

    public void savePhotoFromUri(Uri uri, Runnable onSuccess, Runnable onError) {
        executors.diskIO().execute(() -> {
            try (InputStream is = appContext.getContentResolver().openInputStream(uri)) {
                if (is == null) {
                    if (onError != null) executors.mainThread().execute(onError);
                    return;
                }
                Bitmap original = BitmapFactory.decodeStream(is);
                if (original == null) {
                    if (onError != null) executors.mainThread().execute(onError);
                    return;
                }
                Bitmap scaled = downscaleBitmap(original, MAX_PHOTO_DIMENSION);
                File dest = new File(appContext.getFilesDir(), BIKE_PHOTO_FILENAME);
                try (FileOutputStream fos = new FileOutputStream(dest)) {
                    scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos);
                }
                if (scaled != original) {
                    original.recycle();
                }
                scaled.recycle();

                MotorcycleProfile profile = profileDao.getProfileSync();
                if (profile == null) {
                    profile = new MotorcycleProfile();
                }
                profile.photoPath = dest.getAbsolutePath();
                profileDao.upsert(profile);
                if (onSuccess != null) executors.mainThread().execute(onSuccess);
            } catch (Exception e) {
                if (onError != null) executors.mainThread().execute(onError);
            }
        });
    }

    public void removePhoto(Runnable onDone) {
        executors.diskIO().execute(() -> {
            File dest = new File(appContext.getFilesDir(), BIKE_PHOTO_FILENAME);
            if (dest.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dest.delete();
            }
            MotorcycleProfile profile = profileDao.getProfileSync();
            if (profile != null) {
                profile.photoPath = "";
                profileDao.upsert(profile);
            }
            if (onDone != null) executors.mainThread().execute(onDone);
        });
    }

    private static Bitmap downscaleBitmap(Bitmap src, int maxDim) {
        int width = src.getWidth();
        int height = src.getHeight();
        if (width <= maxDim && height <= maxDim) {
            return src;
        }
        float ratio = Math.min((float) maxDim / width, (float) maxDim / height);
        int newW = Math.max(1, Math.round(width * ratio));
        int newH = Math.max(1, Math.round(height * ratio));
        return Bitmap.createScaledBitmap(src, newW, newH, true);
    }
}
