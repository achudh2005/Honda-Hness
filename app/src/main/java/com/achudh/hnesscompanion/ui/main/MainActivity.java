package com.achudh.hnesscompanion.ui.main;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;
import com.achudh.hnesscompanion.databinding.ActivityMainBinding;
import com.achudh.hnesscompanion.media.MediaSessionControllerManager;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private boolean routedInitialDestination = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment == null) {
            return;
        }
        NavController navController = navHostFragment.getNavController();
        NavigationUI.setupWithNavController(binding.bottomNav, navController);

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int id = destination.getId();
            boolean hideBottomNav = (id == R.id.onboardingFragment
                    || id == R.id.permissionSetupFragment
                    || id == R.id.motorcycleProfileFragment
                    || id == R.id.bluetoothManagerFragment
                    || id == R.id.rideDetailFragment
                    || id == R.id.tripPlannerFragment
                    || id == R.id.voiceAssistantFragment
                    || id == R.id.maintenanceFragment
                    || id == R.id.fuelFragment
                    || id == R.id.expenseFragment
                    || id == R.id.documentManagerFragment
                    || id == R.id.notificationSettingsFragment
                    || id == R.id.analyticsFragment
                    || id == R.id.backupRestoreFragment);
            binding.bottomNav.setVisibility(hideBottomNav ? View.GONE : View.VISIBLE);
        });

        SettingsRepository settingsRepository = new SettingsRepository(this);
        settingsRepository.observeSettings().observe(this, settings -> {
            if (!routedInitialDestination && settings != null) {
                routedInitialDestination = true;
                if (!settings.onboardingCompleted
                        && navController.getCurrentDestination() != null
                        && navController.getCurrentDestination().getId() == R.id.homeFragment) {
                    navController.navigate(R.id.onboardingFragment);
                }
            }
        });
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        MediaSessionControllerManager mediaMgr = MediaSessionControllerManager.getInstance(this);
        if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
            mediaMgr.playPause();
            return true;
        } else if (keyCode == KeyEvent.KEYCODE_MEDIA_NEXT) {
            mediaMgr.skipToNext();
            return true;
        } else if (keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
            mediaMgr.skipToPrevious();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
