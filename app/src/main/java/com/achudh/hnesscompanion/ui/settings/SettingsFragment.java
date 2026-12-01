package com.achudh.hnesscompanion.ui.settings;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.BuildConfig;
import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;
import com.achudh.hnesscompanion.databinding.FragmentSettingsBinding;
import com.achudh.hnesscompanion.util.ThemeManager;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private SettingsRepository settingsRepository;
    private boolean updatingSelection = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        settingsRepository = new SettingsRepository(requireContext());

        binding.tvVersion.setText(getString(R.string.settings_app_version, BuildConfig.VERSION_NAME));

        settingsRepository.observeSettings().observe(getViewLifecycleOwner(), settings -> {
            if (settings == null || binding == null) {
                return;
            }
            updatingSelection = true;
            if (ThemeManager.THEME_LIGHT.equals(settings.themeMode)) {
                binding.rbThemeLight.setChecked(true);
            } else if (ThemeManager.THEME_SYSTEM.equals(settings.themeMode)) {
                binding.rbThemeSystem.setChecked(true);
            } else {
                binding.rbThemeDark.setChecked(true);
            }
            updatingSelection = false;
        });

        binding.rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            if (updatingSelection) {
                return;
            }
            String mode = ThemeManager.THEME_DARK;
            if (checkedId == R.id.rb_theme_light) {
                mode = ThemeManager.THEME_LIGHT;
            } else if (checkedId == R.id.rb_theme_system) {
                mode = ThemeManager.THEME_SYSTEM;
            }
            settingsRepository.setThemeMode(mode);
            ThemeManager.applyTheme(mode);
        });

        binding.btnPermissionsReliability.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_settings_to_permissions));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
