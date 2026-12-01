package com.achudh.hnesscompanion.ui.profile;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.entity.OdometerEntry;
import com.achudh.hnesscompanion.data.entity.UserSettings;
import com.achudh.hnesscompanion.data.repository.MotorcycleRepository;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;

import java.util.List;

public class MotorcycleProfileViewModel extends AndroidViewModel {

    private final MotorcycleRepository motorcycleRepository;
    private final SettingsRepository settingsRepository;

    public MotorcycleProfileViewModel(@NonNull Application application) {
        super(application);
        this.motorcycleRepository = new MotorcycleRepository(application);
        this.settingsRepository = new SettingsRepository(application);
    }

    public LiveData<MotorcycleProfile> observeProfile() {
        return motorcycleRepository.observeProfile();
    }

    public LiveData<List<OdometerEntry>> observeOdometerHistory() {
        return motorcycleRepository.observeOdometerHistory();
    }

    public LiveData<UserSettings> observeSettings() {
        return settingsRepository.observeSettings();
    }

    public void saveProfile(MotorcycleProfile profile, boolean maskReg, Runnable onDone) {
        settingsRepository.setMaskRegistrationNumber(maskReg);
        motorcycleRepository.saveProfile(profile, onDone);
    }

    public void updateOdometer(long tenthsKm, boolean isCorrection, String note, Runnable onDone) {
        motorcycleRepository.updateOdometer(tenthsKm, isCorrection, note, onDone);
    }

    public void savePhotoFromUri(Uri uri, Runnable onSuccess, Runnable onError) {
        motorcycleRepository.savePhotoFromUri(uri, onSuccess, onError);
    }

    public void removePhoto(Runnable onDone) {
        motorcycleRepository.removePhoto(onDone);
    }
}
