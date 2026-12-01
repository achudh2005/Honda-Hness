package com.achudh.hnesscompanion.ui.home;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.achudh.hnesscompanion.data.entity.MotorcycleProfile;
import com.achudh.hnesscompanion.data.entity.OdometerEntry;
import com.achudh.hnesscompanion.data.entity.UserSettings;
import com.achudh.hnesscompanion.data.repository.MotorcycleRepository;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;

import java.util.List;

public class HomeViewModel extends AndroidViewModel {

    private final SettingsRepository settingsRepository;
    private final MotorcycleRepository motorcycleRepository;

    public HomeViewModel(@NonNull Application application) {
        super(application);
        this.settingsRepository = new SettingsRepository(application);
        this.motorcycleRepository = new MotorcycleRepository(application);
    }

    public LiveData<UserSettings> observeSettings() {
        return settingsRepository.observeSettings();
    }

    public LiveData<MotorcycleProfile> observeProfile() {
        return motorcycleRepository.observeProfile();
    }

    public LiveData<List<OdometerEntry>> observeRecentOdometer() {
        return motorcycleRepository.observeRecentOdometerHistory();
    }

    public void saveDashboardConfig(List<DashboardCardConfig> configs) {
        settingsRepository.updateDashboardConfigJson(DashboardCardConfig.toJson(configs));
    }

    public void restoreDefaultDashboard() {
        settingsRepository.updateDashboardConfigJson("");
    }
}
