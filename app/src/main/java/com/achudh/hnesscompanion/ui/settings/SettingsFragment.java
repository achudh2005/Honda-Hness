package com.achudh.hnesscompanion.ui.settings;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.achudh.hnesscompanion.BuildConfig;
import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;
import com.achudh.hnesscompanion.databinding.FragmentSettingsBinding;
import com.achudh.hnesscompanion.util.ThemeManager;
import com.achudh.hnesscompanion.util.UnitConverter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private SettingsRepository settingsRepository;
    private boolean updatingSelection = false;
    private String currentRiderName = "";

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
        binding.tvDeviceInfo.setText("Device: " + Build.MANUFACTURER + " " + Build.MODEL
                + " · Android " + Build.VERSION.RELEASE);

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

            currentRiderName = settings.riderName != null ? settings.riderName : "";
            binding.btnRiderName.setText("Rider Name: " + (currentRiderName.isEmpty() ? "Not set" : currentRiderName));
            binding.btnDistanceUnit.setText("Distance Unit: " + settings.distanceUnit);
            binding.btnCurrency.setText("Currency: " + settings.currencyCode + " (" + settings.currencySymbol + ")");
        });

        binding.rgTheme.setOnCheckedChangeListener((group, checkedId) -> {
            if (updatingSelection) return;
            String mode = ThemeManager.THEME_DARK;
            if (checkedId == R.id.rb_theme_light) {
                mode = ThemeManager.THEME_LIGHT;
            } else if (checkedId == R.id.rb_theme_system) {
                mode = ThemeManager.THEME_SYSTEM;
            }
            settingsRepository.setThemeMode(mode);
            ThemeManager.applyTheme(mode);
        });

        binding.btnRiderName.setOnClickListener(v -> showRiderNameDialog());
        binding.btnDistanceUnit.setOnClickListener(v -> showDistanceUnitDialog());
        binding.btnCurrency.setOnClickListener(v -> showCurrencyDialog());

        binding.btnAnalytics.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_settings_to_analytics));
        binding.btnDocuments.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_settings_to_documents));
        binding.btnNotifSettings.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_settings_to_notifications));
        binding.btnBackupRestore.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_settings_to_backup));
        binding.btnPermissionsReliability.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(R.id.action_settings_to_permissions));
        binding.btnOpenGithub.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/achudh2005/Honda-Hness")));
            } catch (Exception ignored) {
            }
        });
    }

    private void showRiderNameDialog() {
        EditText et = new EditText(requireContext());
        et.setText(currentRiderName);
        et.setHint("Your name (optional)");
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Rider Name")
                .setView(et)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("Save", (d, w) -> settingsRepository.updateRiderName(
                        et.getText() != null ? et.getText().toString() : ""))
                .show();
    }

    private void showDistanceUnitDialog() {
        String[] opts = {"km", "mi"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Distance Unit")
                .setItems(opts, (d, which) -> settingsRepository.setDistanceUnit(
                        which == 1 ? UnitConverter.DIST_MILES : UnitConverter.DIST_KM))
                .show();
    }

    private void showCurrencyDialog() {
        String[] labels = {"INR (₹)", "USD ($)", "EUR (€)"};
        String[] codes = {"INR", "USD", "EUR"};
        String[] syms = {"₹", "$", "€"};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Currency")
                .setItems(labels, (d, which) -> settingsRepository.setCurrency(codes[which], syms[which]))
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
